package com.marlondev.stockflow.services.exceptions;

public class DocumentoException extends DatabaseException {

    private final String campo;

    public DocumentoException(String campo, String mensagem) {
        super(mensagem);
        this.campo = campo;
    }

    public String getCampo() {
        return campo;
    }
}
