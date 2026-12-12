package com.architecture.exception;

public class VehiculeEnLocationException extends ExceptionMetier {
    public VehiculeEnLocationException(String message) {
        super(message);
    }

    public VehiculeEnLocationException(String message, Throwable cause) {
        super(message, cause);
    }
}
