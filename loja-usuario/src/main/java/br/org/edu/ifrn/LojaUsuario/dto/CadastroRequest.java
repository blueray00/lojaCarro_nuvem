package br.org.edu.ifrn.LojaUsuario.dto;

import jakarta.validation.constraints.*;

public record CadastroRequest(

        @NotBlank(message = "O nome e obrigatorio.")
        @Size(max = 150, message = "O nome deve possuir ate 150 caracteres.")
        String nome,

        @NotBlank(message = "O e-mail e obrigatorio.")
        @Email(message = "Informe um e-mail valido.")
        @Size(max = 254, message = "E-mail muito longo.")
        String email,

        @NotBlank(message = "A senha e obrigatoria.")
        @Size(min = 8, max = 72,
                message = "A senha deve possuir entre 8 e 72 caracteres.")
        String senha

) {
}