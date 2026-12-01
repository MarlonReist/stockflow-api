package com.marlondev.stockflow.controller;

import com.marlondev.stockflow.controller.exceptions.ControllerExceptionHandler;
import com.marlondev.stockflow.domain.Cliente;
import com.marlondev.stockflow.domain.Colaborador;
import com.marlondev.stockflow.domain.Fornecedor;
import com.marlondev.stockflow.domain.enums.TipoPessoaEnum;
import com.marlondev.stockflow.repositories.ClienteRepository;
import com.marlondev.stockflow.repositories.ColaboradorRepository;
import com.marlondev.stockflow.repositories.FornecedorRepository;
import com.marlondev.stockflow.repositories.UsuarioRepository;
import com.marlondev.stockflow.services.ClienteService;
import com.marlondev.stockflow.services.ColaboradorService;
import com.marlondev.stockflow.services.FornecedorService;
import com.marlondev.stockflow.services.RoteadorPrincipalService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.sql.SQLIntegrityConstraintViolationException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DocumentoFiscalControllerTest {

    private final ClienteRepository clientes = mock(ClienteRepository.class);
    private final ColaboradorRepository colaboradores = mock(ColaboradorRepository.class);
    private final FornecedorRepository fornecedores = mock(FornecedorRepository.class);
    private final Cliente cliente = new Cliente();
    private final Colaborador colaborador = new Colaborador();
    private final Fornecedor fornecedor = new Fornecedor();
    private MockMvc mvc;

    @BeforeEach
    void configurar() {
        cliente.setId(1L);
        cliente.setTipoPessoa(TipoPessoaEnum.FISICA);
        cliente.setCpf("529.982.247-25");
        colaborador.setId(1L);
        fornecedor.setId(1L);
        when(clientes.findById(1L)).thenReturn(Optional.of(cliente));
        when(colaboradores.findById(1L)).thenReturn(Optional.of(colaborador));
        when(fornecedores.findById(1L)).thenReturn(Optional.of(fornecedor));
        when(clientes.saveAndFlush(any(Cliente.class))).thenAnswer(inv -> inv.getArgument(0));
        when(colaboradores.saveAndFlush(any(Colaborador.class))).thenAnswer(inv -> inv.getArgument(0));
        when(fornecedores.saveAndFlush(any(Fornecedor.class))).thenAnswer(inv -> inv.getArgument(0));
        mvc = MockMvcBuilders.standaloneSetup(
                        new ClienteController(new ClienteService(clientes, mock(RoteadorPrincipalService.class))),
                        new ColaboradorController(new ColaboradorService(colaboradores, mock(UsuarioRepository.class))),
                        new FornecedorController(new FornecedorService(fornecedores)))
                .setControllerAdvice(new ControllerExceptionHandler())
                .build();
    }

    @ParameterizedTest
    @CsvSource({
            "clientes, cpf, 529.982.247-24",
            "clientes, cpf, 52998224735",
            "clientes, cpf, 111.111.111-11",
            "clientes, cpf, 529.982",
            "colaboradores, cpf, 529x98224725",
            "colaboradores, cpf, 529-982-24725",
            "clientes, cnpj, 11.222.333/0001-82",
            "clientes, cnpj, 00.000.000/0000-00",
            "clientes, cnpj, 12.ABC.345/01DE-A5",
            "fornecedores, cnpj, 12.ABC.345/01DE-36",
            "fornecedores, cnpj, 12.ABC.345/01DE-45",
            "fornecedores, cnpj, 12.ABC.345/01DE",
            "fornecedores, cnpj, 12.ABC.345#01DE-35",
            "fornecedores, cnpj, 12.ßBC.345/01DE-35"
    })
    void postEPutRejeitamDocumentoInvalido(String recurso, String campo, String invalido) throws Exception {
        String corpo = corpo(campo, invalido);
        mvc.perform(post("/" + recurso).contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.path").value("/" + recurso))
                .andExpect(jsonPath("$.campo").value(campo))
                .andExpect(jsonPath("$.message").value(campo.equals("cpf") ? "CPF inválido!" : "CNPJ inválido!"));
        mvc.perform(put("/" + recurso + "/1").contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campo").value(campo));
        verify(clientes, never()).saveAndFlush(any());
        verify(colaboradores, never()).saveAndFlush(any());
        verify(fornecedores, never()).saveAndFlush(any());
    }

    @ParameterizedTest
    @CsvSource({
            "clientes, cpf, 52998224725, 529.982.247-25",
            "colaboradores, cpf, 529.982.247-25, 529.982.247-25",
            "colaboradores, cpf, ' 012.345.678-90 ', 012.345.678-90",
            "clientes, cnpj, 11222333000181, 11.222.333/0001-81",
            "fornecedores, cnpj, 11.222.333/0001-81, 11.222.333/0001-81",
            "clientes, cnpj, 12abc34501de35, 12.ABC.345/01DE-35",
            "clientes, cnpj, E2UFFDSC000135, E2.UFF.DSC/0001-35",
            "fornecedores, cnpj, 12.ABC.345/01DE-35, 12.ABC.345/01DE-35",
            "fornecedores, cnpj, 00.000.000/E08G-12, 00.000.000/E08G-12"
    })
    void postEPutAceitamDocumentoValido(String recurso, String campo, String valor, String formatado) throws Exception {
        String corpo = corpo(campo, valor);
        mvc.perform(post("/" + recurso).contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$." + campo).value(formatado))
                .andExpect(jsonPath("$.campo").doesNotExist());
        mvc.perform(put("/" + recurso + "/1").contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$." + campo).value(formatado));
    }

    @ParameterizedTest
    @CsvSource({
            "clientes, cpf, CPF é obrigatório para pessoa física!",
            "clientes, cnpj, CNPJ é obrigatório para pessoa jurídica!",
            "colaboradores, cpf, CPF é obrigatório!",
            "fornecedores, cnpj, CNPJ é obrigatório!"
    })
    void exigeDocumentoDoTipoSelecionado(String recurso, String campo, String mensagem) throws Exception {
        String corpo = corpo(campo, " ").replace(", \"" + campo + "\":\" \"", "");
        mvc.perform(post("/" + recurso).contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campo").value(campo))
                .andExpect(jsonPath("$.message").value(mensagem));
    }

    @Test
    void trocarTipoLimpaDocumentoInativoEContatoDePessoaJuridica() throws Exception {
        String juridica = corpo("cnpj", "12abc34501de35").replace("}", ", \"cpf\":\"inativo\"}");
        mvc.perform(put("/clientes/1").contentType(MediaType.APPLICATION_JSON).content(juridica))
                .andExpect(status().isOk());
        assertEquals(TipoPessoaEnum.JURIDICA, cliente.getTipoPessoa());
        assertEquals("12.ABC.345/01DE-35", cliente.getCnpj());
        assertEquals("Contato", cliente.getResponsavelContato());
        assertNull(cliente.getCpf());
        verify(clientes, never()).existeOutroCpf(any(), any());

        String fisica = corpo("cpf", "52998224725").replace("}", ", \"cnpj\":\"inativo\"}");
        mvc.perform(put("/clientes/1").contentType(MediaType.APPLICATION_JSON).content(fisica))
                .andExpect(status().isOk());
        assertEquals(TipoPessoaEnum.FISICA, cliente.getTipoPessoa());
        assertEquals("529.982.247-25", cliente.getCpf());
        assertNull(cliente.getCnpj());
        assertNull(cliente.getResponsavelContato());
    }

    @ParameterizedTest
    @CsvSource({"clientes,cpf", "clientes,cnpj", "colaboradores,cpf", "fornecedores,cnpj"})
    void duplicadoUsaMesmaChaveComOuSemMascaraEIgnoraProprioId(String recurso, String campo) throws Exception {
        if (recurso.equals("clientes") && campo.equals("cpf")) {
            when(clientes.existeOutroCpf("52998224725", null)).thenReturn(true);
            when(clientes.existeOutroCpf("52998224725", 1L)).thenReturn(true, false);
        } else if (recurso.equals("clientes")) {
            when(clientes.existeOutroCnpj("12ABC34501DE35", null)).thenReturn(true);
            when(clientes.existeOutroCnpj("12ABC34501DE35", 1L)).thenReturn(true, false);
        } else if (recurso.equals("colaboradores")) {
            when(colaboradores.existeOutroCpf("52998224725", null)).thenReturn(true);
            when(colaboradores.existeOutroCpf("52998224725", 1L)).thenReturn(true, false);
        } else {
            when(fornecedores.existeOutroCnpj("12ABC34501DE35", null)).thenReturn(true);
            when(fornecedores.existeOutroCnpj("12ABC34501DE35", 1L)).thenReturn(true, false);
        }
        String comMascara = campo.equals("cpf") ? "529.982.247-25" : "12.ABC.345/01DE-35";
        String semMascara = campo.equals("cpf") ? "52998224725" : "12abc34501de35";
        mvc.perform(post("/" + recurso).contentType(MediaType.APPLICATION_JSON).content(corpo(campo, comMascara)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campo").value(campo));
        mvc.perform(put("/" + recurso + "/1").contentType(MediaType.APPLICATION_JSON).content(corpo(campo, semMascara)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campo").value(campo));
        mvc.perform(put("/" + recurso + "/1").contentType(MediaType.APPLICATION_JSON).content(corpo(campo, semMascara)))
                .andExpect(status().isOk());
    }

    @Test
    void violacaoDoIndiceUnicoMantemErroDeDocumento() throws Exception {
        when(clientes.saveAndFlush(any(Cliente.class))).thenThrow(new DataIntegrityViolationException("Duplicado",
                new SQLIntegrityConstraintViolationException("Chave duplicada", "23000", 1062)));
        mvc.perform(post("/clientes").contentType(MediaType.APPLICATION_JSON).content(corpo("cpf", "52998224725")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campo").value("cpf"))
                .andExpect(jsonPath("$.message").value("Esse CPF já existe!"));
    }

    @Test
    void aceitaEnderecoEstruturadoEMantemContratoTextual() throws Exception {
        String dados = corpo("cpf", "52998224725").replace("\"endereco\":\"Rua de teste\"", """
                "enderecoDetalhado":{"cep":"01001-000","logradouro":"Praça da Sé","numero":"10",
                "bairro":"Sé","uf":"SP","municipio":"São Paulo","codigoMunicipioIbge":3550308}
                """);
        mvc.perform(post("/clientes").contentType(MediaType.APPLICATION_JSON).content(dados))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.endereco").value("Praça da Sé, 10, Sé, São Paulo, SP, 01001-000"))
                .andExpect(jsonPath("$.enderecoDetalhado.codigoMunicipioIbge").value(3550308));
        mvc.perform(put("/clientes/1").contentType(MediaType.APPLICATION_JSON).content(dados))
                .andExpect(status().isOk());
        mvc.perform(put("/clientes/1").contentType(MediaType.APPLICATION_JSON)
                        .content(corpo("cpf", "52998224725").replace("Rua de teste", cliente.getEndereco())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enderecoDetalhado.cep").value("01001-000"));
        mvc.perform(post("/clientes").contentType(MediaType.APPLICATION_JSON)
                        .content(dados.replace("01001-000", "01001")))
                .andExpect(status().isBadRequest());
    }

    private String corpo(String campo, String valor) {
        String tipo = campo.equals("cpf") ? "FISICA" : "JURIDICA";
        return """
                {"nome":"Teste", "cargo":"Técnico", "telefone":"123", "email":"teste@example.com",
                 "endereco":"Rua de teste", "tipoPessoa":"%s", "responsavelContato":"Contato", "%s":"%s"}
                """.formatted(tipo, campo, valor);
    }
}
