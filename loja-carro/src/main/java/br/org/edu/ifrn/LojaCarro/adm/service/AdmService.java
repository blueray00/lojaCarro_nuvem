package br.org.edu.ifrn.LojaCarro.adm.service;

import br.org.edu.ifrn.LojaCarro.adm.dto.OperacaoAdmRequest;
import br.org.edu.ifrn.LojaCarro.adm.dto.OperacaoAdmResponse;

import br.org.edu.ifrn.LojaCarro.adm.eventos.ModuloEvento;

import br.org.edu.ifrn.LojaCarro.adm.exception.DadosOperacaoAdmInvalidosException;
import br.org.edu.ifrn.LojaCarro.adm.exception.OperacaoAdmNaoEncontradaException;

import br.org.edu.ifrn.LojaCarro.adm.model.OperacaoAdm;
import br.org.edu.ifrn.LojaCarro.adm.repository.OperacaoAdmRepository;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class AdmService {

    private final OperacaoAdmRepository operacaoAdmRepository;
    private final ApplicationEventPublisher eventPublisher;

    public AdmService(
            OperacaoAdmRepository operacaoAdmRepository,
            ApplicationEventPublisher eventPublisher) {

        this.operacaoAdmRepository = operacaoAdmRepository;
        this.eventPublisher = eventPublisher;
    }

    public String verificarAcesso() {
        return "Módulo ADM funcionando!";
    }

    @Transactional
    public OperacaoAdmResponse registrarOperacao(OperacaoAdmRequest request) {

        validarOperacao(request);

        String eventoId = UUID.randomUUID().toString();

        OperacaoAdm operacao = new OperacaoAdm(
                eventoId,
                request.usuarioId(),
                request.modulo().trim(),
                request.acao().trim(),
                request.descricao().trim(),
                "AGUARDANDO_RESPOSTA",
                LocalDateTime.now()
        );

        OperacaoAdm operacaoSalva =
                operacaoAdmRepository.save(operacao);

        ModuloEvento evento = new ModuloEvento(
                operacaoSalva.getEventoId(),
                "ADM",
                "ADM_OPERACAO_REGISTRADA",
                operacaoSalva.getId(),
                operacaoSalva.getDescricao(),
                Instant.now().toString()
        );

        eventPublisher.publishEvent(evento);

        return converterParaResponse(operacaoSalva);
    }

    @Transactional(readOnly = true)
    public List<OperacaoAdmResponse> listarOperacoes() {

        return operacaoAdmRepository.findAllByOrderByDataHoraDesc()
                .stream()
                .map(this::converterParaResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public OperacaoAdmResponse buscarOperacaoPorId(Long id) {

        OperacaoAdm operacao = operacaoAdmRepository.findById(id)
                .orElseThrow(() -> new OperacaoAdmNaoEncontradaException(
                        "Operação administrativa não encontrada."
                ));

        return converterParaResponse(operacao);
    }

    @Transactional
    public void confirmar(String eventoId) {

        operacaoAdmRepository.findByEventoId(eventoId)
                .ifPresent(OperacaoAdm::confirmar);
    }

    private void validarOperacao(OperacaoAdmRequest request) {

        if (request == null) {
            throw new DadosOperacaoAdmInvalidosException(
                    "Os dados da operação devem ser informados."
            );
        }

        if (request.usuarioId() == null || request.usuarioId() <= 0) {
            throw new DadosOperacaoAdmInvalidosException(
                    "Informe um ID de usuário válido."
            );
        }

        if (request.modulo() == null || request.modulo().isBlank()) {
            throw new DadosOperacaoAdmInvalidosException(
                    "Informe o módulo da operação."
            );
        }

        if (request.acao() == null || request.acao().isBlank()) {
            throw new DadosOperacaoAdmInvalidosException(
                    "Informe a ação realizada."
            );
        }

        if (request.descricao() == null || request.descricao().isBlank()) {
            throw new DadosOperacaoAdmInvalidosException(
                    "Informe a descrição da operação."
            );
        }
    }

    private OperacaoAdmResponse converterParaResponse(OperacaoAdm operacao) {

        return new OperacaoAdmResponse(
                operacao.getId(),
                operacao.getUsuarioId(),
                operacao.getModulo(),
                operacao.getAcao(),
                operacao.getDescricao(),
                operacao.getStatus(),
                operacao.getDataHora()
        );
    }
}