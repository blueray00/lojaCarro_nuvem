package br.org.edu.ifrn.LojaCarro.repository;

import br.org.edu.ifrn.LojaCarro.model.Carro;
import br.org.edu.ifrn.LojaCarro.model.enums.Combustivel;
import br.org.edu.ifrn.LojaCarro.model.enums.Transmissao;
import br.org.edu.ifrn.LojaCarro.model.enums.SituacaoVeiculo;
import br.org.edu.ifrn.LojaCarro.repository.specification.CarroSpecification;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
class CarroRepositoryTest {

    @Autowired
    private CarroRepository carroRepository;

    private Carro corolla;
    private Carro civic;
    private Carro uno;
    private Carro compass;
    private Carro carroInativo;

    @BeforeEach
    void configurar() {

        corolla = criarCarro(
                "Toyota", "Corolla", 2024, 2025,
                "Prata", 15000, Combustivel.FLEX,
                Transmissao.AUTOMATICA, "145900.00",
                SituacaoVeiculo.DISPONIVEL, true
        );

        civic = criarCarro(
                "Honda", "Civic", 2023, 2024,
                "Preto", 25000, Combustivel.FLEX,
                Transmissao.AUTOMATICA, "159900.00",
                SituacaoVeiculo.DISPONIVEL, true
        );

        uno = criarCarro(
                "Fiat", "Uno", 2018, 2019,
                "Branco", 85000, Combustivel.FLEX,
                Transmissao.MANUAL, "35900.00",
                SituacaoVeiculo.RESERVADO, true
        );

        compass = criarCarro(
                "Jeep", "Compass", 2023, 2024,
                "Preto", 30000, Combustivel.DIESEL,
                Transmissao.AUTOMATICA, "179900.00",
                SituacaoVeiculo.VENDIDO, true
        );

        carroInativo = criarCarro(
                "Toyota", "Yaris", 2022, 2023,
                "Prata", 40000, Combustivel.FLEX,
                Transmissao.AUTOMATICA, "89900.00",
                SituacaoVeiculo.DISPONIVEL, false
        );

        carroRepository.saveAllAndFlush(
                List.of(
                        corolla,
                        civic,
                        uno,
                        compass,
                        carroInativo
                )
        );
    }

    private Carro criarCarro(
            String marca,
            String modelo,
            int anoFabricacao,
            int anoModelo,
            String cor,
            int quilometragem,
            Combustivel combustivel,
            Transmissao transmissao,
            String preco,
            SituacaoVeiculo situacao,
            boolean ativo
    ) {

        Carro carro = new Carro();

        carro.setMarca(marca);
        carro.setModelo(modelo);
        carro.setAnoFabricacao(anoFabricacao);
        carro.setAnoModelo(anoModelo);
        carro.setCor(cor);
        carro.setQuilometragem(quilometragem);
        carro.setCombustivel(combustivel);
        carro.setTransmissao(transmissao);
        carro.setPreco(new BigDecimal(preco));
        carro.setDescricao("Veiculo utilizado em testes.");
        carro.setSituacao(situacao);
        carro.setAtivo(ativo);

        return carro;
    }

    // ============================
    // CONSULTAS E EXCLUSAO LOGICA
    // ============================

    @Test
    void deveListarSomenteCarrosAtivos() {

        List<Carro> resultado =
                carroRepository.findAllByAtivoTrue();

        assertEquals(4, resultado.size());

        assertTrue(
                resultado.stream().allMatch(Carro::isAtivo)
        );
    }

    @Test
    void deveBuscarCarroAtivoPorId() {

        assertTrue(
                carroRepository.findByIdAndAtivoTrue(
                        corolla.getId()
                ).isPresent()
        );
    }

    @Test
    void naoDeveBuscarCarroInativoPorId() {

        assertTrue(
                carroRepository.findByIdAndAtivoTrue(
                        carroInativo.getId()
                ).isEmpty()
        );
    }

    @Test
    void deveManterCarroInativoNoBanco() {

        Carro resultado = carroRepository
                .findById(carroInativo.getId())
                .orElseThrow();

        assertFalse(resultado.isAtivo());
        assertEquals(5L, carroRepository.count());
    }

    @Test
    void deveBuscarModeloIgnorandoMaiusculas() {

        Carro resultado = carroRepository
                .findFirstByModeloIgnoreCaseAndAtivoTrue(
                        "cOROLLa"
                )
                .orElseThrow();

        assertEquals("Corolla", resultado.getModelo());
    }

    @Test
    void deveBuscarSomenteDisponiveisEAtivos() {

        List<Carro> resultado = carroRepository
                .findAllBySituacaoAndAtivoTrue(
                        SituacaoVeiculo.DISPONIVEL
                );

        assertEquals(2, resultado.size());

        assertTrue(
                resultado.stream().allMatch(Carro::isAtivo)
        );
    }

    // ============================
    // FILTROS DINAMICOS
    // ============================

    @Test
    void deveFiltrarPorMarca() {

        List<Carro> resultado = carroRepository.findAll(
                CarroSpecification.filtrar(
                        "toyota", null, null, null,
                        null, null, null, null,
                        null, null, null
                )
        );

        assertEquals(1, resultado.size());
        assertEquals("Corolla", resultado.get(0).getModelo());
    }

