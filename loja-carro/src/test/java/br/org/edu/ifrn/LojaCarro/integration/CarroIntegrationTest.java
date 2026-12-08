package br.org.edu.ifrn.LojaCarro.integration;

import br.org.edu.ifrn.LojaCarro.model.Carro;
import br.org.edu.ifrn.LojaCarro.model.enums.Combustivel;
import br.org.edu.ifrn.LojaCarro.model.enums.Transmissao;
import br.org.edu.ifrn.LojaCarro.model.enums.SituacaoVeiculo;
import br.org.edu.ifrn.LojaCarro.repository.CarroRepository;
import br.org.edu.ifrn.LojaCarro.services.LogService;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Path;
import java.nio.file.Files;

import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@WithMockUser(roles = "ADMIN")
class CarroIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CarroRepository carroRepository;

    @MockitoBean
    private LogService logService;

    private Carro corolla;
    private Carro civic;
    private Carro carroInativo;

    @MockitoBean
    private RabbitTemplate rabbitTemplate;

    @TempDir
    static Path diretorioTemporario;

    @DynamicPropertySource
    static void configurarPropriedades(
            DynamicPropertyRegistry registry
    ) {

        registry.add(
                "app.upload.dir",
                () -> diretorioTemporario.toString()
        );
    }

    private MockMultipartFile criarFotografia() throws Exception {

        BufferedImage imagem = new BufferedImage(
                10,
                10,
                BufferedImage.TYPE_INT_RGB
        );

        ByteArrayOutputStream saida =
                new ByteArrayOutputStream();

        ImageIO.write(imagem, "png", saida);

        return new MockMultipartFile(
                "arquivo",
                "veiculo.png",
                "image/png",
                saida.toByteArray()
        );
    }

    private MockMultipartFile criarParteCarro(Carro carro)
            throws Exception {

        return new MockMultipartFile(
                "carro",
                "",
                MediaType.APPLICATION_JSON_VALUE,
                objectMapper.writeValueAsBytes(carro)
        );
    }

    @BeforeEach
    void configurar() {

        corolla = criarCarro(
                "Toyota",
                "Corolla",
                "145900.00"
        );

        civic = criarCarro(
                "Honda",
                "Civic",
                "159900.00"
        );

        carroInativo = criarCarro(
                "Toyota",
                "Yaris",
                "89900.00"
        );

        carroInativo.setAtivo(false);

        corolla = carroRepository.saveAndFlush(corolla);
        civic = carroRepository.saveAndFlush(civic);

        carroInativo = carroRepository
                .saveAndFlush(carroInativo);

    }

    private Carro criarCarro(
            String marca,
            String modelo,
            String preco
    ) {

        Carro carro = new Carro();

        carro.setMarca(marca);
        carro.setModelo(modelo);
        carro.setAnoFabricacao(2024);
        carro.setAnoModelo(2025);
        carro.setCor("Prata");
        carro.setQuilometragem(15000);
        carro.setCombustivel(Combustivel.FLEX);
        carro.setTransmissao(Transmissao.AUTOMATICA);
        carro.setPreco(new BigDecimal(preco));
        carro.setDescricao("Veiculo utilizado em testes.");
        carro.setSituacao(SituacaoVeiculo.DISPONIVEL);
        carro.setAtivo(true);

        return carro;
    }

    // ============================
    // CADASTRO
    // ============================

    @Test
    void deveCadastrarCarro() throws Exception {

        Carro novo = criarCarro(
                "Fiat",
                "Uno",
                "35900.00"
        );

        mockMvc.perform(
                        multipart("/carro")
                                .file(criarParteCarro(novo))
                                .file(criarFotografia())
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.marca").value("Fiat"))
                .andExpect(jsonPath("$.modelo").value("Uno"))
                .andExpect(jsonPath("$.ativo").value(true))
                .andExpect(jsonPath("$.fotografia").isNotEmpty());

        Carro salvo = carroRepository
                .findFirstByModeloIgnoreCaseAndAtivoTrue("Uno")
                .orElseThrow();

        assertNotNull(salvo.getFotografia());

        assertTrue(
                Files.exists(
                        diretorioTemporario.resolve(
                                salvo.getFotografia()
                        )
                )
        );
    }

    @Test
    void naoDeveCadastrarCarroSemMarca() throws Exception {

        Carro novo = criarCarro(
                null,
                "Uno",
                "35900.00"
        );

        mockMvc.perform(
                        multipart("/carro")
                                .file(criarParteCarro(novo))
                                .file(criarFotografia())
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erro").exists());

        assertEquals(3L, carroRepository.count());
    }

    @Test
    void naoDeveCadastrarCarroComPrecoNegativo()
            throws Exception {

        Carro novo = criarCarro(
                "Fiat",
                "Uno",
                "-1000.00"
        );

        mockMvc.perform(
                        multipart("/carro")
                                .file(criarParteCarro(novo))
                                .file(criarFotografia())
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erro").exists());

        assertEquals(3L, carroRepository.count());
    }

    // ============================
    // CONSULTAS
    // ============================

    @Test
    void deveListarSomenteCarrosAtivos() throws Exception {

        mockMvc.perform(get("/carro"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].ativo").value(true))
                .andExpect(jsonPath("$[1].ativo").value(true));
    }

    @Test
    void deveBuscarCarroPorId() throws Exception {

        mockMvc.perform(
                        get("/carro/{id}", corolla.getId())
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.marca").value("Toyota"))
                .andExpect(jsonPath("$.modelo").value("Corolla"));
    }

    @Test
    void deveRetornar404ParaCarroInexistente()
            throws Exception {

        mockMvc.perform(get("/carro/{id}", 999999L))
                .andExpect(status().isNotFound());
    }

    @Test
    void naoDeveConsultarCarroInativo() throws Exception {

        mockMvc.perform(
                        get("/carro/{id}", carroInativo.getId())
                )
                .andExpect(status().isNotFound());
    }

    // ============================
    // ATUALIZACAO
    // ============================

    @Test
    void deveAtualizarCarro() throws Exception {

        Carro dados = criarCarro(
                "Toyota",
                "Corolla",
                "139900.00"
        );

        dados.setQuilometragem(18000);
        dados.setSituacao(SituacaoVeiculo.RESERVADO);

        mockMvc.perform(
                        put("/carro/{id}", corolla.getId())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        objectMapper
                                                .writeValueAsString(dados)
                                )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.preco").value(139900.00))
                .andExpect(jsonPath("$.quilometragem").value(18000))
                .andExpect(jsonPath("$.situacao").value("RESERVADO"));

        Carro atualizado = carroRepository
                .findById(corolla.getId())
                .orElseThrow();

        assertEquals(
                0,
                atualizado.getPreco().compareTo(
                        new BigDecimal("139900.00")
                )
        );

        assertEquals(
                SituacaoVeiculo.RESERVADO,
                atualizado.getSituacao()
        );
    }

    @Test
    void naoDeveAtualizarCarroInexistente()
            throws Exception {

        Carro dados = criarCarro(
                "Toyota",
                "Corolla",
                "139900.00"
        );

        mockMvc.perform(
                        put("/carro/{id}", 999999L)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        objectMapper
                                                .writeValueAsString(dados)
                                )
                )
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.erro").exists());
    }

    // ============================
    // EXCLUSAO LOGICA
    // ============================

    @Test
    void deveExcluirCarroLogicamente() throws Exception {

        Long id = corolla.getId();

        mockMvc.perform(delete("/carro/{id}", id))
                .andExpect(status().isNoContent());

        Carro excluido = carroRepository
                .findById(id)
                .orElseThrow();

        assertFalse(excluido.isAtivo());

        assertEquals(3L, carroRepository.count());

        mockMvc.perform(get("/carro/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    void naoDeveExcluirCarroInexistente()
            throws Exception {

        mockMvc.perform(delete("/carro/{id}", 999999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.erro").exists());
    }

    // ============================
    // FILTROS
    // ============================

    @Test
    void deveFiltrarPorMarca() throws Exception {

        mockMvc.perform(
                        get("/carro/filtrar")
                                .param("marca", "toyota")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(
                        jsonPath("$[0].modelo").value("Corolla")
                );
    }

    @Test
    void deveCombinarFiltros() throws Exception {

        mockMvc.perform(
                        get("/carro/filtrar")
                                .param("combustivel", "FLEX")
                                .param("transmissao", "AUTOMATICA")
                                .param("precoMaximo", "150000")
                                .param("situacao", "DISPONIVEL")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(
                        jsonPath("$[0].modelo").value("Corolla")
                );
    }

    @Test
    void deveRetornarListaVaziaSemCorrespondencia()
            throws Exception {

        mockMvc.perform(
                        get("/carro/filtrar")
                                .param("marca", "Ferrari")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void naoDeveAceitarQuilometragemMaximaNegativa()
            throws Exception {

        mockMvc.perform(
                        get("/carro/filtrar")
                                .param("quilometragemMaxima", "-100")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erro").exists());
    }

    @Test
    void naoDeveAceitarFaixaDePrecoInvalida()
            throws Exception {

        mockMvc.perform(
                        get("/carro/filtrar")
                                .param("precoMinimo", "200000")
                                .param("precoMaximo", "100000")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erro").exists());
    }

    @Test
    void deveConsultarCarrosPorSituacao() throws Exception {

        mockMvc.perform(
                        get("/carro/situacao/DISPONIVEL")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }
    @Test
    void naoDeveCadastrarCarroSemFotografia()
            throws Exception {

        Carro novo = criarCarro(
                "Fiat",
                "Uno",
                "35900.00"
        );

        mockMvc.perform(
                        multipart("/carro")
                                .file(criarParteCarro(novo))
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erro").exists());

        assertEquals(3L, carroRepository.count());
    }
}