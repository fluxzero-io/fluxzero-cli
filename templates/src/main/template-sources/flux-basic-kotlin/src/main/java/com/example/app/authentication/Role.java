package com.example.app.authentication;

/**
 * The roles of the application. A role that names other roles includes them: an {@code ADMIN} passes wherever a
 * {@code MANAGER} is required. Written in Java because {@link RequiresRole} is.
 */
public enum Role {
    MANAGER,
    ADMIN(MANAGER),
    OWNER(ADMIN);

    private final Role[] assumedRoles;

    Role(Role... assumedRoles) {
        this.assumedRoles = assumedRoles;
    }

    public Role[] getAssumedRoles() {
        return assumedRoles;
    }

    public boolean matches(Role userRole) {
        if (userRole == null) {
            return false;
        }
        if (this == userRole) {
            return true;
        }
        for (Role assumedRole : userRole.getAssumedRoles()) {
            if (matches(assumedRole)) {
                return true;
            }
        }
        return false;
    }
}
