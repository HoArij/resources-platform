package com.team.resources.common.security;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SecurityRulesTest {

    private boolean can(String role, String method, String path) {
        return SecurityAutoConfig.allowed(role, method, path);
    }

    @Test
    void roles() {
        assertTrue(can("ADMIN", "POST", "/api/resources"));
        assertTrue(can("MANAGER", "POST", "/api/allocations"));
        assertTrue(can("MANAGER", "GET", "/api/reports/dashboard"));
        assertTrue(can("COLLABORATOR", "GET", "/api/resources"));
        assertFalse(can("MANAGER", "POST", "/api/resources"));
        assertFalse(can("COLLABORATOR", "POST", "/api/allocations"));
        assertFalse(can("COLLABORATOR", "GET", "/api/reports/dashboard"));
        assertFalse(can("null", "GET", "/api/resources"));
    }
}