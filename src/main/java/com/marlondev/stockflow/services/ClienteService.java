package com.marlondev.stockflow.services;

import com.marlondev.stockflow.domain.Cliente;
import com.marlondev.stockflow.dto.ClienteRequestDTO;
import com.marlondev.stockflow.dto.ClienteResponseDTO;
import com.marlondev.stockflow.dto.ModeloRoteadorSugestaoResponseDTO;
import com.marlondev.stockflow.dto.RoteadorPrincipalHistoricoResponseDTO;
import com.marlondev.stockflow.dto.RoteadorPrincipalRequestDTO;
import com.marlondev.stockflow.domain.Usuario;
import com.marlondev.stockflow.repositories.ClienteRepository;
import com.marlondev.stockflow.domain.enums.TipoPessoaEnum;
import com.marlondev.stockflow.services.exceptions.DatabaseException;
import com.marlondev.stockflow.services.exceptions.ResourceNotFoundException;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ClienteService {

    private final ClienteRepository clienteRepository;
    private final RoteadorPrincipalService roteadorPrincipalService;


    public ClienteService(ClienteRepository clienteRepository, RoteadorPrincipalService roteadorPrincipalService) {
        this.clienteRepository = clienteRepository;
        this.roteadorPrincipalService = roteadorPrincipalService;
    }

    private String validarDocumento(ClienteRequestDTO dto, Long idAtual) {
        if (dto.getTipoPessoa() == TipoPessoaEnum.FISICA) {
            String cpf = DocumentoFiscal.cpf(dto.getCpf(), "CPF é obrigatório para pessoa física!");
            if (clienteRepository.existeOutroCpf(DocumentoFiscal.semMascara(cpf), idAtual)) {
                throw DocumentoFiscal.duplicado("cpf");
            }
            return cpf;
        }

        if (dto.getTipoPessoa() == TipoPessoaEnum.JURIDICA) {
            String cnpj = DocumentoFiscal.cnpj(dto.getCnpj(), "CNPJ é obrigatório para pessoa jurídica!");
            if (dto.getResponsavelContato() == null || dto.getResponsavelContato().isBlank()) {
                throw new DatabaseException("Responsável/contato é obrigatório para pessoa jurídica!");
            }
            if (clienteRepository.existeOutroCnpj(DocumentoFiscal.semMascara(cnpj), idAtual)) {
                throw DocumentoFiscal.duplicado("cnpj");
            }
            return cnpj;
        }

        throw new DatabaseException("Tipo de pessoa inválido!");
    }

    @Transactional
    public ClienteResponseDTO salvarCliente(ClienteRequestDTO dto) {
        String documento = validarDocumento(dto, null);

        Cliente cliente = new Cliente();
        cliente.setDataCadastro(LocalDate.now());
        cliente.setTipoPessoa(dto.getTipoPessoa());
        cliente.setNome(dto.getNome());
        cliente.setCpf(dto.getTipoPessoa() == TipoPessoaEnum.FISICA ? documento : null);
        cliente.setCnpj(dto.getTipoPessoa() == TipoPessoaEnum.JURIDICA ? documento : null);
        cliente.setTelefone(dto.getTelefone());
        cliente.setEmail(dto.getEmail());
        aplicarEndereco(cliente, dto);
        cliente.setResponsavelContato(dto.getTipoPessoa() == TipoPessoaEnum.JURIDICA ? dto.getResponsavelContato() : null);

        return persistirCliente(cliente);
    }

    public ClienteResponseDTO buscarPorId(Long id) {
        Cliente cliente = clienteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(id));
        return new ClienteResponseDTO(cliente);
    }

    public void deletarClientePorId(Long id) {
        buscarPorId(id);
        clienteRepository.deleteById(id);
    }

    public List<ClienteResponseDTO> listarTodos() {
        List<Cliente> list = clienteRepository.findAll();
        return list.stream().map(ClienteResponseDTO::new).collect(Collectors.toList());
    }

    @Transactional
    public ClienteResponseDTO atualizarCliente(Long id, ClienteRequestDTO dto) {
        Cliente existente = clienteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(id));

        String documento = validarDocumento(dto, id);

        existente.setTipoPessoa(dto.getTipoPessoa());
        existente.setNome(dto.getNome());
        existente.setCpf(dto.getTipoPessoa() == TipoPessoaEnum.FISICA ? documento : null);
        existente.setCnpj(dto.getTipoPessoa() == TipoPessoaEnum.JURIDICA ? documento : null);
        aplicarEndereco(existente, dto);
        existente.setTelefone(dto.getTelefone());
        existente.setEmail(dto.getEmail());
        existente.setResponsavelContato(dto.getTipoPessoa() == TipoPessoaEnum.JURIDICA ? dto.getResponsavelContato() : null);

        return persistirCliente(existente);
    }

    private void aplicarEndereco(Cliente cliente, ClienteRequestDTO dto) {
        if (dto.getEnderecoDetalhado() != null) {
            cliente.setEnderecoDetalhado(dto.getEnderecoDetalhado());
        } else if (!java.util.Objects.equals(cliente.getEndereco(), dto.getEndereco())) {
            cliente.setEnderecoDetalhado(null);
            cliente.setEndereco(dto.getEndereco());
        }
    }

    private ClienteResponseDTO persistirCliente(Cliente cliente) {
        String campo = cliente.getTipoPessoa() == TipoPessoaEnum.FISICA ? "cpf" : "cnpj";
        return new ClienteResponseDTO(DocumentoFiscal.persistir(campo, () -> clienteRepository.saveAndFlush(cliente)));
    }

    @Transactional
    public ClienteResponseDTO atualizarRoteadorPrincipal(Long id, RoteadorPrincipalRequestDTO dto, Usuario usuario) {
        Cliente cliente = clienteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(id));
        roteadorPrincipalService.atualizar(cliente, dto, usuario, null);
        return new ClienteResponseDTO(clienteRepository.save(cliente));
    }

    public List<RoteadorPrincipalHistoricoResponseDTO> listarHistoricoRoteador(Long id) {
        buscarPorId(id);
        return roteadorPrincipalService.listarHistorico(id);
    }

    public List<ModeloRoteadorSugestaoResponseDTO> buscarSugestoesRoteador(String consulta, Integer limite) {
        return roteadorPrincipalService.buscarSugestoes(consulta, limite);
    }
}
