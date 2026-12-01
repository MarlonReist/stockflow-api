package com.marlondev.stockflow.services;

import com.marlondev.stockflow.domain.Fornecedor;
import com.marlondev.stockflow.dto.FornecedorRequestDTO;
import com.marlondev.stockflow.dto.FornecedorResponseDTO;
import com.marlondev.stockflow.repositories.FornecedorRepository;
import com.marlondev.stockflow.services.exceptions.ResourceNotFoundException;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class FornecedorService {

    private final FornecedorRepository fornecedorRepository;

    public FornecedorService(FornecedorRepository fornecedorRepository) {
        this.fornecedorRepository = fornecedorRepository;
    }

    @Transactional
    public FornecedorResponseDTO salvarFornecedor(FornecedorRequestDTO dto){
        String cnpj = validarCnpj(dto.getCnpj(), null);
        Fornecedor fornecedor = new Fornecedor();
        fornecedor.setNome(dto.getNome());
        fornecedor.setCnpj(cnpj);
        return persistirFornecedor(fornecedor);
    }

    public FornecedorResponseDTO buscarPorId(Long id){
        Fornecedor fornecedor = fornecedorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(id));
        return new FornecedorResponseDTO(fornecedor);
    }

    public void deletarFornecedorPorId(Long id){
        buscarPorId(id);
        fornecedorRepository.deleteById(id);
    }

    public List<FornecedorResponseDTO> listarTodos(){
        List<Fornecedor> list = fornecedorRepository.findAll();
        return list.stream().map(FornecedorResponseDTO::new).collect(Collectors.toList());
    }

    @Transactional
    public FornecedorResponseDTO atualizarFornecedor(Long id, FornecedorRequestDTO dto){
        Fornecedor existente = fornecedorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(id));
        String cnpj = validarCnpj(dto.getCnpj(), id);
        existente.setNome(dto.getNome());
        existente.setCnpj(cnpj);
        return persistirFornecedor(existente);
    }

    private FornecedorResponseDTO persistirFornecedor(Fornecedor fornecedor) {
        return new FornecedorResponseDTO(DocumentoFiscal.persistir("cnpj",
                () -> fornecedorRepository.saveAndFlush(fornecedor)));
    }

    private String validarCnpj(String valor, Long idAtual) {
        String cnpj = DocumentoFiscal.cnpj(valor, "CNPJ é obrigatório!");
        if (fornecedorRepository.existeOutroCnpj(DocumentoFiscal.semMascara(cnpj), idAtual)) {
            throw DocumentoFiscal.duplicado("cnpj");
        }
        return cnpj;
    }
}
