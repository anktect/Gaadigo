package com.gaadigo.access;

import com.gaadigo.exceptions.AccessDeniedException;
import com.gaadigo.exceptions.InvalidInputException;
import com.gaadigo.model.Customer;
import com.gaadigo.model.Rental;

/**
 * WHAT: Who is using the app right now: a Role, plus the Customer they are when in user mode.
 *       There is no login (this is a proof of concept): the web page says which mode it is in.
 * OOP: COMPOSITION - an Account HAS-A Role and HAS-A Customer. ENCAPSULATION - both are
 *      private and final; the rules about them live in the methods below.
 */
public class Account {

    private final Role role;
    private final Customer customer;   // null when no customer is chosen (for example, admin mode)

    public Account(Role role, Customer customer) {
        if (role == null) {
            throw new IllegalArgumentException("Role is required");
        }
        this.role = role;
        this.customer = customer;
    }

    public Role getRole() {
        return role;
    }

    public Customer getCustomer() {
        return customer;
    }

    // Asks the Role; throws AccessDeniedException if the permission is missing.
    public void check(Permission permission) throws AccessDeniedException {
        role.check(permission);
    }

    // The customer this account acts as. Needed in user mode to rent or see trips.
    public Customer requireCustomer() throws InvalidInputException {
        if (customer == null) {
            throw new InvalidInputException("Choose your customer profile first");
        }
        return customer;
    }

    /**
     * Admins may see every rental; a user may only see their own.
     * This is the "ownership" rule that sits on top of the role's permissions.
     */
    public boolean canSee(Rental rental) {
        if (role.can(Permission.VIEW_ALL_RENTALS)) {
            return true;
        }
        return customer != null && rental.getCustomer() == customer;
    }

    /**
     * Staff book on behalf of any customer (they pick one); a user always books as themselves.
     * Returns the customer ID to use for a booking or a price quote.
     */
    public String customerIdFor(String requestedCustomerId) throws InvalidInputException {
        if (role.can(Permission.VIEW_CUSTOMERS)) {
            if (requestedCustomerId == null || requestedCustomerId.isBlank()) {
                throw new InvalidInputException("Please choose a customer");
            }
            return requestedCustomerId.trim();
        }
        return requireCustomer().getId();
    }
}
