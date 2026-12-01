package br.org.edu.ifrn.LojaCarro.services;

import br.org.edu.ifrn.LojaCarro.CarroException;
import br.org.edu.ifrn.LojaCarro.exception.VeiculoNaoEncontradoException;
import br.org.edu.ifrn.LojaCarro.model.Carro;
import br.org.edu.ifrn.LojaCarro.model.enums.Combustivel;
import br.org.edu.ifrn.LojaCarro.model.enums.Transmissao;
import br.org.edu.ifrn.LojaCarro.model.enums.SituacaoVeiculo;
import br.org.edu.ifrn.LojaCarro.repository.CarroRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@ExtendWith(MockitoExtension.class)
class CarroServiceTest {

    @Mock
    private CarroRepository carroRepository;

    @Mock
    private LogService logService;

    @Mock
    private FotografiaService fotografiaService;

    @InjectMocks
    private CarroService carroService;

    private Carro carro;
    private MockMultipartFile arquivo;

    @BeforeEach
    void configurar() {

        carro = new Carro();

        carro.setMarca("Toyota");
        carro.setModelo("Corolla");
        carro.setAnoFabricacao(2024);
        carro.setAnoModelo(2025);
        carro.setCor("Prata");
        carro.setQuilometragem(15000);
        carro.setCombustivel(Combustivel.FLEX);
        carro.setTransmissao(Transmissao.AUTOMATICA);
        carro.setPreco(new BigDecimal("145900.00"));
        carro.setDescricao("Veiculo em excelente estado.");
        carro.setSituacao(SituacaoVeiculo.DISPONIVEL);

        arquivo = new MockMultipartFile(
                "arquivo",
                "corolla.png",
                "image/png",
                new byte[]{1, 2, 3}
        );
    }

    // ============================
    // CADASTRO
    // ============================

