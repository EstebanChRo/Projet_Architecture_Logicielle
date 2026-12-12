package com.architecture.exception;

public class VehiculeDejaEnLocationException extends ExceptionMetier {
    public VehiculeDejaEnLocationException(String message) {
        super(message);
    }

    public VehiculeDejaEnLocationException(String message, Throwable cause) {
        super(message, cause);
    }
}
