package com.nishtha.incident_management.exception;

/**
 * Thrown when an incident status transition violates the allowed workflow.
 */
public class InvalidStatusTransitionException extends RuntimeException {

    public InvalidStatusTransitionException(String message) {
        super(message);
    }
}
