package com.marlondev.stockflow.services;

import com.marlondev.stockflow.services.exceptions.DocumentoException;
import org.springframework.dao.DataIntegrityViolationException;

import java.sql.SQLException;
import java.util.Locale;
import java.util.function.Supplier;
import java.util.regex.Pattern;

final class DocumentoFiscal {

    private static final int MYSQL_CHAVE_DUPLICADA = 1062;
    private static final Pattern CPF = Pattern.compile("[0-9]{11}|[0-9]{3}\\.[0-9]{3}\\.[0-9]{3}-[0-9]{2}");
    private static final Pattern CNPJ = Pattern.compile("[a-zA-Z0-9]{12}[0-9]{2}|[a-zA-Z0-9]{2}\\.[a-zA-Z0-9]{3}\\.[a-zA-Z0-9]{3}/[a-zA-Z0-9]{4}-[0-9]{2}");

    private DocumentoFiscal() {
    }

    static String cpf(String valor, String mensagemObrigatorio) {
        String cpf = normalizar(valor, CPF, "cpf", mensagemObrigatorio);
        validarDigitos(cpf, "cpf", 9, false);
        return cpf.substring(0, 3) + "." + cpf.substring(3, 6) + "." + cpf.substring(6, 9) + "-" + cpf.substring(9);
    }

    static String cnpj(String valor, String mensagemObrigatorio) {
        String cnpj = normalizar(valor, CNPJ, "cnpj", mensagemObrigatorio);
        validarDigitos(cnpj, "cnpj", 12, true);
        return cnpj.substring(0, 2) + "." + cnpj.substring(2, 5) + "." + cnpj.substring(5, 8)
                + "/" + cnpj.substring(8, 12) + "-" + cnpj.substring(12);
    }

    static String semMascara(String documento) {
        return documento.replace(".", "").replace("/", "").replace("-", "");
    }

    static DocumentoException duplicado(String campo) {
        return new DocumentoException(campo, "Esse " + campo.toUpperCase(Locale.ROOT) + " já existe!");
    }

    // O índice único protege o intervalo entre a consulta e a gravação concorrente.
    static <T> T persistir(String campo, Supplier<T> gravar) {
        try {
            return gravar.get();
        } catch (DataIntegrityViolationException e) {
            if (e.getMostSpecificCause() instanceof SQLException sql && sql.getErrorCode() == MYSQL_CHAVE_DUPLICADA) {
                DocumentoException duplicado = duplicado(campo);
                duplicado.initCause(e);
                throw duplicado;
            }
            throw e;
        }
    }

    private static String normalizar(String valor, Pattern formato, String campo, String mensagemObrigatorio) {
        if (valor == null || valor.isBlank()) {
            throw new DocumentoException(campo, mensagemObrigatorio);
        }
        String documento = valor.strip();
        if (!formato.matcher(documento).matches()) {
            throw invalido(campo);
        }
        return semMascara(documento).toUpperCase(Locale.ROOT);
    }

    private static void validarDigitos(String documento, String campo, int tamanhoBase, boolean reiniciarPeso) {
        if (documento.chars().distinct().count() == 1
                || !digitoConfere(documento, tamanhoBase, reiniciarPeso)
                || !digitoConfere(documento, tamanhoBase + 1, reiniciarPeso)) {
            throw invalido(campo);
        }
    }

    private static boolean digitoConfere(String documento, int posicao, boolean reiniciarPeso) {
        int soma = 0;
        int peso = 2;
        for (int i = posicao - 1; i >= 0; i--) {
            // No CNPJ, a Receita converte cada caractere por ASCII - 48.
            soma += (documento.charAt(i) - '0') * peso;
            peso = reiniciarPeso && peso == 9 ? 2 : peso + 1;
        }
        int resto = soma % 11;
        int esperado = resto < 2 ? 0 : 11 - resto;
        return documento.charAt(posicao) - '0' == esperado;
    }

    private static DocumentoException invalido(String campo) {
        return new DocumentoException(campo, campo.toUpperCase(Locale.ROOT) + " inválido!");
    }
}
