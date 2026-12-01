package br.org.edu.ifrn.LojaCarro.dto;

import java.time.LocalDateTime;

public record AgendamentoRequest(

        Long carroId,
        LocalDateTime inicio

) {
}