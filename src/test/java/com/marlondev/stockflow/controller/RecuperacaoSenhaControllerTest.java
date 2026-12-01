package com.marlondev.stockflow.controller;

import com.marlondev.stockflow.controller.exceptions.ControllerExceptionHandler;
import com.marlondev.stockflow.domain.RecuperacaoSenha;
import com.marlondev.stockflow.domain.Usuario;
import com.marlondev.stockflow.domain.enums.PerfilUsuario;
import com.marlondev.stockflow.domain.enums.StatusUsuario;
import com.marlondev.stockflow.repositories.RecuperacaoSenhaRepository;
import com.marlondev.stockflow.repositories.UsuarioRepository;
import com.marlondev.stockflow.services.AuthService;
import com.marlondev.stockflow.services.EmailService;
import com.marlondev.stockflow.services.RecuperacaoSenhaService;
import com.marlondev.stockflow.services.exceptions.DatabaseException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class RecuperacaoSenhaControllerTest {

    private static final String EMAIL = "estoque+teste@example.com";

    @Mock private AuthService auth;
    @Mock private UsuarioRepository usuarios;
    @Mock private RecuperacaoSenhaRepository recuperacoes;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private EmailService emailService;

    private MockMvc http;

    @BeforeEach
    void preparar() {
        var service = new RecuperacaoSenhaService(usuarios, recuperacoes, passwordEncoder, emailService);
        ReflectionTestUtils.setField(service, "frontendUrl", "https://stockflow.example");
        http = MockMvcBuilders.standaloneSetup(new AuthController(auth, service))
                .setControllerAdvice(new ControllerExceptionHandler())
                .build();
    }

    @Test
    void rejeitaEmailAusenteOuInvalidoAntesDeConsultarUsuario() throws Exception {
        for (String corpo : new String[]{"{}", "{\"login\":\"  \"}"}) {
            solicitar(corpo).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.erros.login").value("Informe seu e-mail."));
        }
        for (String login : new String[]{"usuario", "usuario@host", "a..b@example.com", "a@-example.com"}) {
            solicitar("{\"login\":\"" + login + "\"}").andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Informe um e-mail válido."))
                    .andExpect(jsonPath("$.erros.login").value("Informe um e-mail válido."));
        }
        verifyNoInteractions(usuarios, recuperacoes, emailService);
    }

    @Test
    void exceptionHandlerRetornaTodosOsCamposInvalidos() throws Exception {
        http.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.login").value("Login é obrigatório!"))
                .andExpect(jsonPath("$.erros.senha").value("Senha é obrigatória!"));
        verifyNoInteractions(auth);
    }

    @Test
    void retornaMesmaRespostaPublicaEValidaTokenDoLinkEnviado() throws Exception {
        when(usuarios.findByLogin(EMAIL)).thenReturn(Optional.of(usuarioAtivo()));

        String respostaAtivo = solicitar("{\"login\":\" " + EMAIL + " \"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.solicitado").value(true))
                .andExpect(jsonPath("$.token").doesNotHaveJsonPath())
                .andReturn().getResponse().getContentAsString();

        assertThat(respostaAtivo).isEqualTo(respostaDeEmailDesconhecido());

        var link = ArgumentCaptor.forClass(String.class);
        verify(emailService).enviarRecuperacaoSenha(eq(EMAIL), eq("Usuário de teste"), link.capture());
        String prefixo = "https://stockflow.example/redefinir-senha?token=";
        assertThat(link.getValue()).startsWith(prefixo);
        String token = link.getValue().substring(prefixo.length());
        assertThat(token).hasSize(64);

        var registro = ArgumentCaptor.forClass(RecuperacaoSenha.class);
        verify(recuperacoes).save(registro.capture());
        String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(token.getBytes(StandardCharsets.UTF_8)));
        assertThat(registro.getValue().getTokenHash()).isEqualTo(hash);
        when(recuperacoes.findByTokenHash(hash)).thenReturn(Optional.of(registro.getValue()));

        http.perform(get("/auth/recuperacao-senha/validar").param("token", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valido").value(true));
    }

    @Test
    void falhaDeEnvioMantemRespostaPublicaGenerica() throws Exception {
        when(usuarios.findByLogin(EMAIL)).thenReturn(Optional.of(usuarioAtivo()));
        doThrow(new DatabaseException("Falha de envio"))
                .when(emailService).enviarRecuperacaoSenha(eq(EMAIL), anyString(), anyString());

        String resposta = solicitar("{\"login\":\"" + EMAIL + "\"}")
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(resposta).isEqualTo(respostaDeEmailDesconhecido());
    }

    private String respostaDeEmailDesconhecido() throws Exception {
        return solicitar("{\"login\":\"outro@example.com\"}")
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    private ResultActions solicitar(String corpo) throws Exception {
        return http.perform(post("/auth/esqueci-senha").contentType(MediaType.APPLICATION_JSON).content(corpo));
    }

    private Usuario usuarioAtivo() {
        return new Usuario(1L, "Usuário de teste", EMAIL, null, PerfilUsuario.USUARIO, StatusUsuario.ATIVO, null);
    }
}
