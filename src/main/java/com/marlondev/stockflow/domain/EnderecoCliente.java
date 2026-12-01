package com.marlondev.stockflow.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.stream.Collectors;
import java.util.stream.Stream;

@Embeddable
public record EnderecoCliente(
        @Column(name = "endereco_cep", length = 9)
        @NotBlank @Pattern(regexp = "[0-9]{5}-?[0-9]{3}", message = "CEP inválido.")
        String cep,
        @Column(name = "endereco_logradouro") @NotBlank @Size(max = 255) String logradouro,
        @Column(name = "endereco_numero", length = 30) @NotBlank @Size(max = 30) String numero,
        @Column(name = "endereco_complemento") @Size(max = 255) String complemento,
        @Column(name = "endereco_bairro") @NotBlank @Size(max = 255) String bairro,
        @Column(name = "endereco_uf", length = 2) @NotBlank @Pattern(regexp = "[A-Z]{2}") String uf,
        @Column(name = "endereco_municipio") @NotBlank @Size(max = 255) String municipio,
        @Column(name = "endereco_codigo_ibge") Integer codigoMunicipioIbge
) {
    public String formatado() {
        return Stream.of(logradouro, numero, complemento, bairro, municipio, uf, cep)
                .filter(parte -> parte != null && !parte.isBlank())
                .map(String::strip)
                .collect(Collectors.joining(", "));
    }
}
