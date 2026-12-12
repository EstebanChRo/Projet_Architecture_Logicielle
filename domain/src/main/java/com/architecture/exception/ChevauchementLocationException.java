package com.architecture.exception;

public class ChevauchementLocationException extends ExceptionMetier {
    public ChevauchementLocationException(String message) {
        super(message);
    }

    public ChevauchementLocationException(String message, Throwable cause) {
        super(message, cause);
    }
}
