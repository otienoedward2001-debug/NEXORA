# NEXORA Security Plan - Final Architecture Decisions

## 1. JWT - Identity and Authorization Claims

**Decision:** JWT must contain user_id as its sole identity claim. No tenant_ids, roles, or permissions should be included as authorization claims in the JWT token itself.

**Current Implementation:** `JwtUtil.java` currently sets `.subject(userId.toString())` which is correct for the identity claim. No additional claims (tenant_id, roles, permissions) are included in the JWT.

**Required Actions:**
- Verify `JwtUtil.generateAccessToken()` only sets `subject(userId)` and no other custom claims
- Ensure role/permission retrieval happens from the database at authentication time, not from JWT claims
- The JWT subject must remain `userId` only - no deviations

**Database Retrieval:** Roles and permissions must be retrieved from `tenant_memberships`, `roles`, and `permissions` tables at login/auth time via the `TenantContextFilter` and service layer.

## 2. CSRF - HttpOnly Cookie Technical Contradiction

**Decision:** The current implementation using `CookieCsrfTokenRepository.withHttpOnlyTrue()` creates a technical contradiction: JavaScript cannot read an HttpOnly cookie through `document.cookie`, yet CSRF token delivery must be compatible with the frontend.

**Current Implementation:** `SecurityConfig.java` line 19: `.csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyTrue())`

**Required Actions:**
- **Option A (Recommended):** Implement a custom CsrfTokenRepository that:
  1. Stores the CSRF token in an HttpOnly cookie (server-side only)
  2. Delivers the token to JavaScript via a response header (`X-CSRF-TOKEN`)
  3. JavaScript reads the token from the header, not the cookie

- **Option B (Double-Submit Pattern):**
  1. Use a non-HttpOnly cookie for the CSRF token that JavaScript can read
  2. Include the same token as a custom header on all state-changing requests

- **Option C (Header-Only):**
  1. Abandon CsrfTokenRepository entirely
  2. Include CSRF token exclusively via `X-CSRF-TOKEN` response header
  3. JavaScript reads header from `response.getHeader('X-CSRF-TOKEN')`
  4. Frontend must include this header in all `POST/PUT/DELETE` requests via an interceptor

**Verification:** Implementation must be verified against the actual Spring Security version (3.3.0 parent) and Vanilla JavaScript frontend capabilities.

**Note:** The Spring `CookieCsrfTokenRepository.withHttpOnlyTrue()` sets the token in a cookie named `XSRF-TOKEN` with `HttpOnly=true`. The workaround should maintain security while allowing JavaScript access.

## 3. Tenant Selection - Automatic vs Explicit

**Decision:**
- **Preserve automatic tenant selection** when a user has exactly one active membership
- **Require explicit tenant selection** when a user has multiple active memberships
- **Verify every selected tenant** against active database membership
- **Do not require X-Tenant-ID** when automatic selection is possible
- **Reject requests** when no valid tenant can be resolved for a tenant-scoped operation

**Current Implementation:** `TenantContextFilter.java` always requires `X-Tenant-ID` header (line 35-45). If no header is present, it clears the tenant context.

**Required Actions:**
- Modify `TenantContextFilter.doFilterInternal()` to:
  1. Count the user's active memberships from the database
  2. If exactly one active membership → auto-select that tenant (do NOT require X-Tenant-ID)
  3. If multiple active memberships → require X-Tenant-ID header for explicit selection
  4. If no active memberships → clear tenant context and reject tenant-scoped operations
  5. Always verify the selected/auto-resolved tenant against active database membership
  6. Reject requests when no valid tenant can be resolved for tenant-scoped operations

## 4. Testing - Comprehensive Security Test Coverage

**Required Test Cases:**
- Use globally unique primary keys in cross-tenant tests
- Test revoked and suspended memberships
- Test role and permission changes during an existing JWT session
- Test tenant switching and automatic tenant selection
- Test concurrent refresh requests and refresh token reuse
- Test that no unscoped repository operation can expose another tenant's records
```
## 5. Database - Schema Integrity and Atomic Operations

**Decision:** Inspect actual existing schema before generating migrations. Do not add duplicate constraints or columns. Verify the login_attempts SQL operations are atomic under concurrent requests.

**Current Schema Inspection** (from `target/classes/db/migration/schema.sql`):
- `users` table: no tenant column (correct - global identity)
- `tenant_memberships`: links users to tenants with status tracking
- `login_attempts`: rate limiting table with identifier, attempt_count, locked_until

**Required Actions:**
- Schema already inspected - no duplicates found
- Verify `login_attempts` operations are atomic under concurrent requests
  - The current `RateLimitingFilter.java` uses in-memory `ConcurrentHashMap` - needs DB-backed atomic operations
  - Ensure database-level atomicity for incrementing `attempt_count` and checking `locked_until`
- Do not add duplicate constraints or columns to existing tables
- Ensure all tenant-scoped tables have proper `tenant_id` columns and indexes for isolation

**Key Tables for Tenant Isolation:**
- `categories`, `products`, `customers`, `suppliers`, `sales`, `sale_items`
- All must have `tenant_id` column with proper foreign key constraints
- Repository operations must be scoped by tenant_id
```