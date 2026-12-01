package br.org.edu.ifrn.LojaCarro.dto;

import br.org.edu.ifrn.LojaCarro.model.Agendamento;
import br.org.edu.ifrn.LojaCarro.model.enums.StatusAgendamento;

import java.time.LocalDateTime;

public record AgendamentoResponse(

        Long id,
        Long clienteId,
        String clienteNome,
        Long carroId,
        String marca,
        String modelo,
        LocalDateTime inicio,
        LocalDateTime fim,
        StatusAgendamento status,
        LocalDateTime criadoEm,
        LocalDateTime canceladoEm

) {

    public static AgendamentoResponse from(
            Agendamento agendamento,
            String clienteNome
    ) {

        return new AgendamentoResponse(

                agendamento.getId(),
                agendamento.getClienteId(),
                clienteNome,

                agendamento.getCarro().getId(),
                agendamento.getCarro().getMarca(),
                agendamento.getCarro().getModelo(),

                agendamento.getInicio(),
                agendamento.getFim(),
                agendamento.getStatus(),
                agendamento.getCriadoEm(),
                agendamento.getCanceladoEm()
        );
    }
}