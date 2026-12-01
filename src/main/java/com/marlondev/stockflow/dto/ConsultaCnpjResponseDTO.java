package com.marlondev.stockflow.dto;

public record ConsultaCnpjResponseDTO(
        String razaoSocial, String nomeFantasia, String telefone, String email, Endereco endereco
) {
    public record Endereco(
            String logradouro, String numero, String complemento, String bairro,
            String municipio, String uf, String cep, Integer codigoMunicipioIbge
    ) {
    }
}
