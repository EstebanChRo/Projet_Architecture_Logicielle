package com.architecture.exception;

public class ClientDejaExistantException extends ExceptionMetier {
    public ClientDejaExistantException(String message) {
        super(message);
    }

    public ClientDejaExistantException(String message, Throwable cause) {
        super(message, cause);
    }
}
