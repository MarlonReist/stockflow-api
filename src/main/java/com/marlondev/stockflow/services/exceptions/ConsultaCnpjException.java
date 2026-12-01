package com.marlondev.stockflow.services.exceptions;

import org.springframework.http.HttpStatus;

public class ConsultaCnpjException extends RuntimeException {

    private final HttpStatus status;

    public ConsultaCnpjException(HttpStatus status, String mensagem, Throwable causa) {
        super(mensagem, causa);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
