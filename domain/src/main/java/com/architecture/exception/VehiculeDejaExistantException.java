package com.architecture.exception;

public class VehiculeDejaExistantException extends ExceptionMetier {
    public VehiculeDejaExistantException(String message) {
        super(message);
    }

    public VehiculeDejaExistantException(String message, Throwable cause) {
        super(message, cause);
    }
}
