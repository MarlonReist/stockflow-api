package com.marlondev.stockflow.controller;

import com.marlondev.stockflow.controller.exceptions.ControllerExceptionHandler;
import com.marlondev.stockflow.domain.Almoxarifado;
import com.marlondev.stockflow.domain.Categoria;
import com.marlondev.stockflow.domain.Fornecedor;
import com.marlondev.stockflow.domain.Produto;
import com.marlondev.stockflow.domain.enums.TipoMovimentacao;
import com.marlondev.stockflow.dto.EntradaEstoqueRequestDTO;
import com.marlondev.stockflow.repositories.AlmoxarifadoEstoqueRepository;
import com.marlondev.stockflow.repositories.MovimentacaoEstoqueRepository;
import com.marlondev.stockflow.services.EntradaEstoqueService;
import com.marlondev.stockflow.services.EntradaItemService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class FinalizacaoCompraIntegrationTest {

    @Autowired private EntityManager entityManager;
    @Autowired private EntradaEstoqueService compras;
    @Autowired private EntradaItemService itens;
    @Autowired private AlmoxarifadoEstoqueRepository estoques;
    @Autowired private MovimentacaoEstoqueRepository movimentacoes;

    @Test
    void compraFinalizadaMantemItensSaldoEUmaMovimentacaoMesmoComReenvio() throws Exception {
        var fornecedor = new Fornecedor(null, "Fornecedor de teste", "11.222.333/0001-81");
        var almoxarifado = new Almoxarifado(null, "Almoxarifado de teste", false);
        var categoria = new Categoria(null, "Redes");
        entityManager.persist(fornecedor);
        entityManager.persist(almoxarifado);
        entityManager.persist(categoria);
        var produto = new Produto(null, "Roteador de teste", 15.0, categoria, null, null);
        entityManager.persist(produto);

        Long entradaId = compras.salvar(new EntradaEstoqueRequestDTO(
                fornecedor.getId(), almoxarifado.getId(), "123", null, null, 30.0)).getId();
        var http = MockMvcBuilders.standaloneSetup(new EntradaEstoqueController(compras), new EntradaItemController(itens))
                .setControllerAdvice(new ControllerExceptionHandler())
                .build();

        http.perform(post("/entrada_itens").contentType(MediaType.APPLICATION_JSON).content("""
                {"entradaEstoqueId":%d,"produtoId":%d,"quantidade":2,"valorUnitario":15}
                """.formatted(entradaId, produto.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.produtoNome").value("Roteador de teste"));
        entityManager.flush();
        entityManager.clear();
        assertSaldoEHistorico(entradaId, almoxarifado.getId(), produto.getId());

        http.perform(patch("/entrada_estoque/{id}/finalizar", entradaId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FINALIZADA"))
                .andExpect(jsonPath("$.totalCalculadoItens").value(30.0));
        entityManager.flush();
        entityManager.clear();

        http.perform(get("/entrada_estoque/{id}", entradaId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FINALIZADA"))
                .andExpect(jsonPath("$.itens.length()").value(1))
                .andExpect(jsonPath("$.itens[0].produtoId").value(produto.getId()))
                .andExpect(jsonPath("$.itens[0].produtoNome").value("Roteador de teste"))
                .andExpect(jsonPath("$.itens[0].quantidade").value(2));
        http.perform(get("/entrada_itens"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].entradaEstoqueId").value(entradaId))
                .andExpect(jsonPath("$[0].produtoId").value(produto.getId()))
                .andExpect(jsonPath("$[0].produtoNome").value("Roteador de teste"));
        http.perform(patch("/entrada_estoque/{id}/finalizar", entradaId))
                .andExpect(status().isBadRequest());
        assertSaldoEHistorico(entradaId, almoxarifado.getId(), produto.getId());
    }

    private void assertSaldoEHistorico(Long entradaId, Long almoxarifadoId, Long produtoId) {
        assertThat(estoques.findByAlmoxarifadoIdAndProdutoId(almoxarifadoId, produtoId).orElseThrow().getQuantidade())
                .isEqualTo(2);
        assertThat(movimentacoes.findAll()).filteredOn(movimento ->
                movimento.getEntradaEstoque() != null && entradaId.equals(movimento.getEntradaEstoque().getId()))
                .singleElement().satisfies(movimento -> {
                    assertThat(movimento.getTipo()).isEqualTo(TipoMovimentacao.ENTRADA);
                    assertThat(movimento.getProduto().getId()).isEqualTo(produtoId);
                    assertThat(movimento.getQuantidade()).isEqualTo(2);
                });
    }
}
