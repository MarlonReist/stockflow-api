package com.marlondev.stockflow.domain;

import com.marlondev.stockflow.domain.enums.TipoPessoaEnum;
import com.marlondev.stockflow.domain.enums.PropriedadeRoteadorEnum;
import jakarta.persistence.*;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

@Table(name = "cliente", uniqueConstraints = {
        @UniqueConstraint(name = "uk_cliente_cpf", columnNames = "cpf"),
        @UniqueConstraint(name = "uk_cliente_cnpj", columnNames = "cnpj")
})
@Entity // indico que essa classe é uma entidade JPA
public class Cliente implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue (strategy = GenerationType.IDENTITY)
    private Long id;
    @Enumerated(EnumType.STRING)
    private TipoPessoaEnum tipoPessoa;
    private String nome;
    private String cpf;
    private String cnpj;
    private String responsavelContato;
    private String telefone;
    private String email;
    private LocalDate dataCadastro;
    private String endereco;
    @Embedded
    private EnderecoCliente enderecoDetalhado;
    @Column(length = 150)
    private String modeloRoteadorPrincipal;
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private PropriedadeRoteadorEnum propriedadeRoteadorPrincipal;
    private LocalDateTime dataAtualizacaoRoteador;
    @ManyToOne
    @JoinColumn(name = "usuario_atualizacao_roteador_id")
    private Usuario usuarioAtualizacaoRoteador;

    public Cliente(){
    }

    public Cliente(String nome, String cpf, String cnpj, String responsavelContato, String telefone, String email, LocalDate dataCadastro, String endereco) {
        this.nome = nome;
        this.cpf = cpf;
        this.telefone = telefone;
        this.email = email;
        this.dataCadastro = dataCadastro;
        this.endereco = endereco;
        this.cnpj = cnpj;
        this.responsavelContato = responsavelContato;
    }

    public TipoPessoaEnum getTipoPessoa() {
        return tipoPessoa;
    }

    public void setTipoPessoa(TipoPessoaEnum tipoPessoa) {
        this.tipoPessoa = tipoPessoa;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getCpf() {
        return cpf;
    }

    public String getCnpj() {
        return cnpj;
    }

    public void setCnpj(String cnpj) {
        this.cnpj = cnpj;
    }

    public String getResponsavelContato() {
        return responsavelContato;
    }

    public void setResponsavelContato(String responsavelContato) {
        this.responsavelContato = responsavelContato;
    }

    public void setCpf(String cpf) {
        this.cpf = cpf;
    }

    public String getTelefone() {
        return telefone;
    }

    public void setTelefone(String telefone) {
        this.telefone = telefone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public LocalDate getDataCadastro() {
        return dataCadastro;
    }

    public void setDataCadastro(LocalDate dataCadastro) {
        this.dataCadastro = dataCadastro;
    }

    public String getEndereco() {
        return enderecoDetalhado == null ? endereco : enderecoDetalhado.formatado();
    }

    public void setEndereco(String endereco) {
        this.endereco = endereco;
    }

    public EnderecoCliente getEnderecoDetalhado() {
        return enderecoDetalhado;
    }

    public void setEnderecoDetalhado(EnderecoCliente enderecoDetalhado) {
        this.enderecoDetalhado = enderecoDetalhado;
    }

    public String getModeloRoteadorPrincipal() { return modeloRoteadorPrincipal; }
    public void setModeloRoteadorPrincipal(String modeloRoteadorPrincipal) { this.modeloRoteadorPrincipal = modeloRoteadorPrincipal; }
    public PropriedadeRoteadorEnum getPropriedadeRoteadorPrincipal() { return propriedadeRoteadorPrincipal; }
    public void setPropriedadeRoteadorPrincipal(PropriedadeRoteadorEnum propriedadeRoteadorPrincipal) { this.propriedadeRoteadorPrincipal = propriedadeRoteadorPrincipal; }
    public LocalDateTime getDataAtualizacaoRoteador() { return dataAtualizacaoRoteador; }
    public void setDataAtualizacaoRoteador(LocalDateTime dataAtualizacaoRoteador) { this.dataAtualizacaoRoteador = dataAtualizacaoRoteador; }
    public Usuario getUsuarioAtualizacaoRoteador() { return usuarioAtualizacaoRoteador; }
    public void setUsuarioAtualizacaoRoteador(Usuario usuarioAtualizacaoRoteador) { this.usuarioAtualizacaoRoteador = usuarioAtualizacaoRoteador; }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        Cliente cliente = (Cliente) o;
        return Objects.equals(id, cliente.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