    @Test
    void deveCadastrarCarroValido() {

        when(fotografiaService.salvar(arquivo))
                .thenReturn("fotografia-teste.png");

        when(carroRepository.save(any(Carro.class)))
                .thenAnswer(invocation -> {

                    Carro salvo = invocation.getArgument(0);
                    salvo.setId(1L);

                    return salvo;
                });

        TransactionSynchronizationManager.initSynchronization();

        try {

            Carro resultado = carroService.save(carro, arquivo);

            assertNotNull(resultado);
            assertEquals(1L, resultado.getId());
            assertEquals("Toyota", resultado.getMarca());
            assertEquals("Corolla", resultado.getModelo());
            assertTrue(resultado.isAtivo());

            assertEquals(
                    "fotografia-teste.png",
                    resultado.getFotografia()
            );

            verify(fotografiaService).salvar(arquivo);
            verify(carroRepository).save(carro);

        } finally {

            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    // ============================
    // CONSULTA
    // ============================

    @Test
    void deveBuscarCarroPorId() {

        carro.setId(1L);

        when(carroRepository.findByIdAndAtivoTrue(1L))
                .thenReturn(Optional.of(carro));

        Optional<Carro> resultado =
                carroService.findById(1L);

        assertTrue(resultado.isPresent());
        assertEquals("Corolla", resultado.get().getModelo());

        verify(carroRepository)
                .findByIdAndAtivoTrue(1L);

        verify(carroRepository, never())
                .findByIdAndAtivoTrueForUpdate(anyLong());
    }

    @Test
    void deveRetornarVazioQuandoCarroNaoExiste() {

        when(carroRepository.findByIdAndAtivoTrue(99L))
                .thenReturn(Optional.empty());

        Optional<Carro> resultado =
                carroService.findById(99L);

        assertTrue(resultado.isEmpty());

        verify(carroRepository)
                .findByIdAndAtivoTrue(99L);
    }

    @Test
    void deveListarCarrosAtivos() {

        when(carroRepository.findAllByAtivoTrue())
                .thenReturn(List.of(carro));

        List<Carro> resultado = carroService.findAll();

        assertEquals(1, resultado.size());
        assertEquals("Corolla", resultado.get(0).getModelo());

        verify(carroRepository).findAllByAtivoTrue();
    }

    // ============================
    // ATUALIZACAO
    // ============================

    @Test
    void deveAtualizarCarroExistente() {

        carro.setId(1L);

        Carro dados = new Carro();

        dados.setId(1L);
        dados.setMarca("Toyota");
        dados.setModelo("Corolla");
        dados.setAnoFabricacao(2024);
        dados.setAnoModelo(2025);
        dados.setCor("Prata");
        dados.setQuilometragem(18000);
        dados.setCombustivel(Combustivel.FLEX);
        dados.setTransmissao(Transmissao.AUTOMATICA);
        dados.setPreco(new BigDecimal("139900.00"));
        dados.setDescricao("Veiculo revisado.");
        dados.setSituacao(SituacaoVeiculo.RESERVADO);

        // Consulta com bloqueio pessimista
        when(carroRepository.findByIdAndAtivoTrueForUpdate(1L))
                .thenReturn(Optional.of(carro));

        when(carroRepository.save(any(Carro.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        Carro resultado = carroService.update(dados);

        assertEquals(1L, resultado.getId());

        assertEquals(
                new BigDecimal("139900.00"),
                resultado.getPreco()
        );

        assertEquals(18000, resultado.getQuilometragem());

        assertEquals(
                SituacaoVeiculo.RESERVADO,
                resultado.getSituacao()
        );

        assertTrue(resultado.isAtivo());

        verify(carroRepository)
                .findByIdAndAtivoTrueForUpdate(1L);

        verify(carroRepository).save(carro);
    }

    // ============================
    // EXCLUSAO LOGICA
    // ============================

    @Test
    void deveExcluirCarroLogicamente() {

        carro.setId(1L);

        // Consulta com bloqueio pessimista
        when(carroRepository.findByIdAndAtivoTrueForUpdate(1L))
                .thenReturn(Optional.of(carro));

        carroService.deleteById(1L);

        assertFalse(carro.isAtivo());

        verify(carroRepository)
                .findByIdAndAtivoTrueForUpdate(1L);

        verify(carroRepository).save(carro);

        verify(carroRepository, never())
                .deleteById(anyLong());

        verify(carroRepository, never())
                .delete(any(Carro.class));
    }

    // ============================
    // VALIDACOES
    // ============================

    @Test
    void naoDeveCadastrarCarroSemMarca() {

        carro.setMarca(null);

        assertThrows(
                CarroException.class,
                () -> carroService.save(carro, arquivo)
        );

        verify(carroRepository, never())
                .save(any(Carro.class));
    }

    @Test
    void naoDeveCadastrarCarroSemModelo() {

        carro.setModelo("");

        assertThrows(
                CarroException.class,
                () -> carroService.save(carro, arquivo)
        );

        verify(carroRepository, never())
                .save(any(Carro.class));
    }

    @Test
    void naoDeveCadastrarCarroComPrecoNegativo() {

        carro.setPreco(new BigDecimal("-5000.00"));

        assertThrows(
                CarroException.class,
                () -> carroService.save(carro, arquivo)
        );

        verify(carroRepository, never())
                .save(any(Carro.class));
    }

    @Test
    void naoDeveCadastrarCarroComPrecoZero() {

        carro.setPreco(BigDecimal.ZERO);

        assertThrows(
                CarroException.class,
                () -> carroService.save(carro, arquivo)
        );

        verify(carroRepository, never())
                .save(any(Carro.class));
    }

    @Test
    void naoDeveCadastrarCarroComQuilometragemNegativa() {

        carro.setQuilometragem(-100);

        assertThrows(
                CarroException.class,
                () -> carroService.save(carro, arquivo)
        );

        verify(carroRepository, never())
                .save(any(Carro.class));
    }

    @Test
    void naoDeveCadastrarCarroComAnoFabricacaoFuturo() {

        carro.setAnoFabricacao(
                LocalDate.now().getYear() + 1
        );

        assertThrows(
                CarroException.class,
                () -> carroService.save(carro, arquivo)
        );

        verify(carroRepository, never())
                .save(any(Carro.class));
    }

    @Test
    void naoDeveCadastrarCarroComAnoModeloInvalido() {

        carro.setAnoFabricacao(2024);
        carro.setAnoModelo(2020);

        assertThrows(
                CarroException.class,
                () -> carroService.save(carro, arquivo)
        );

        verify(carroRepository, never())
                .save(any(Carro.class));
    }

    @Test
    void naoDeveCadastrarCarroSemCombustivel() {

        carro.setCombustivel(null);

        assertThrows(
                CarroException.class,
                () -> carroService.save(carro, arquivo)
        );

        verify(carroRepository, never())
                .save(any(Carro.class));
    }

    @Test
    void naoDeveCadastrarCarroSemTransmissao() {

        carro.setTransmissao(null);

        assertThrows(
                CarroException.class,
                () -> carroService.save(carro, arquivo)
        );

        verify(carroRepository, never())
                .save(any(Carro.class));
    }

    @Test
    void naoDeveCadastrarCarroSemSituacao() {

        carro.setSituacao(null);

        assertThrows(
                CarroException.class,
                () -> carroService.save(carro, arquivo)
        );

        verify(carroRepository, never())
                .save(any(Carro.class));
    }

    @Test
    void naoDeveAtualizarCarroInexistente() {

        carro.setId(99L);

        // Consulta com bloqueio pessimista
        when(carroRepository.findByIdAndAtivoTrueForUpdate(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                VeiculoNaoEncontradoException.class,
                () -> carroService.update(carro)
        );

        verify(carroRepository)
                .findByIdAndAtivoTrueForUpdate(99L);

        verify(carroRepository, never())
                .save(any(Carro.class));
    }

    @Test
    void naoDeveExcluirCarroInexistente() {

        // Consulta com bloqueio pessimista
        when(carroRepository.findByIdAndAtivoTrueForUpdate(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                VeiculoNaoEncontradoException.class,
                () -> carroService.deleteById(99L)
        );

        verify(carroRepository)
                .findByIdAndAtivoTrueForUpdate(99L);

        verify(carroRepository, never())
                .save(any(Carro.class));
    }

    @Test
    void naoDeveCadastrarCarroSemFotografia() {

        assertThrows(
                CarroException.class,
                () -> carroService.save(carro, null)
        );

        verify(carroRepository, never())
                .save(any(Carro.class));

        verifyNoInteractions(fotografiaService);
    }
}