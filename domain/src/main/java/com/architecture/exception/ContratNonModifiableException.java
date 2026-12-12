package com.architecture.exception;

public class ContratNonModifiableException extends ExceptionMetier {
    public ContratNonModifiableException(String message) {
        super(message);
    }

    public ContratNonModifiableException(String message, Throwable cause) {
        super(message, cause);
    }
}
