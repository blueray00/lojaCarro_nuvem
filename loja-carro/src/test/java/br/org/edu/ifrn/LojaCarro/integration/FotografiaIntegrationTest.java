package br.org.edu.ifrn.LojaCarro.integration;

import br.org.edu.ifrn.LojaCarro.model.Carro;
import br.org.edu.ifrn.LojaCarro.model.enums.Combustivel;
import br.org.edu.ifrn.LojaCarro.model.enums.Transmissao;
import br.org.edu.ifrn.LojaCarro.model.enums.SituacaoVeiculo;
import br.org.edu.ifrn.LojaCarro.repository.CarroRepository;
import br.org.edu.ifrn.LojaCarro.services.LogService;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.annotation.DirtiesContext;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import br.org.edu.ifrn.LojaCarro.services.CarroService;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import org.springframework.security.test.context.support.WithMockUser;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

import org.springframework.amqp.rabbit.core.RabbitTemplate;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@WithMockUser(roles = "ADMIN")
class FotografiaIntegrationTest {

    @TempDir
    static Path diretorioTemporario;

    @DynamicPropertySource
    static void configurarPropriedades(
            DynamicPropertyRegistry registry) {

        registry.add(
                "app.upload.dir",
                () -> diretorioTemporario.toString()
        );

        registry.add(
                "spring.datasource.url",
                () -> "jdbc:h2:mem:fotografias_test;DB_CLOSE_DELAY=-1"
        );
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CarroRepository carroRepository;

    @Autowired
    private CarroService carroService;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @MockitoBean
    private LogService logService;

    @MockitoBean
    private RabbitTemplate rabbitTemplate;

    private Carro carro;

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
        carro.setDescricao("Veiculo utilizado em testes.");
        carro.setSituacao(SituacaoVeiculo.DISPONIVEL);
        carro.setAtivo(true);

        carro = carroRepository.saveAndFlush(carro);
    }

    @AfterEach
    void limpar() throws IOException {

        if (carro != null && carro.getId() != null) {
            carroRepository.deleteById(carro.getId());
        }

        try (var arquivos = Files.list(diretorioTemporario)) {

            for (Path arquivo : arquivos.toList()) {
                Files.deleteIfExists(arquivo);
            }
        }
    }

    // ============================
    // METODOS AUXILIARES
    // ============================

    private byte[] criarImagem(Color cor)
            throws IOException {

        BufferedImage imagem = new BufferedImage(
                10,
                10,
                BufferedImage.TYPE_INT_RGB
        );

        for (int x = 0; x < imagem.getWidth(); x++) {
            for (int y = 0; y < imagem.getHeight(); y++) {
                imagem.setRGB(x, y, cor.getRGB());
            }
        }

        ByteArrayOutputStream saida =
                new ByteArrayOutputStream();

        assertTrue(ImageIO.write(imagem, "png", saida));

        return saida.toByteArray();
    }

