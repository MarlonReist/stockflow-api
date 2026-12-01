package com.marlondev.stockflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class EsqueciSenhaRequestDTO {

    @NotBlank(message = "Informe seu e-mail.")
    @Pattern(
            regexp = "(?:(?=.{1,254}$)(?=.{1,64}@)[a-zA-Z0-9!#$%&'*+/=?^_`{|}~-]+(?:\\.[a-zA-Z0-9!#$%&'*+/=?^_`{|}~-]+)*@"
                    + "(?:[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?\\.)+[a-zA-Z]{2,63})?",
            message = "Informe um e-mail válido."
    )
    private String login;

    public EsqueciSenhaRequestDTO() {
    }

    public EsqueciSenhaRequestDTO(String login) {
        setLogin(login);
    }

    public String getLogin() {
        return login;
    }

    public void setLogin(String login) {
        this.login = login == null ? null : login.strip();
    }
}
