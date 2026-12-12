package com.architecture.exception;

public class RessourceIntrouvableException extends ExceptionMetier {
    public RessourceIntrouvableException(String message) {
        super(message);
    }

    public RessourceIntrouvableException(String message, Throwable cause) {
        super(message, cause);
    }
}
