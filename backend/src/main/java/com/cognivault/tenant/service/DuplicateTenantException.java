
package com.cognivault.tenant.service;

public class DuplicateTenantException extends RuntimeException {

    public DuplicateTenantException(String message) {
        super(message);
    }
}
