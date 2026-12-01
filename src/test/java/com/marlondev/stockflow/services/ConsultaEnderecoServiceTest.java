package com.marlondev.stockflow.services;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class ConsultaEnderecoServiceTest {
    private MockRestServiceServer servidor;
    private ConsultaEnderecoService consulta;

    @BeforeEach
    void configurar() {
        var cliente = RestClient.builder();
        servidor = MockRestServiceServer.bindTo(cliente).build();
        consulta = new ConsultaEnderecoService(cliente.build());
    }

    @Test
    void viaCepRetornaCodigoIbgeSemAlterarNumeroOuComplemento() {
        servidor.expect(requestTo("https://viacep.com.br/ws/01001000/json/"))
                .andRespond(withSuccess("""
                        {"logradouro":"Praça da Sé","bairro":"Sé","localidade":"São Paulo",
                        "uf":"SP","ibge":"3550308","complemento":"lado ímpar"}
                        """, MediaType.APPLICATION_JSON));
        var endereco = consulta.consultarCep("01001000");
        assertEquals("São Paulo", endereco.localidade());
        assertEquals("3550308", endereco.ibge());
        servidor.verify();
    }

    @Test
    void cepInvalidoInexistenteEIndisponivel() {
        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class, () -> consulta.consultarCep("123")).getStatusCode());
        servidor.expect(requestTo("https://viacep.com.br/ws/99999999/json/"))
                .andRespond(withSuccess("{\"erro\":\"true\"}", MediaType.APPLICATION_JSON));
        servidor.expect(requestTo("https://viacep.com.br/ws/01001000/json/"))
                .andRespond(withStatus(HttpStatus.BAD_GATEWAY));
        assertEquals(HttpStatus.NOT_FOUND,
                assertThrows(ResponseStatusException.class, () -> consulta.consultarCep("99999999")).getStatusCode());
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE,
                assertThrows(ResponseStatusException.class, () -> consulta.consultarCep("01001000")).getStatusCode());
        servidor.verify();
    }

    @Test
    void consultaLocalidadesPelaUf() {
        String base = "https://servicodados.ibge.gov.br/api/v1/localidades/estados";
        servidor.expect(requestTo(base)).andRespond(withSuccess(
                "[{\"id\":35,\"sigla\":\"SP\",\"nome\":\"São Paulo\"}]", MediaType.APPLICATION_JSON));
        servidor.expect(requestTo(base + "/SP/municipios")).andRespond(withSuccess(
                "[{\"id\":3550308,\"nome\":\"São Paulo\"}]", MediaType.APPLICATION_JSON));
        assertEquals("SP", consulta.estados().getFirst().sigla());
        assertEquals(3550308, consulta.municipios("SP").getFirst().id());
        servidor.verify();
    }
}
