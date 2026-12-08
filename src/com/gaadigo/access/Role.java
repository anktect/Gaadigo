package com.gaadigo.access;

import com.gaadigo.exceptions.AccessDeniedException;

/**
 * WHAT: Role-based access control (RBAC). Each role carries the list of permissions it has.
 *       USER is a customer using the website; ADMIN is GaadiGo staff.
 * OOP: Enum with fields and methods. The Role enum is LINKED to the Permission enum:
 *      each constant stores an array of Permission constants (composition inside an enum).
 *      check() throws our own checked exception, AccessDeniedException.
 */
public enum Role {
    USER("User", new Permission[] {
        Permission.BROWSE_VEHICLES,
        Permission.GET_QUOTE,
        Permission.RENT_VEHICLE,
        Permission.VIEW_OWN_RENTALS,
        Permission.REGISTER_CUSTOMER
    }),
    // Staff can do everything, so ADMIN gets every permission there is.
    ADMIN("Admin", Permission.values());

    private final String label;
    private final Permission[] permissions;

    Role(String label, Permission[] permissions) {
        this.label = label;
        this.permissions = permissions;
    }

    public String getLabel() {
        return label;
    }

    // true if this role has the permission.
    public boolean can(Permission permission) {
        for (int i = 0; i < permissions.length; i++) {
            if (permissions[i] == permission) {
                return true;
            }
        }
        return false;
    }

    // Stops the request with AccessDeniedException if this role lacks the permission.
    public void check(Permission permission) throws AccessDeniedException {
        if (!can(permission)) {
            throw new AccessDeniedException(label + " mode cannot do this: "
                    + permission.getDescription().toLowerCase() + ". Switch to admin mode.");
        }
    }

    /**
     * Turns text such as "admin" into Role.ADMIN. Anything unknown or missing gives USER,
     * the role with the fewest permissions (safe default).
     */
    public static Role fromText(String text) {
        if (text != null) {
            Role[] all = values();
            for (int i = 0; i < all.length; i++) {
                if (all[i].name().equalsIgnoreCase(text.trim())) {
                    return all[i];
                }
            }
        }
        return USER;
    }
}
