package br.org.edu.ifrn.LojaUsuario.dto;

import jakarta.validation.constraints.*;

public record LoginRequest(

        @NotBlank(message = "O e-mail e obrigatorio.")
        @Email(message = "Informe um e-mail valido.")
        @Size(max = 254)
        String email,

        @NotBlank(message = "A senha e obrigatoria.")
        @Size(max = 72)
        String senha

) {
}