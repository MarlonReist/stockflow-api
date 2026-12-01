package com.marlondev.stockflow.dto;

public class EsqueciSenhaResponseDTO {

    private Boolean solicitado;
    private String mensagem;
    public EsqueciSenhaResponseDTO(Boolean solicitado, String mensagem) {
        this.solicitado = solicitado;
        this.mensagem = mensagem;
    }

    public Boolean getSolicitado() {
        return solicitado;
    }

    public String getMensagem() {
        return mensagem;
    }

}
