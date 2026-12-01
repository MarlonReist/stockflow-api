package com.marlondev.stockflow.services;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.marlondev.stockflow.dto.ConsultaCnpjResponseDTO;
import com.marlondev.stockflow.services.exceptions.ConsultaCnpjException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.net.SocketTimeoutException;
import java.net.http.HttpClient;
import java.net.http.HttpTimeoutException;
import java.time.Duration;

@Service
public class ConsultaCnpjService {

    private final RestClient brasilApi;

    public ConsultaCnpjService() {
        this(criarClienteBrasilApi());
    }

    ConsultaCnpjService(RestClient brasilApi) {
        this.brasilApi = brasilApi;
    }

    public ConsultaCnpjResponseDTO consultar(String valor) {
        String cnpj = DocumentoFiscal.semMascara(DocumentoFiscal.cnpj(valor, "CNPJ é obrigatório!"));
        try {
            DadosBrasilApi dados = brasilApi.get()
                    .uri("/api/cnpj/v1/{cnpj}", cnpj)
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(DadosBrasilApi.class);
            if (dados == null) {
                throw indisponivel(null);
            }
            return dados.paraResposta();
        } catch (HttpClientErrorException.NotFound e) {
            throw new ConsultaCnpjException(HttpStatus.NOT_FOUND, "CNPJ não encontrado na BrasilAPI.", e);
        } catch (RestClientException e) {
            boolean timeoutDoProvedor = e instanceof RestClientResponseException resposta
                    && (resposta.getStatusCode() == HttpStatus.GATEWAY_TIMEOUT
                        || resposta.getStatusCode() == HttpStatus.REQUEST_TIMEOUT);
            if (timeoutDoProvedor || e.contains(HttpTimeoutException.class) || e.contains(SocketTimeoutException.class)) {
                throw new ConsultaCnpjException(HttpStatus.GATEWAY_TIMEOUT, "A consulta de CNPJ demorou demais.", e);
            }
            throw indisponivel(e);
        }
    }

    private static RestClient criarClienteBrasilApi() {
        HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofSeconds(5));
        return RestClient.builder()
                .baseUrl("https://brasilapi.com.br")
                .requestFactory(factory)
                .build();
    }

    private static ConsultaCnpjException indisponivel(Throwable causa) {
        return new ConsultaCnpjException(HttpStatus.SERVICE_UNAVAILABLE, "A consulta de CNPJ está indisponível.", causa);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record DadosBrasilApi(
            @JsonProperty("razao_social") String razaoSocial,
            @JsonProperty("nome_fantasia") String nomeFantasia,
            @JsonProperty("ddd_telefone_1") String telefone1,
            @JsonProperty("ddd_telefone_2") String telefone2,
            @JsonProperty("descricao_tipo_de_logradouro") String tipoLogradouro,
            String email, String logradouro, String numero, String complemento, String bairro,
            String municipio, String uf, String cep,
            @JsonProperty("codigo_municipio_ibge") Integer codigoMunicipioIbge
    ) {
        ConsultaCnpjResponseDTO paraResposta() {
            String rua = logradouro;
            if (logradouro != null && !logradouro.isBlank() && tipoLogradouro != null && !tipoLogradouro.isBlank()) {
                rua = tipoLogradouro.strip() + " " + logradouro.strip();
            }
            String telefone = telefone1 == null || telefone1.isBlank() ? telefone2 : telefone1;
            return new ConsultaCnpjResponseDTO(razaoSocial, nomeFantasia, telefone, email,
                    new ConsultaCnpjResponseDTO.Endereco(rua, numero, complemento, bairro,
                            municipio, uf, cep, codigoMunicipioIbge));
        }
    }
}
