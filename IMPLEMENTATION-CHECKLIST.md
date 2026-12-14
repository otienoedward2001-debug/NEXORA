# NEXORA Security - Final Implementation Checklist

## Approved Plan: SECURITY-PLAN.md

### 1. JWT - Identity and Authorization Claims
- [ ] Verify `JwtUtil.generateAccessToken()` only sets `subject(userId)` - NO tenant_id, role, or permission claims
- [ ] Ensure `JwtUtil.extractUserId()` extracts user_id from `subject` claim only
- [ ] Confirm no custom claims are added to JWT access tokens in `JwtUtil.generateRefreshToken()` or any other method
- [ ] Role/permission retrieval must come from database (`tenant_memberships` → `roles` → `permissions`) at auth time, NOT from JWT claims
- [ ] Update any login/auth endpoints to not include authorization claims in JWT token

### 2. CSRF - HttpOnly Cookie Technical Contradiction
- [ ] Choose one implementation approach:
  - [ ] **Option A (Recommended)**: Custom CsrfTokenRepository that stores token in HttpOnly cookie but delivers via `X-CSRF-TOKEN` response header
  - [ ] **Option B**: Double-submit pattern with non-HttpOnly cookie + custom header
  - [ ] **Option C**: Header-only CSRF token via `X-CSRF-TOKEN` response header
- [ ] Update `SecurityConfig.java` to use the chosen CSRF implementation
- [ ] Verify Vanilla JavaScript frontend can read the CSRF token from the new delivery mechanism
- [ ] Ensure `XSRF-TOKEN` cookie is still set by Spring Security (for Option A compatibility)
- [ ] Update frontend JavaScript to read CSRF token from `response.getHeader('X-CSRF-TOKEN')` instead of `document.cookie`

### 3. Tenant Selection - Automatic vs Explicit
- [ ] Modify `TenantContextFilter.doFilterInternal()` to implement the tenant resolution logic:
  - [ ] Count user's active memberships from `tenant_memberships` table (status = 'active')
  - [ ] If exactly 1 active membership → auto-select that tenant (do NOT require `X-Tenant-ID` header)
  - [ ] If multiple active memberships → require `X-Tenant-ID` header for explicit selection
  - [ ] If no active memberships → clear tenant context and reject tenant-scoped operations (403/400)
  - [ ] Always verify selected/auto-resolved tenant against active database membership
  - [ ] Reject requests when no valid tenant can be resolved for tenant-scoped operations
- [ ] Update tenant resolution logic as specified in SECURITY-PLAN.md
- [ ] Ensure `TenantContext.clear()` is called after every request (already implemented)

### 4. Testing - Comprehensive Security Test Coverage
- [ ] Add test for JWT: verify only `user_id` in subject, no tenant/role/permission claims
- [ ] Add test for revoked memberships: verify access is denied for revoked memberships
- [ ] Add test for suspended memberships: verify access is restricted for suspended memberships
- [ ] Add test for role/permission changes during existing JWT session: verify changes take effect on re-authentication
- [ ] Add test for tenant switching: verify explicit tenant selection works with multiple memberships
- [ ] Add test for automatic tenant selection: verify single membership auto-selects tenant without X-Tenant-ID
- [ ] Add test for concurrent refresh requests: verify no race conditions on refresh token endpoint
- [ ] Add test for refresh token reuse: verify reused refresh tokens are rejected
- [ ] Add test for globally unique primary keys in cross-tenant tests: verify tenant isolation
- [ ] Add test that no unscoped repository operation can expose another tenant's records: verify all repository methods are tenant-scoped

### 5. Database - Schema Integrity and Atomic Operations
- [ ] Verify `login_attempts` table operations are atomic under concurrent requests
  - [ ] Current `RateLimitingFilter.java` uses in-memory `ConcurrentHashMap` - assess if DB-backed atomic operations are needed
  - [ ] Ensure database-level atomicity for incrementing `attempt_count` and checking `locked_until`
- [ ] Do NOT add duplicate constraints or columns to any table
- [ ] Verify all tenant-scoped tables have proper `tenant_id` columns and indexes:
  - [ ] `categories` - has `tenant_id` with proper index
  - [ ] `products` - has `tenant_id` with proper index
  - [ ] `customers` - has `tenant_id` with proper index
  - [ ] `suppliers` - has `tenant_id` with proper index
  - [ ] `sales` - has `tenant_id` with proper index
  - [ ] `sale_items` - has `tenant_id` with proper index
- [ ] Ensure repository methods are properly scoped by `tenant_id` for all tenant-scoped operations
- [ ] Verify no JPA repository methods can perform unscoped queries on tenant-isolated tables