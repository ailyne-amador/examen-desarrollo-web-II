package com.ipss.examen.exception;

import org.springframework.http.HttpStatusCode;

public class ImagenInvalidaException extends RuntimeException {

    private final HttpStatusCode status;

    public ImagenInvalidaException(HttpStatusCode status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatusCode getStatus() {
        return status;
    }
}
