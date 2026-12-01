package com.marlondev.stockflow.services;

import com.marlondev.stockflow.domain.Colaborador;
import com.marlondev.stockflow.dto.ColaboradorRequestDTO;
import com.marlondev.stockflow.dto.ColaboradorResponseDTO;
import com.marlondev.stockflow.repositories.ColaboradorRepository;
import com.marlondev.stockflow.repositories.UsuarioRepository;
import com.marlondev.stockflow.services.exceptions.DatabaseException;
import com.marlondev.stockflow.services.exceptions.ResourceNotFoundException;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ColaboradorService {

    private final ColaboradorRepository colaboradorRepository;
    private final UsuarioRepository usuarioRepository;


    public ColaboradorService(ColaboradorRepository colaboradorRepository, UsuarioRepository usuarioRepository) {
        this.colaboradorRepository = colaboradorRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional
    public ColaboradorResponseDTO salvarColaborador(ColaboradorRequestDTO dto){
        String cpf = validarCpf(dto.getCpf(), null);
        Colaborador colaborador = new Colaborador();
        colaborador.setNome(dto.getNome());
        colaborador.setCpf(cpf);
        colaborador.setCargo(dto.getCargo());
        colaborador.setTelefone(dto.getTelefone());
        return persistirColaborador(colaborador);
    }

    public ColaboradorResponseDTO buscarPorId(Long id){
        Colaborador colaboradorExiste = colaboradorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(id));
        return new ColaboradorResponseDTO(colaboradorExiste);
    }

    public void deletarColaboradorPorId(Long id){
        buscarPorId(id);

        if (usuarioRepository.existsByColaboradorId(id)) {
            throw new DatabaseException("Não é possível excluir colaborador vinculado a um usuário.");
        }

        colaboradorRepository.deleteById(id);
    }
    public List<ColaboradorResponseDTO> listarTodos(){
        List<Colaborador> list = colaboradorRepository.findAll();
        return list.stream().map(ColaboradorResponseDTO::new).collect(Collectors.toList());
    }

    @Transactional
    public ColaboradorResponseDTO atualizarColaborador(Long id, ColaboradorRequestDTO dto){
        Colaborador existente = colaboradorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(id));
        String cpf = validarCpf(dto.getCpf(), id);
        existente.setNome(dto.getNome());
        existente.setCpf(cpf);
        existente.setCargo(dto.getCargo());
        existente.setTelefone(dto.getTelefone());
        return persistirColaborador(existente);
    }

    private ColaboradorResponseDTO persistirColaborador(Colaborador colaborador) {
        return new ColaboradorResponseDTO(DocumentoFiscal.persistir("cpf",
                () -> colaboradorRepository.saveAndFlush(colaborador)));
    }

    private String validarCpf(String valor, Long idAtual) {
        String cpf = DocumentoFiscal.cpf(valor, "CPF é obrigatório!");
        if (colaboradorRepository.existeOutroCpf(DocumentoFiscal.semMascara(cpf), idAtual)) {
            throw DocumentoFiscal.duplicado("cpf");
        }
        return cpf;
    }
}
