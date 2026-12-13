package com.architecture.exception;

public class ClientAvecContratsActifsException extends ExceptionMetier {
    public ClientAvecContratsActifsException(String message) {
        super(message);
    }

    public ClientAvecContratsActifsException(String message, Throwable cause) {
        super(message, cause);
    }
}
