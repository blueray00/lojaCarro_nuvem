package br.org.edu.ifrn.LojaCarro.services;

import br.org.edu.ifrn.LojaCarro.dto.AgendamentoRequest;
import br.org.edu.ifrn.LojaCarro.dto.AgendamentoResponse;
import br.org.edu.ifrn.LojaCarro.model.Agendamento;
import br.org.edu.ifrn.LojaCarro.model.Carro;
import br.org.edu.ifrn.LojaCarro.model.enums.SituacaoVeiculo;
import br.org.edu.ifrn.LojaCarro.model.enums.StatusAgendamento;
import br.org.edu.ifrn.LojaCarro.repository.AgendamentoRepository;
import br.org.edu.ifrn.LojaCarro.repository.CarroRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.web.server.ResponseStatusException;

import java.time.*;
import java.util.ArrayList;
import java.util.List;

@Service
public class AgendamentoService {

    private final AgendamentoRepository agendamentoRepository;
    private final CarroRepository carroRepository;
    private final UsuarioApiService usuarioApiService;

    private static final ZoneId FUSO =
            ZoneId.of("America/Fortaleza");

    private static final LocalTime ABERTURA =
            LocalTime.of(8, 0);

    private static final LocalTime FECHAMENTO =
            LocalTime.of(18, 0);

    private static final int DURACAO = 30;

    public AgendamentoService(
            AgendamentoRepository agendamentoRepository,
            CarroRepository carroRepository,
            UsuarioApiService usuarioApiService
    ) {
        this.agendamentoRepository = agendamentoRepository;
        this.carroRepository = carroRepository;
        this.usuarioApiService = usuarioApiService;
    }

    private LocalDateTime agora() {
        return LocalDateTime.now(FUSO);
    }

    // VALIDAR HORARIO

    private void validarHorario(LocalDateTime inicio) {

        if (inicio == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Informe a data e o horario."
            );
        }

