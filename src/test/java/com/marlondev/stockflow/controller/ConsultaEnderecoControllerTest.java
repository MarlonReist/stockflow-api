package com.marlondev.stockflow.controller;

import com.marlondev.stockflow.controller.exceptions.ControllerExceptionHandler;
import com.marlondev.stockflow.services.ConsultaEnderecoService;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ConsultaEnderecoControllerTest {

    @ParameterizedTest
    @EnumSource(value = HttpStatus.class, names = {"BAD_REQUEST", "NOT_FOUND", "SERVICE_UNAVAILABLE"})
    void devolveStatusDaConsultaNoCorpoSemDespachoDeErro(HttpStatus statusDaConsulta) throws Exception {
        var servico = mock(ConsultaEnderecoService.class);
        String mensagem = "Erro na consulta de endereço.";
        when(servico.consultarCep("13010000")).thenThrow(new ResponseStatusException(statusDaConsulta, mensagem));
        var mvc = MockMvcBuilders.standaloneSetup(new ConsultaEnderecoController(servico))
                .setControllerAdvice(new ControllerExceptionHandler())
                .build();

        mvc.perform(get("/consultas/endereco/cep/13010000"))
                .andExpect(status().is(statusDaConsulta.value()))
                .andExpect(result -> assertNull(result.getResponse().getErrorMessage()))
                .andExpect(jsonPath("$.message").value(mensagem));
    }
}
