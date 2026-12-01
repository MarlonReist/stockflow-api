package com.marlondev.stockflow.services;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;

@Service
public class ConsultaEnderecoService {
    private static final String IBGE = "https://servicodados.ibge.gov.br/api/v1/localidades/estados";
    private final RestClient http;

    public ConsultaEnderecoService() {
        this(criarCliente());
    }

    ConsultaEnderecoService(RestClient http) {
        this.http = http;
    }

    private static RestClient criarCliente() {
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3)).build());
        factory.setReadTimeout(Duration.ofSeconds(5));
        return RestClient.builder().requestFactory(factory).build();
    }

    public Cep consultarCep(String cep) {
        if (!cep.matches("[0-9]{8}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "CEP inválido.");
        }
        Cep resultado = buscar("https://viacep.com.br/ws/" + cep + "/json/", new ParameterizedTypeReference<Cep>() {});
        if (Boolean.TRUE.equals(resultado.erro())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "CEP não encontrado.");
        }
        return resultado;
    }

    public List<Estado> estados() {
        return buscar(IBGE, new ParameterizedTypeReference<List<Estado>>() {});
    }

    public List<Municipio> municipios(String uf) {
        if (!uf.matches("[A-Z]{2}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Estado inválido.");
        }
        return buscar(IBGE + "/" + uf + "/municipios", new ParameterizedTypeReference<List<Municipio>>() {});
    }

    private <T> T buscar(String uri, ParameterizedTypeReference<T> tipo) {
        try {
            T resposta = http.get().uri(uri).retrieve().body(tipo);
            if (resposta != null) return resposta;
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Consulta de endereço indisponível.", e);
        }
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Consulta de endereço indisponível.");
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Cep(String logradouro, String bairro, String localidade, String uf, String ibge, Boolean erro) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Estado(String sigla, String nome) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Municipio(Integer id, String nome) {}
}