    private String enviarFotografia(byte[] dados)
            throws Exception {

        MockMultipartFile arquivo = new MockMultipartFile(
                "arquivo",
                "corolla.png",
                "image/png",
                dados
        );

        mockMvc.perform(
                        multipart(
                                "/carro/{id}/fotografia",
                                carro.getId()
                        ).file(arquivo)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fotografia").isString());

        return carroRepository.findById(carro.getId())
                .orElseThrow()
                .getFotografia();
    }

    // ============================
    // UPLOAD
    // ============================

    @Test
    void deveEnviarFotografiaValida() throws Exception {

        byte[] dados = criarImagem(Color.BLUE);

        String nome = enviarFotografia(dados);

        assertNotNull(nome);
        assertTrue(nome.endsWith(".png"));

        Path caminho = diretorioTemporario.resolve(nome);

        assertTrue(Files.exists(caminho));

        assertArrayEquals(
                dados,
                Files.readAllBytes(caminho)
        );
    }

    @Test
    void deveSubstituirFotografiaAnterior()
            throws Exception {

        String primeira = enviarFotografia(
                criarImagem(Color.BLUE)
        );

        Path caminhoAnterior =
                diretorioTemporario.resolve(primeira);

        assertTrue(Files.exists(caminhoAnterior));

        byte[] novaImagem = criarImagem(Color.RED);

        String segunda = enviarFotografia(novaImagem);

        assertNotEquals(primeira, segunda);

        assertFalse(Files.exists(caminhoAnterior));

        Path caminhoNovo =
                diretorioTemporario.resolve(segunda);

        assertTrue(Files.exists(caminhoNovo));

        assertArrayEquals(
                novaImagem,
                Files.readAllBytes(caminhoNovo)
        );
    }

    // ============================
    // RECUPERACAO
    // ============================

    @Test
    void deveRecuperarFotografiaExistente()
            throws Exception {

        byte[] dados = criarImagem(Color.BLUE);

        enviarFotografia(dados);

        mockMvc.perform(
                        get(
                                "/carro/{id}/fotografia",
                                carro.getId()
                        )
                )
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"))
                .andExpect(content().bytes(dados))
                .andExpect(
                        header().string(
                                "Content-Disposition",
                                "inline"
                        )
                );
    }

    @Test
    void deveRetornar404QuandoNaoPossuiFotografia()
            throws Exception {

        mockMvc.perform(
                        get(
                                "/carro/{id}/fotografia",
                                carro.getId()
                        )
                )
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.erro").exists());
    }

    @Test
    void naoDeveRecuperarFotografiaDeCarroInexistente()
            throws Exception {

        mockMvc.perform(
                        get("/carro/{id}/fotografia", 999999L)
                )
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.erro").exists());
    }

    // ============================
    // VALIDACOES
    // ============================

    @Test
    void naoDeveAceitarArquivoDeTexto()
            throws Exception {

        MockMultipartFile arquivo = new MockMultipartFile(
                "arquivo",
                "teste.txt",
                "text/plain",
                "Arquivo invalido".getBytes()
        );

        mockMvc.perform(
                        multipart(
                                "/carro/{id}/fotografia",
                                carro.getId()
                        ).file(arquivo)
                )
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.erro").exists());

        assertNull(
                carroRepository.findById(carro.getId())
                        .orElseThrow()
                        .getFotografia()
        );
    }

    @Test
    void naoDeveAceitarArquivoVazio()
            throws Exception {

        MockMultipartFile arquivo = new MockMultipartFile(
                "arquivo",
                "vazio.png",
                "image/png",
                new byte[0]
        );

        mockMvc.perform(
                        multipart(
                                "/carro/{id}/fotografia",
                                carro.getId()
                        ).file(arquivo)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erro").exists());
    }

    @Test
    void naoDeveAceitarArquivoAcimaDe5MB()
            throws Exception {

        MockMultipartFile arquivo = new MockMultipartFile(
                "arquivo",
                "grande.png",
                "image/png",
                new byte[5 * 1024 * 1024 + 1]
        );

        mockMvc.perform(
                        multipart(
                                "/carro/{id}/fotografia",
                                carro.getId()
                        ).file(arquivo)
                )
                .andExpect(status().isPayloadTooLarge())
                .andExpect(jsonPath("$.erro").exists());
    }

    @Test
    void devePreservarFotografiaQuandoNovoUploadForInvalido()
            throws Exception {

        byte[] dados = criarImagem(Color.BLUE);

        String nomeOriginal = enviarFotografia(dados);

        MockMultipartFile arquivoInvalido =
                new MockMultipartFile(
                        "arquivo",
                        "falsa.png",
                        "image/png",
                        "Conteudo invalido".getBytes()
                );

        mockMvc.perform(
                        multipart(
                                "/carro/{id}/fotografia",
                                carro.getId()
                        ).file(arquivoInvalido)
                )
                .andExpect(status().isUnsupportedMediaType());

        String nomeAtual = carroRepository
                .findById(carro.getId())
                .orElseThrow()
                .getFotografia();

        assertEquals(nomeOriginal, nomeAtual);

        assertArrayEquals(
                dados,
                Files.readAllBytes(
                        diretorioTemporario.resolve(nomeOriginal)
                )
        );
    }

    // ============================
    // EXCLUSAO LOGICA
    // ============================

    @Test
    void naoDeveRecuperarFotografiaDeCarroExcluido()
            throws Exception {

        String nome = enviarFotografia(
                criarImagem(Color.BLUE)
        );

        mockMvc.perform(
                        delete("/carro/{id}", carro.getId())
                )
                .andExpect(status().isNoContent());

        mockMvc.perform(
                        get(
                                "/carro/{id}/fotografia",
                                carro.getId()
                        )
                )
                .andExpect(status().isNotFound());

        Carro excluido = carroRepository
                .findById(carro.getId())
                .orElseThrow();

        assertFalse(excluido.isAtivo());
        assertEquals(nome, excluido.getFotografia());
    }

    @Test
    void naoDeveEnviarFotografiaParaCarroExcluido()
            throws Exception {

        mockMvc.perform(
                        delete("/carro/{id}", carro.getId())
                )
                .andExpect(status().isNoContent());

        MockMultipartFile arquivo = new MockMultipartFile(
                "arquivo",
                "corolla.png",
                "image/png",
                criarImagem(Color.BLUE)
        );

        mockMvc.perform(
                        multipart(
                                "/carro/{id}/fotografia",
                                carro.getId()
                        ).file(arquivo)
                )
                .andExpect(status().isNotFound());
    }
    @Test
    void deveSubstituirFotografiasSimultaneasSemArquivosOrfaos()
            throws Exception {

        // Cria uma fotografia inicial
        byte[] imagemInicial = criarImagem(Color.WHITE);

        String fotografiaInicial =
                enviarFotografia(imagemInicial);

        assertTrue(
                Files.exists(
                        diretorioTemporario.resolve(fotografiaInicial)
                )
        );

        // Cria duas fotografias diferentes
        byte[] imagemA = criarImagem(Color.RED);
        byte[] imagemB = criarImagem(Color.BLUE);

        // Cria duas threads para executar os uploads
        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        CountDownLatch prontas = new CountDownLatch(2);
        CountDownLatch iniciar = new CountDownLatch(1);

        Long id = carro.getId();

        try {

            Future<Integer> requisicaoA = executor.submit(() -> {

                prontas.countDown();

                if (!iniciar.await(10, TimeUnit.SECONDS)) {
                    throw new IllegalStateException(
                            "Tempo limite para iniciar o upload A."
                    );
                }

                MockMultipartFile arquivo =
                        new MockMultipartFile(
                                "arquivo",
                                "fotografia-a.png",
                                "image/png",
                                imagemA
                        );

                return mockMvc.perform(
                        multipart("/carro/{id}/fotografia", id)
                                .file(arquivo)
                                .with(user("admin").roles("ADMIN"))
                ).andReturn().getResponse().getStatus();
            });

            Future<Integer> requisicaoB = executor.submit(() -> {

                prontas.countDown();

                if (!iniciar.await(10, TimeUnit.SECONDS)) {
                    throw new IllegalStateException(
                            "Tempo limite para iniciar o upload B."
                    );
                }

                MockMultipartFile arquivo =
                        new MockMultipartFile(
                                "arquivo",
                                "fotografia-b.png",
                                "image/png",
                                imagemB
                        );

                return mockMvc.perform(
                        multipart("/carro/{id}/fotografia", id)
                                .file(arquivo)
                                .with(user("admin").roles("ADMIN"))
                ).andReturn().getResponse().getStatus();
            });

            // Aguarda as duas threads ficarem prontas
            assertTrue(
                    prontas.await(10, TimeUnit.SECONDS)
            );

            // Libera as duas requisicoes
            iniciar.countDown();

            // Verifica se os dois uploads foram bem-sucedidos
            assertEquals(
                    200,
                    requisicaoA.get(30, TimeUnit.SECONDS).intValue()
            );

            assertEquals(
                    200,
                    requisicaoB.get(30, TimeUnit.SECONDS).intValue()
            );

        } finally {

            iniciar.countDown();

            executor.shutdownNow();

            assertTrue(
                    executor.awaitTermination(
                            30,
                            TimeUnit.SECONDS
                    )
            );
        }

        // Consulta o estado final do veiculo
        Carro carroAtualizado =
                carroRepository.findById(id)
                        .orElseThrow();

        String fotografiaFinal =
                carroAtualizado.getFotografia();

        assertNotNull(fotografiaFinal);

        assertNotEquals(
                fotografiaInicial,
                fotografiaFinal
        );

        // Verifica se a fotografia inicial foi removida
        assertFalse(
                Files.exists(
                        diretorioTemporario.resolve(fotografiaInicial)
                )
        );

        // Verifica se a fotografia final existe
        Path caminhoFinal =
                diretorioTemporario.resolve(fotografiaFinal);

        assertTrue(Files.exists(caminhoFinal));

        // Verifica se existe apenas uma fotografia
        try (Stream<Path> arquivos =
                     Files.list(diretorioTemporario)) {

            long quantidade = arquivos
                    .filter(Files::isRegularFile)
                    .count();

            assertEquals(1L, quantidade);
        }

        // Verifica o conteudo da fotografia final
        byte[] conteudoFinal =
                Files.readAllBytes(caminhoFinal);

        assertTrue(
                java.util.Arrays.equals(conteudoFinal, imagemA)
                        || java.util.Arrays.equals(
                        conteudoFinal,
                        imagemB
                )
        );

        // Verifica se a fotografia pode ser recuperada
        mockMvc.perform(
                        get("/carro/{id}/fotografia", id)
                )
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"))
                .andExpect(content().bytes(conteudoFinal));
    }
    @Test
    void devePreservarFotografiaAnteriorQuandoOcorrerRollback()
            throws Exception {

        byte[] imagemOriginal = criarImagem(Color.WHITE);

        String fotografiaOriginal =
                enviarFotografia(imagemOriginal);

        byte[] novaImagem = criarImagem(Color.RED);

        MockMultipartFile arquivo = new MockMultipartFile(
                "arquivo",
                "nova-fotografia.png",
                "image/png",
                novaImagem
        );

        TransactionTemplate transactionTemplate =
                new TransactionTemplate(transactionManager);

        String novaFotografia = transactionTemplate.execute(status -> {

            Carro atualizado = carroService.salvarFotografia(
                    carro.getId(),
                    arquivo
            );

            String nome = atualizado.getFotografia();

            assertTrue(
                    Files.exists(diretorioTemporario.resolve(nome))
            );

            // Forca o rollback da transacao
            status.setRollbackOnly();

            return nome;
        });

        assertNotNull(novaFotografia);

        assertNotEquals(
                fotografiaOriginal,
                novaFotografia
        );

        Carro carroAtualizado = carroRepository
                .findById(carro.getId())
                .orElseThrow();

        // O banco deve preservar a fotografia original
        assertEquals(
                fotografiaOriginal,
                carroAtualizado.getFotografia()
        );

        // A fotografia original deve continuar existindo
        assertTrue(
                Files.exists(
                        diretorioTemporario.resolve(fotografiaOriginal)
                )
        );

        // A nova fotografia deve ser removida
        assertFalse(
                Files.exists(
                        diretorioTemporario.resolve(novaFotografia)
                )
        );

        assertArrayEquals(
                imagemOriginal,
                Files.readAllBytes(
                        diretorioTemporario.resolve(fotografiaOriginal)
                )
        );
    }
}
