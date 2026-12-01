package com.marlondev.stockflow.controller.exceptions;

import com.marlondev.stockflow.services.exceptions.DatabaseException;
import com.marlondev.stockflow.services.exceptions.ConsultaCnpjException;
import com.marlondev.stockflow.services.exceptions.DocumentoException;
import com.marlondev.stockflow.services.exceptions.ForbiddenException;
import com.marlondev.stockflow.services.exceptions.ResourceNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@ControllerAdvice
public class ControllerExceptionHandler {

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<StandardError> erroHttp(ResponseStatusException e, HttpServletRequest request) {
        var status = e.getStatusCode();
        StandardError err = new StandardError(Instant.now(), status.value(), "ResponseStatusException",
                e.getReason(), request.getRequestURI());
        return ResponseEntity.status(status).headers(e.getHeaders()).body(err);
    }

    @ExceptionHandler(ConsultaCnpjException.class)
    public ResponseEntity<StandardError> consultaCnpj(ConsultaCnpjException e, HttpServletRequest request) {
        HttpStatus status = e.getStatus();
        StandardError err = new StandardError(Instant.now(), status.value(), "ConsultaCnpjException",
                e.getMessage(), request.getRequestURI());
        return ResponseEntity.status(status).body(err);
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<StandardError> recursoNaoEncontrado(ResourceNotFoundException e, HttpServletRequest request){
        String error = "ResourceNotFoundException";
        HttpStatus status = HttpStatus.NOT_FOUND;
        StandardError err = new StandardError(Instant.now(), status.value(), error, e.getMessage(), request.getRequestURI());
        return ResponseEntity.status(status).body(err);
    }

    @ExceptionHandler(DatabaseException.class)
    public ResponseEntity<StandardError> erroDeNegocio(DatabaseException e, HttpServletRequest request){
        String error = "DatabaseException";
        HttpStatus status = HttpStatus.BAD_REQUEST;
        StandardError err = new StandardError(Instant.now(), status.value(), error, e.getMessage(), request.getRequestURI());
        if (e instanceof DocumentoException documentoException) {
            err.setCampo(documentoException.getCampo());
        }
        return ResponseEntity.status(status).body(err);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<StandardError> validacaoInvalida(MethodArgumentNotValidException e, HttpServletRequest request){
        String error = "MethodArgumentNotValidException";
        HttpStatus status = HttpStatus.BAD_REQUEST;
        String mensagem = e.getBindingResult().getAllErrors().getFirst().getDefaultMessage();
        StandardError err = new StandardError(Instant.now(), status.value(), error, mensagem, request.getRequestURI());
        Map<String, String> erros = new LinkedHashMap<>();
        for (var campo : e.getBindingResult().getFieldErrors()) {
            erros.putIfAbsent(campo.getField(), campo.getDefaultMessage());
        }
        err.setErros(erros);
        return ResponseEntity.status(status).body(err);
    }

    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<StandardError> acessoNegado(ForbiddenException e, HttpServletRequest request) {
        String error = "ForbiddenException";
        HttpStatus status = HttpStatus.FORBIDDEN;
        StandardError err = new StandardError(Instant.now(), status.value(), error, e.getMessage(), request.getRequestURI());
        return ResponseEntity.status(status).body(err);
    }
}