        if (!inicio.isAfter(agora())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Nao e permitido agendar no passado."
            );
        }

        if (inicio.getDayOfWeek() == DayOfWeek.SUNDAY) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A loja nao funciona aos domingos."
            );
        }

        LocalDateTime fim = inicio.plusMinutes(DURACAO);

        if (inicio.toLocalTime().isBefore(ABERTURA)
                || fim.toLocalTime().isAfter(FECHAMENTO)
                || !inicio.toLocalDate().equals(fim.toLocalDate())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Horario de funcionamento: 08h as 18h."
            );
        }

        if (inicio.getMinute() % 15 != 0
                || inicio.getSecond() != 0
                || inicio.getNano() != 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Selecione um horario em intervalos de 15 minutos."
            );
        }
    }

    // VALIDAR VEICULO

    private void validarVeiculo(Carro carro) {

        if (!carro.isAtivo()
                || carro.getSituacao() != SituacaoVeiculo.DISPONIVEL) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Veiculo indisponivel para agendamento."
            );
        }
    }

    // CRIAR AGENDAMENTO

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AgendamentoResponse agendar(
            Long clienteId,
            AgendamentoRequest dados
    ) {

        if (dados == null
                || dados.carroId() == null
                || dados.carroId() <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Informe um veiculo valido."
            );
        }

        validarHorario(dados.inicio());

        // Bloqueia o veiculo durante a confirmacao.
        // Requisicoes simultaneas aguardam a liberacao.

        Carro carro = carroRepository
                .findByIdAndAtivoTrueForUpdate(dados.carroId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Veiculo nao encontrado."
                ));

        validarVeiculo(carro);

        // Revalida o horario depois de obter o bloqueio.

        validarHorario(dados.inicio());

        LocalDateTime inicio = dados.inicio();
        LocalDateTime fim = inicio.plusMinutes(DURACAO);

        long conflitos = agendamentoRepository.contarConflitos(
                carro.getId(),
                inicio,
                fim,
                StatusAgendamento.CONFIRMADO
        );

        if (conflitos > 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Este horario ja esta ocupado."
            );
        }

        Agendamento agendamento = new Agendamento();

        agendamento.setCarro(carro);
        agendamento.setClienteId(clienteId);
        agendamento.setInicio(inicio);
        agendamento.setFim(fim);
        agendamento.setStatus(StatusAgendamento.CONFIRMADO);

        Agendamento salvo =
                agendamentoRepository.saveAndFlush(agendamento);

        return AgendamentoResponse.from(salvo, null);
    }

    // CONSULTAR HORARIOS DISPONIVEIS

    @Transactional(readOnly = true)
    public List<LocalTime> consultarDisponibilidade(
            Long carroId,
            LocalDate data
    ) {

        if (carroId == null || carroId <= 0 || data == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Informe o veiculo e a data."
            );
        }

        Carro carro = carroRepository
                .findByIdAndAtivoTrue(carroId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Veiculo nao encontrado."
                ));

        validarVeiculo(carro);

        if (data.isBefore(agora().toLocalDate())
                || data.getDayOfWeek() == DayOfWeek.SUNDAY) {

            return List.of();
        }

        LocalDateTime inicioDia = data.atTime(ABERTURA);
        LocalDateTime fimDia = data.atTime(FECHAMENTO);

        List<Agendamento> ocupados =
                agendamentoRepository.buscarOcupados(
                        carroId,
                        inicioDia,
                        fimDia,
                        StatusAgendamento.CONFIRMADO
                );

        List<LocalTime> horarios = new ArrayList<>();

        LocalDateTime atual = inicioDia;
        LocalDateTime momentoAtual = agora();

        while (!atual.plusMinutes(DURACAO).isAfter(fimDia)) {

            LocalDateTime inicio = atual;
            LocalDateTime fim = inicio.plusMinutes(DURACAO);

            boolean conflito = ocupados.stream().anyMatch(a ->
                    a.getInicio().isBefore(fim)
                            && a.getFim().isAfter(inicio)
            );

            if (!conflito && inicio.isAfter(momentoAtual)) {
                horarios.add(inicio.toLocalTime());
            }

            atual = atual.plusMinutes(15);
        }

        return horarios;
    }

    // CONSULTAR AGENDAMENTOS DO CLIENTE

    @Transactional(readOnly = true)
    public List<AgendamentoResponse> listarMeus(Long clienteId) {

        return agendamentoRepository
                .findAllByClienteIdOrderByInicioAsc(clienteId)
                .stream()
                .map(a -> AgendamentoResponse.from(a, null))
                .toList();
    }

    // CANCELAR AGENDAMENTO

    @Transactional
    public AgendamentoResponse cancelar(
            Long id,
            Long usuarioId,
            boolean admin
    ) {

        Agendamento agendamento = agendamentoRepository
                .buscarParaAlteracao(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Agendamento nao encontrado."
                ));

        if (!admin
                && !agendamento.getClienteId().equals(usuarioId)) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Agendamento nao encontrado."
            );
        }

        if (agendamento.getStatus()
                != StatusAgendamento.CONFIRMADO) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Somente agendamentos confirmados podem ser cancelados."
            );
        }

        if (!admin && !agendamento.getInicio().isAfter(agora())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Nao e permitido cancelar uma visita iniciada."
            );
        }

        agendamento.setStatus(StatusAgendamento.CANCELADO);
        agendamento.setCanceladoEm(agora());

        Agendamento salvo =
                agendamentoRepository.save(agendamento);

        return AgendamentoResponse.from(salvo, null);
    }

    // LISTAGEM ADMINISTRATIVA

    @Transactional(readOnly = true)
    public List<AgendamentoResponse> listarTodos(
            LocalDate data,
            Long carroId
    ) {

        List<Agendamento> agendamentos;

        if (data != null) {

            agendamentos =
                    agendamentoRepository.filtrarPorPeriodo(
                            carroId,
                            data.atStartOfDay(),
                            data.plusDays(1).atStartOfDay()
                    );

        } else if (carroId != null) {

            agendamentos = agendamentoRepository
                    .findAllByCarroIdOrderByInicioAsc(carroId);

        } else {

            agendamentos = agendamentoRepository
                    .findAllByOrderByInicioAsc();
        }

        return agendamentos.stream()
                .map(a -> AgendamentoResponse.from(
                        a,
                        buscarNomeCliente(a.getClienteId())
                ))
                .toList();
    }

    // CONSULTAR NOME NO MODULO DE USUARIOS

    private String buscarNomeCliente(Long clienteId) {

        try {

            return usuarioApiService.buscarNomePorId(clienteId);

        } catch (RuntimeException e) {

            return "Cliente #" + clienteId
                    + " (nome indisponivel)";
        }
    }

    // MARCAR VISITA COMO REALIZADA

    @Transactional
    public AgendamentoResponse realizar(Long id) {

        Agendamento agendamento = agendamentoRepository
                .buscarParaAlteracao(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Agendamento nao encontrado."
                ));

        if (agendamento.getStatus()
                != StatusAgendamento.CONFIRMADO) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Agendamento nao esta confirmado."
            );
        }

        if (agendamento.getFim().isAfter(agora())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A visita ainda nao terminou."
            );
        }

        agendamento.setStatus(StatusAgendamento.REALIZADO);

        Agendamento salvo =
                agendamentoRepository.save(agendamento);

        return AgendamentoResponse.from(salvo, null);
    }
}