    @Test
    void deveFiltrarPorModeloParcial() {

        List<Carro> resultado = carroRepository.findAll(
                CarroSpecification.filtrar(
                        null, "roll", null, null,
                        null, null, null, null,
                        null, null, null
                )
        );

        assertEquals(1, resultado.size());
        assertEquals("Corolla", resultado.get(0).getModelo());
    }

    @Test
    void deveFiltrarPorAnoFabricacao() {

        List<Carro> resultado = carroRepository.findAll(
                CarroSpecification.filtrar(
                        null, null, 2023, null,
                        null, null, null, null,
                        null, null, null
                )
        );

        assertEquals(2, resultado.size());
    }

    @Test
    void deveFiltrarPorAnoModelo() {

        List<Carro> resultado = carroRepository.findAll(
                CarroSpecification.filtrar(
                        null, null, null, 2025,
                        null, null, null, null,
                        null, null, null
                )
        );

        assertEquals(1, resultado.size());
        assertEquals("Corolla", resultado.get(0).getModelo());
    }

    @Test
    void deveFiltrarPorCor() {

        List<Carro> resultado = carroRepository.findAll(
                CarroSpecification.filtrar(
                        null, null, null, null,
                        "preto", null, null, null,
                        null, null, null
                )
        );

        assertEquals(2, resultado.size());
    }

    @Test
    void deveFiltrarPorQuilometragemMaxima() {

        List<Carro> resultado = carroRepository.findAll(
                CarroSpecification.filtrar(
                        null, null, null, null,
                        null, 25000, null, null,
                        null, null, null
                )
        );

        assertEquals(2, resultado.size());

        assertTrue(
                resultado.stream().allMatch(
                        carro -> carro.getQuilometragem() <= 25000
                )
        );
    }

    @Test
    void deveFiltrarPorCombustivel() {

        List<Carro> resultado = carroRepository.findAll(
                CarroSpecification.filtrar(
                        null, null, null, null,
                        null, null, Combustivel.DIESEL, null,
                        null, null, null
                )
        );

        assertEquals(1, resultado.size());
        assertEquals("Compass", resultado.get(0).getModelo());
    }

    @Test
    void deveFiltrarPorTransmissao() {

        List<Carro> resultado = carroRepository.findAll(
                CarroSpecification.filtrar(
                        null, null, null, null,
                        null, null, null, Transmissao.MANUAL,
                        null, null, null
                )
        );

        assertEquals(1, resultado.size());
        assertEquals("Uno", resultado.get(0).getModelo());
    }

    @Test
    void deveFiltrarPorFaixaDePreco() {

        List<Carro> resultado = carroRepository.findAll(
                CarroSpecification.filtrar(
                        null, null, null, null,
                        null, null, null, null,
                        new BigDecimal("100000.00"),
                        new BigDecimal("160000.00"),
                        null
                )
        );

        assertEquals(2, resultado.size());

        assertTrue(
                resultado.stream().allMatch(carro ->
                        carro.getPreco().compareTo(
                                new BigDecimal("100000.00")
                        ) >= 0
                                &&
                                carro.getPreco().compareTo(
                                        new BigDecimal("160000.00")
                                ) <= 0
                )
        );
    }

    @Test
    void deveFiltrarPorSituacao() {

        List<Carro> resultado = carroRepository.findAll(
                CarroSpecification.filtrar(
                        null, null, null, null,
                        null, null, null, null,
                        null, null,
                        SituacaoVeiculo.VENDIDO
                )
        );

        assertEquals(1, resultado.size());
        assertEquals("Compass", resultado.get(0).getModelo());
    }

    @Test
    void deveCombinarMultiplosFiltros() {

        List<Carro> resultado = carroRepository.findAll(
                CarroSpecification.filtrar(
                        null, null, null, null,
                        null, 30000,
                        Combustivel.FLEX,
                        Transmissao.AUTOMATICA,
                        null,
                        new BigDecimal("150000.00"),
                        SituacaoVeiculo.DISPONIVEL
                )
        );

        assertEquals(1, resultado.size());
        assertEquals("Corolla", resultado.get(0).getModelo());
    }

    @Test
    void deveRetornarListaVaziaSemCorrespondencia() {

        List<Carro> resultado = carroRepository.findAll(
                CarroSpecification.filtrar(
                        "Ferrari", null, null, null,
                        null, null, null, null,
                        null, null, null
                )
        );

        assertTrue(resultado.isEmpty());
    }

    @Test
    void deveListarSomenteAtivosSemFiltros() {

        List<Carro> resultado = carroRepository.findAll(
                CarroSpecification.filtrar(
                        null, null, null, null,
                        null, null, null, null,
                        null, null, null
                )
        );

        assertEquals(4, resultado.size());

        assertTrue(
                resultado.stream().allMatch(Carro::isAtivo)
        );
    }

    @Test
    void naoDeveInterpretarPercentualComoCuringa() {

        List<Carro> resultado = carroRepository.findAll(
                CarroSpecification.filtrar(
                        "%", null, null, null,
                        null, null, null, null,
                        null, null, null
                )
        );

        assertTrue(resultado.isEmpty());
    }
}