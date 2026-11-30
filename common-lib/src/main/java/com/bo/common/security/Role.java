package com.bo.common.security;

/**
 * The platform's user roles. Each user has exactly one, carried in the JWT "role" claim.
 * CHECKER inherits everything MAKER can do; SUPERVISOR inherits nothing (see the RoleHierarchy
 * in ResourceServerSecurityAutoConfiguration).
 */
public enum Role {
    MAKER,
    CHECKER,
    SUPERVISOR;

    /** Spring Security authority name, e.g. ROLE_SUPERVISOR (what hasRole('SUPERVISOR') checks). */
    public String authority() {
        return "ROLE_" + name();
    }

    public static final String MAKER_ROLE = "MAKER";
    public static final String CHECKER_ROLE = "CHECKER";
    public static final String SUPERVISOR_ROLE = "SUPERVISOR";

}
