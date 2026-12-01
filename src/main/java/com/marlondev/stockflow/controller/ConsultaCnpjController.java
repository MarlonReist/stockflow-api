package com.marlondev.stockflow.controller;

import com.marlondev.stockflow.dto.ConsultaCnpjResponseDTO;
import com.marlondev.stockflow.services.ConsultaCnpjService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/consultas/cnpj")
public class ConsultaCnpjController {

    private final ConsultaCnpjService consultaCnpjService;

    public ConsultaCnpjController(ConsultaCnpjService consultaCnpjService) {
        this.consultaCnpjService = consultaCnpjService;
    }

    @GetMapping
    public ConsultaCnpjResponseDTO consultar(@RequestParam String cnpj) {
        return consultaCnpjService.consultar(cnpj);
    }
}
