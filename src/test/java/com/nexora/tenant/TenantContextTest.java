package com.nexora.tenant;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import static org.junit.jupiter.api.Assertions.*;

@DisplayName("TenantContext Tests")
class TenantContextTest {

    @Test
    @DisplayName("Should clear tenant context after use")
    void testClearContext() {
        TenantContext.setCurrentTenantId(1L);
        TenantContext.setCurrentTenantSubdomain("test");
        TenantContext.setCurrentUserRole("Owner");

        assertEquals(1L, TenantContext.getCurrentTenantId());
        assertEquals("test", TenantContext.getCurrentTenantSubdomain());
        assertEquals("Owner", TenantContext.getCurrentUserRole());

        TenantContext.clear();

        assertNull(TenantContext.getCurrentTenantId());
        assertNull(TenantContext.getCurrentTenantSubdomain());
        assertNull(TenantContext.getCurrentUserRole());
    }

    @Test
    @DisplayName("Should report tenant access correctly")
    void testHasTenantAccess() {
        TenantContext.setCurrentUserTenantIds(java.util.Arrays.asList("1", "2", "3"));

        assertTrue(TenantContext.hasTenantAccess(1L));
        assertTrue(TenantContext.hasTenantAccess(2L));
        assertTrue(TenantContext.hasTenantAccess(3L));
        assertFalse(TenantContext.hasTenantAccess(4L));
        assertFalse(TenantContext.hasTenantAccess(99L));

        TenantContext.clear();
    }
}