package com.architecture.exception;

public class PermisDejaUtiliseException extends ExceptionMetier {
    public PermisDejaUtiliseException(String message) {
        super(message);
    }

    public PermisDejaUtiliseException(String message, Throwable cause) {
        super(message, cause);
    }
}
