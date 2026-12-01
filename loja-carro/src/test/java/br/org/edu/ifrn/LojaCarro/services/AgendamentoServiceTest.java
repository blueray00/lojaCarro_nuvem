package br.org.edu.ifrn.LojaCarro.services;

import br.org.edu.ifrn.LojaCarro.dto.AgendamentoRequest;
import br.org.edu.ifrn.LojaCarro.dto.AgendamentoResponse;
import br.org.edu.ifrn.LojaCarro.model.Agendamento;
import br.org.edu.ifrn.LojaCarro.model.Carro;
import br.org.edu.ifrn.LojaCarro.model.enums.SituacaoVeiculo;
import br.org.edu.ifrn.LojaCarro.model.enums.StatusAgendamento;
import br.org.edu.ifrn.LojaCarro.repository.AgendamentoRepository;
import br.org.edu.ifrn.LojaCarro.repository.CarroRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AgendamentoServiceTest {

    @Mock
    private AgendamentoRepository agendamentoRepository;

    @Mock
    private CarroRepository carroRepository;

    @Mock
    private UsuarioApiService usuarioApiService;

    @InjectMocks
    private AgendamentoService service;

    private Carro carro;
    private LocalDateTime inicio;

    @BeforeEach
    void configurar() {

        carro = mock(Carro.class);

        lenient().when(carro.getId()).thenReturn(1L);
        lenient().when(carro.getMarca()).thenReturn("Toyota");
        lenient().when(carro.getModelo()).thenReturn("Corolla");
        lenient().when(carro.isAtivo()).thenReturn(true);

        lenient().when(carro.getSituacao())
                .thenReturn(SituacaoVeiculo.DISPONIVEL);

        inicio = LocalDate.now(
                        ZoneId.of("America/Fortaleza"))
                .with(TemporalAdjusters.next(DayOfWeek.MONDAY))
                .atTime(14, 0);
    }

    private void configurarVeiculo() {

        when(carroRepository.findByIdAndAtivoTrueForUpdate(1L))
                .thenReturn(Optional.of(carro));
    }

    private Agendamento criarAgendamento() {

        Agendamento agendamento = new Agendamento();

        agendamento.setCarro(carro);
        agendamento.setClienteId(10L);
        agendamento.setInicio(inicio);
        agendamento.setFim(inicio.plusMinutes(30));
        agendamento.setStatus(StatusAgendamento.CONFIRMADO);

        return agendamento;
    }

    @Test
    void deveCriarAgendamentoComDuracaoDe30Minutos() {

        configurarVeiculo();

        when(agendamentoRepository.saveAndFlush(
                any(Agendamento.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        AgendamentoResponse resposta = service.agendar(
                10L,
                new AgendamentoRequest(1L, inicio)
        );

        assertEquals(10L, resposta.clienteId());
        assertEquals(inicio, resposta.inicio());
        assertEquals(inicio.plusMinutes(30), resposta.fim());

        assertEquals(
                StatusAgendamento.CONFIRMADO,
                resposta.status()
        );
    }

    @Test
    void deveImpedirAgendamentoNoPassado() {

        LocalDateTime passado = LocalDateTime.now(
                ZoneId.of("America/Fortaleza")
        ).minusDays(1);

        ResponseStatusException erro = assertThrows(
                ResponseStatusException.class,
                () -> service.agendar(
                        10L,
                        new AgendamentoRequest(1L, passado)
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, erro.getStatusCode());

        verifyNoInteractions(agendamentoRepository);
    }

    @Test
    void deveImpedirAgendamentoForaDoHorario() {

        LocalDateTime horarioInvalido =
                inicio.withHour(19);

        ResponseStatusException erro = assertThrows(
                ResponseStatusException.class,
                () -> service.agendar(
                        10L,
                        new AgendamentoRequest(1L, horarioInvalido)
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, erro.getStatusCode());
    }

    @Test
    void deveImpedirAgendamentoAosDomingos() {

        LocalDateTime domingo =
                inicio.plusDays(6);

        ResponseStatusException erro = assertThrows(
                ResponseStatusException.class,
                () -> service.agendar(
                        10L,
                        new AgendamentoRequest(1L, domingo)
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, erro.getStatusCode());
    }

    @Test
    void deveImpedirAgendamentoDeVeiculoVendido() {

        configurarVeiculo();

        when(carro.getSituacao())
                .thenReturn(SituacaoVeiculo.VENDIDO);

        ResponseStatusException erro = assertThrows(
                ResponseStatusException.class,
                () -> service.agendar(
                        10L,
                        new AgendamentoRequest(1L, inicio)
                )
        );

        assertEquals(HttpStatus.CONFLICT, erro.getStatusCode());
    }

    @Test
    void deveImpedirConflitoDeHorario() {

        configurarVeiculo();

        when(agendamentoRepository.contarConflitos(
                eq(1L),
                eq(inicio),
                eq(inicio.plusMinutes(30)),
                eq(StatusAgendamento.CONFIRMADO)
        )).thenReturn(1L);

        ResponseStatusException erro = assertThrows(
                ResponseStatusException.class,
                () -> service.agendar(
                        10L,
                        new AgendamentoRequest(1L, inicio)
                )
        );

        assertEquals(HttpStatus.CONFLICT, erro.getStatusCode());

        verify(agendamentoRepository, never())
                .saveAndFlush(any());
    }

    @Test
    void deveCancelarAgendamentoDoProprioCliente() {

        Agendamento agendamento = criarAgendamento();

        when(agendamentoRepository.buscarParaAlteracao(1L))
                .thenReturn(Optional.of(agendamento));

        when(agendamentoRepository.save(any(Agendamento.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        AgendamentoResponse resposta =
                service.cancelar(1L, 10L, false);

        assertEquals(
                StatusAgendamento.CANCELADO,
                resposta.status()
        );

        assertNotNull(resposta.canceladoEm());
    }

    @Test
    void deveImpedirCancelamentoDeOutroCliente() {

        Agendamento agendamento = criarAgendamento();

        when(agendamentoRepository.buscarParaAlteracao(1L))
                .thenReturn(Optional.of(agendamento));

        ResponseStatusException erro = assertThrows(
                ResponseStatusException.class,
                () -> service.cancelar(1L, 20L, false)
        );

        assertEquals(HttpStatus.NOT_FOUND, erro.getStatusCode());

        assertEquals(
                StatusAgendamento.CONFIRMADO,
                agendamento.getStatus()
        );

        verify(agendamentoRepository, never()).save(any());
    }

    @Test
    void devePermitirCancelamentoPeloAdministrador() {

        Agendamento agendamento = criarAgendamento();

        when(agendamentoRepository.buscarParaAlteracao(1L))
                .thenReturn(Optional.of(agendamento));

        when(agendamentoRepository.save(any(Agendamento.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        AgendamentoResponse resposta =
                service.cancelar(1L, 99L, true);

        assertEquals(
                StatusAgendamento.CANCELADO,
                resposta.status()
        );
    }

    @Test
    void deveRemoverHorariosOcupadosDaDisponibilidade() {

        Agendamento agendamento = criarAgendamento();

        when(carroRepository.findByIdAndAtivoTrue(1L))
                .thenReturn(Optional.of(carro));

        when(agendamentoRepository.buscarOcupados(
                eq(1L),
                any(LocalDateTime.class),
                any(LocalDateTime.class),
                eq(StatusAgendamento.CONFIRMADO)
        )).thenReturn(List.of(agendamento));

        List<LocalTime> horarios =
                service.consultarDisponibilidade(
                        1L,
                        inicio.toLocalDate()
                );

        assertFalse(horarios.contains(LocalTime.of(13, 45)));
        assertFalse(horarios.contains(LocalTime.of(14, 0)));
        assertFalse(horarios.contains(LocalTime.of(14, 15)));

        assertTrue(horarios.contains(LocalTime.of(14, 30)));
        assertTrue(horarios.contains(LocalTime.of(15, 0)));
    }

    @Test
    void deveImpedirMarcarVisitaFuturaComoRealizada() {

        Agendamento agendamento = criarAgendamento();

        when(agendamentoRepository.buscarParaAlteracao(1L))
                .thenReturn(Optional.of(agendamento));

        ResponseStatusException erro = assertThrows(
                ResponseStatusException.class,
                () -> service.realizar(1L)
        );

        assertEquals(HttpStatus.BAD_REQUEST, erro.getStatusCode());
    }

    @Test
    void deveListarSomenteAgendamentosDoCliente() {

        Agendamento agendamento = criarAgendamento();

        when(agendamentoRepository
                .findAllByClienteIdOrderByInicioAsc(10L))
                .thenReturn(List.of(agendamento));

        List<AgendamentoResponse> resultado =
                service.listarMeus(10L);

        assertEquals(1, resultado.size());
        assertEquals(10L, resultado.get(0).clienteId());

        verify(agendamentoRepository)
                .findAllByClienteIdOrderByInicioAsc(10L);
    }
}