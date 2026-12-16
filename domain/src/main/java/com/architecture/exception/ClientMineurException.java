package com.architecture.exception;

public class ClientMineurException extends ExceptionMetier {
    public ClientMineurException(String message) {
        super(message);
    }

    public ClientMineurException(String message, Throwable cause) {
        super(message, cause);
    }
}
