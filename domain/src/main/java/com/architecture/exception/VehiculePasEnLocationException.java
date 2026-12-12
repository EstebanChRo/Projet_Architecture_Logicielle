package com.architecture.exception;

public class VehiculePasEnLocationException extends ExceptionMetier {
    public VehiculePasEnLocationException(String message) {
        super(message);
    }

    public VehiculePasEnLocationException(String message, Throwable cause) {
        super(message, cause);
    }
}
