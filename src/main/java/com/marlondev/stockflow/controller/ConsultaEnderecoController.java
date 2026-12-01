package com.marlondev.stockflow.controller;

import com.marlondev.stockflow.services.ConsultaEnderecoService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/consultas/endereco")
public class ConsultaEnderecoController {
    private final ConsultaEnderecoService consulta;

    public ConsultaEnderecoController(ConsultaEnderecoService consulta) {
        this.consulta = consulta;
    }

    @GetMapping("/cep/{cep}")
    public ConsultaEnderecoService.Cep buscarCep(@PathVariable String cep) {
        return consulta.consultarCep(cep);
    }

    @GetMapping("/estados")
    public List<ConsultaEnderecoService.Estado> listarEstados() {
        return consulta.estados();
    }

    @GetMapping("/estados/{uf}/municipios")
    public List<ConsultaEnderecoService.Municipio> listarMunicipios(@PathVariable String uf) {
        return consulta.municipios(uf);
    }
}
