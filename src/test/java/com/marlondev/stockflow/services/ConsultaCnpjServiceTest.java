package com.marlondev.stockflow.services;

import com.marlondev.stockflow.controller.ConsultaCnpjController;
import com.marlondev.stockflow.controller.exceptions.ControllerExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.RestClient;

import java.net.http.HttpTimeoutException;

import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ConsultaCnpjServiceTest {

    private MockRestServiceServer brasilApi;
    private MockMvc mvc;

    @BeforeEach
    void configurar() {
        RestClient.Builder cliente = RestClient.builder().baseUrl("https://brasilapi.com.br");
        brasilApi = MockRestServiceServer.bindTo(cliente).build();
        mvc = MockMvcBuilders.standaloneSetup(new ConsultaCnpjController(new ConsultaCnpjService(cliente.build())))
                .setControllerAdvice(new ControllerExceptionHandler())
                .build();
    }

    @ParameterizedTest
    @CsvSource({
            "11.222.333/0001-81,11222333000181",
            "e2.uff.dsc/0001-35,E2UFFDSC000135"
    })
    void consultaSemMascaraEMapeiaSomenteCamposDoCadastro(String entrada, String cnpj) throws Exception {
        brasilApi.expect(requestTo(url(cnpj))).andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        {
                          "razao_social": "EMPRESA DE TESTE", "nome_fantasia": "LOJA",
                          "ddd_telefone_1": "", "ddd_telefone_2": "1123456789",
                          "email": "teste@example.com", "descricao_tipo_de_logradouro": "RUA",
                          "logradouro": "CENTRAL", "numero": "10", "bairro": "CENTRO",
                          "municipio": "SAO PAULO", "uf": "SP", "cep": "01001000",
                          "codigo_municipio_ibge": 3550308, "qsa": [{"nome_socio":"IGNORADO"}]
                        }
                        """, MediaType.APPLICATION_JSON));

        mvc.perform(get("/consultas/cnpj").param("cnpj", entrada))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.razaoSocial").value("EMPRESA DE TESTE"))
                .andExpect(jsonPath("$.nomeFantasia").value("LOJA"))
                .andExpect(jsonPath("$.telefone").value("1123456789"))
                .andExpect(jsonPath("$.email").value("teste@example.com"))
                .andExpect(jsonPath("$.endereco.logradouro").value("RUA CENTRAL"))
                .andExpect(jsonPath("$.endereco.cep").value("01001000"))
                .andExpect(jsonPath("$.endereco.codigoMunicipioIbge").value(3550308))
                .andExpect(jsonPath("$.qsa").doesNotExist());
        brasilApi.verify();
    }

    @Test
    void cnpjInvalidoNaoChegaAoProvedor() throws Exception {
        mvc.perform(get("/consultas/cnpj").param("cnpj", "E2UFFDSC000136"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campo").value("cnpj"));
        brasilApi.verify();
    }

    @ParameterizedTest
    @CsvSource({
            "NOT_FOUND,404", "BAD_REQUEST,503", "TOO_MANY_REQUESTS,503",
            "INTERNAL_SERVER_ERROR,503", "REQUEST_TIMEOUT,504", "GATEWAY_TIMEOUT,504"
    })
    void padronizaFalhasDaBrasilApi(HttpStatus upstream, int statusEsperado) throws Exception {
        brasilApi.expect(requestTo(url("11222333000181"))).andRespond(withStatus(upstream));
        mvc.perform(get("/consultas/cnpj").param("cnpj", "11222333000181"))
                .andExpect(status().is(statusEsperado))
                .andExpect(jsonPath("$.error").value("ConsultaCnpjException"));
        brasilApi.verify();
    }

    @Test
    void timeoutRetorna504() throws Exception {
        brasilApi.expect(requestTo(url("11222333000181")))
                .andRespond(withException(new HttpTimeoutException("timeout")));
        mvc.perform(get("/consultas/cnpj").param("cnpj", "11222333000181"))
                .andExpect(status().isGatewayTimeout())
                .andExpect(jsonPath("$.message").value("A consulta de CNPJ demorou demais."));
        brasilApi.verify();
    }

    private String url(String cnpj) {
        return "https://brasilapi.com.br/api/cnpj/v1/" + cnpj;
    }
}
