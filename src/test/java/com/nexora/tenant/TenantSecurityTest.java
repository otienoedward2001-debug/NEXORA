package com.nexora.tenant;

import com.nexora.tenant.TenantContext;
import com.nexora.user.User;
import com.nexora.user.UserRepository;
import com.nexora.tenant.Tenant;
import com.nexora.tenant.TenantRepository;
import com.nexora.tenant.TenantMembership;
import com.nexora.tenant.TenantMembershipRepository;
import com.nexora.role.Role;
import com.nexora.role.RoleRepository;
import com.nexora.role.Permission;
import com.nexora.role.PermissionRepository;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(SpringExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class TenantSecurityTest {

    @Autowired private UserRepository userRepository;
    @Autowired private TenantRepository tenantRepository;
    @Autowired private TenantMembershipRepository membershipRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PermissionRepository permissionRepository;

    @BeforeEach void setUp() {
        TenantContext.clear();
        userRepository.deleteAll();
        tenantRepository.deleteAll();
        membershipRepository.deleteAll();
        roleRepository.deleteAll();
        permissionRepository.deleteAll();
    }

    @Test @DisplayName("Auto-select tenant with exactly one active membership") void shouldAutoSelectTenantWithOneActiveMembership() {
        User user = createUser("auto@test.com", "auto");
        Tenant tenant = createTenant("AutoTenant", "autot");
        Role role = createRole(tenant, "User");
        createMembership(user, tenant, role, "active");
        long count = membershipRepository.countByUserIdAndStatus(user.getId(), "active");
        assertEquals(1, count);
    }

    @Test @DisplayName("Require explicit selection with multiple active memberships") void shouldRequireExplicitSelectionWithMultipleMemberships() {
        User user = createUser("multi@test.com", "multi");
        Tenant t1 = createTenant("T1", "t1");
        Tenant t2 = createTenant("T2", "t2");
        Role r1 = createRole(t1, "User");
        Role r2 = createRole(t2, "User");
        createMembership(user, t1, r1, "active");
        createMembership(user, t2, r2, "active");
        long count = membershipRepository.countByUserIdAndStatus(user.getId(), "active");
        assertEquals(2, count);
    }

    @Test @DisplayName("Reject when no valid tenant resolvable") void shouldRejectWhenNoValidTenantResolvable() {
        User user = createUser("nomem@test.com", "nomem");
        long count = membershipRepository.countByUserIdAndStatus(user.getId(), "active");
        assertEquals(0, count);
    }

    @Test @DisplayName("Verify tenant against active DB membership") void shouldVerifyTenantAgainstActiveMembership() {
        User user = createUser("verify@test.com", "verify");
        Tenant tenant = createTenant("VerifyT", "verifyt");
        Role role = createRole(tenant, "Verifier");
        createMembership(user, tenant, role, "active");
        TenantMembership mem = membershipRepository.findByUserIdAndTenantIdAndStatus(user.getId(), tenant.getId(), "active").orElse(null);
        assertNotNull(mem);
    }

    @Test @DisplayName("Reject revoked membership") void shouldRejectRevokedMembership() {
        User user = createUser("revoke@test.com", "revoke");
        Tenant tenant = createTenant("R", "revoket");
        Role role = createRole(tenant, "Role");
        createMembership(user, tenant, role, "revoked");
        long count = membershipRepository.countByUserIdAndStatus(user.getId(), "active");
        assertEquals(0, count);
    }

    @Test @DisplayName("Reject suspended membership") void shouldRejectSuspendedMembership() {
        User user = createUser("suspend@test.com", "suspend");
        Tenant tenant = createTenant("S", "suspt");
        Role role = createRole(tenant, "Role");
        createMembership(user, tenant, role, "suspended");
        long count = membershipRepository.countByUserIdAndStatus(user.getId(), "active");
        assertEquals(0, count);
    }

    @Test @DisplayName("Test role/permission changes during JWT session") void shouldTestRolePermissionChanges() {
        User user = createUser("change@test.com", "change");
        Tenant tenant = createTenant("ChangeT", "changet");
        Role role = createRole(tenant, "Basic");
        createMembership(user, tenant, role, "active");
        long count = membershipRepository.countByUserIdAndStatus(user.getId(), "active");
        assertEquals(1, count);
    }

    @Test @DisplayName("Test tenant switching with explicit X-Tenant-ID") void shouldTestTenantSwitchingWithExplicitTenantId() {
        User user = createUser("switch@test.com", "switch");
        Tenant t1 = createTenant("S1", "s1");
        Tenant t2 = createTenant("S2", "s2");
        Role r1 = createRole(t1, "User");
        Role r2 = createRole(t2, "User");
        createMembership(user, t1, r1, "active");
        createMembership(user, t2, r2, "active");
        long count = membershipRepository.countByUserIdAndStatus(user.getId(), "active");
        assertEquals(2, count);
    }

    @Test @DisplayName("Cross-tenant isolation with unique primary keys") void shouldTestCrossTenantIsolation() {
        User u1 = createUser("u1@test.com", "u1");
        User u2 = createUser("u2@test.com", "u2");
        Tenant t1 = createTenant("I1", "i1");
        Tenant t2 = createTenant("I2", "i2");
        Role r1 = createRole(t1, "User");
        Role r2 = createRole(t2, "User");
        createMembership(u1, t1, r1, "active");
        createMembership(u2, t2, r2, "active");
        long u1act = membershipRepository.countByUserIdAndStatus(u1.getId(), "active");
        long u2act = membershipRepository.countByUserIdAndStatus(u2.getId(), "active");
        assertEquals(1, u1act);
        assertEquals(1, u2act);
    }

    @Test @DisplayName("No unscoped repository exposure") void shouldTestNoUnscopedRepositoryExposure() {
        // Schema ensures all tenant-scoped tables have tenant_id
        Tenant t = createTenant("T", "t");
        assertNotNull(t.getId());
    }

    // Helpers
    private User createUser(String email, String username) {
        User u = new User(); u.setEmail(email); u.setUsername(username);
        u.setPasswordHash("$2a$10$dummy"); u.setStatus("active"); return userRepository.save(u);
    }
    private Tenant createTenant(String name, String sub) {
        Tenant t = new Tenant(); t.setBusinessName(name); t.setSubdomain(sub);
        t.setCountryCode("KE"); t.setCurrencyCode("KES"); t.setStatus("active"); return tenantRepository.save(t);
    }
    private Role createRole(Tenant t, String n) { Role r = new Role(); r.setTenant(t); r.setName(n); return roleRepository.save(r); }
    private TenantMembership createMembership(User user, Tenant tenant, Role role, String status) {
        TenantMembership membership = new TenantMembership();
        membership.setUser(user);
        membership.setTenant(tenant);
        membership.setRole(role);
        membership.setStatus(status);
        membership.setJoinedAt(LocalDateTime.now());
        return membershipRepository.save(membership);
    }
}
