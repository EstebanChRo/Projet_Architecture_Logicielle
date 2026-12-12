package com.architecture.exception;

public class VehiculeEnPanneException extends ExceptionMetier {
    public VehiculeEnPanneException(String message) {
        super(message);
    }

    public VehiculeEnPanneException(String message, Throwable cause) {
        super(message, cause);
    }
}
