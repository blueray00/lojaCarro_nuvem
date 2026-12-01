package br.org.edu.ifrn.LojaCarro.services;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import javax.imageio.ImageIO;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class FotografiaServiceTest {

    @TempDir
    Path diretorioTemporario;

    private FotografiaService fotografiaService;

    @BeforeEach
    void configurar() {

        fotografiaService = new FotografiaService(
                diretorioTemporario.toString()
        );
    }

    // ============================
    // CRIAR IMAGEM REAL
    // ============================

    private byte[] criarImagem(String formato)
            throws IOException {

        BufferedImage imagem = new BufferedImage(
                10,
                10,
                BufferedImage.TYPE_INT_RGB
        );

        ByteArrayOutputStream saida =
                new ByteArrayOutputStream();

        assertTrue(ImageIO.write(imagem, formato, saida));

        return saida.toByteArray();
    }

    // ============================
    // ARMAZENAMENTO
    // ============================

    @Test
    void deveSalvarFotografiaPng() throws IOException {

        byte[] dados = criarImagem("png");

        MockMultipartFile arquivo = new MockMultipartFile(
                "arquivo",
                "corolla.png",
                "image/png",
                dados
        );

        String nome = fotografiaService.salvar(arquivo);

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
    void deveSalvarFotografiaJpeg() throws IOException {

        MockMultipartFile arquivo = new MockMultipartFile(
                "arquivo",
                "corolla.jpeg",
                "image/jpeg",
                criarImagem("jpg")
        );

        String nome = fotografiaService.salvar(arquivo);

        assertTrue(nome.endsWith(".jpg"));

        assertTrue(Files.exists(
                diretorioTemporario.resolve(nome)
        ));
    }

    @Test
    void deveGerarNomesUnicos() throws IOException {

        MockMultipartFile arquivo = new MockMultipartFile(
                "arquivo",
                "corolla.png",
                "image/png",
                criarImagem("png")
        );

        String primeiro = fotografiaService.salvar(arquivo);
        String segundo = fotografiaService.salvar(arquivo);

        assertNotEquals(primeiro, segundo);

        assertTrue(Files.exists(
                diretorioTemporario.resolve(primeiro)
        ));

        assertTrue(Files.exists(
                diretorioTemporario.resolve(segundo)
        ));
    }

    // ============================
    // VALIDACOES
    // ============================

    @Test
    void naoDeveSalvarArquivoVazio() {

        MockMultipartFile arquivo = new MockMultipartFile(
                "arquivo",
                "vazio.png",
                "image/png",
                new byte[0]
        );

        ResponseStatusException erro = assertThrows(
                ResponseStatusException.class,
                () -> fotografiaService.salvar(arquivo)
        );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                erro.getStatusCode()
        );
    }

    @Test
    void naoDeveSalvarArquivoAcimaDe5MB() {

        byte[] dados = new byte[5 * 1024 * 1024 + 1];

        MockMultipartFile arquivo = new MockMultipartFile(
                "arquivo",
                "grande.png",
                "image/png",
                dados
        );

        ResponseStatusException erro = assertThrows(
                ResponseStatusException.class,
                () -> fotografiaService.salvar(arquivo)
        );

        assertEquals(
                HttpStatus.PAYLOAD_TOO_LARGE,
                erro.getStatusCode()
        );
    }

    @Test
    void naoDeveSalvarArquivoDeTexto() {

        MockMultipartFile arquivo = new MockMultipartFile(
                "arquivo",
                "teste.txt",
                "text/plain",
                "Arquivo invalido".getBytes()
        );

        ResponseStatusException erro = assertThrows(
                ResponseStatusException.class,
                () -> fotografiaService.salvar(arquivo)
        );

        assertEquals(
                HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                erro.getStatusCode()
        );
    }

    @Test
    void naoDeveSalvarImagemComExtensaoFalsa() {

        MockMultipartFile arquivo = new MockMultipartFile(
                "arquivo",
                "foto.png",
                "image/png",
                "Nao sou uma imagem".getBytes()
        );

        ResponseStatusException erro = assertThrows(
                ResponseStatusException.class,
                () -> fotografiaService.salvar(arquivo)
        );

        assertEquals(
                HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                erro.getStatusCode()
        );
    }

    @Test
    void naoDeveSalvarImagemComExtensaoIncompativel()
            throws IOException {

        MockMultipartFile arquivo = new MockMultipartFile(
                "arquivo",
                "foto.jpg",
                "image/jpeg",
                criarImagem("png")
        );

        ResponseStatusException erro = assertThrows(
                ResponseStatusException.class,
                () -> fotografiaService.salvar(arquivo)
        );

        assertEquals(
                HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                erro.getStatusCode()
        );
    }

    @Test
    void naoDeveSalvarImagemComAssinaturaValidaMasCorrompida()
            throws IOException {

        // Assinatura PNG valida, mas sem os dados da imagem
        byte[] conteudo = {
                (byte) 0x89,
                0x50,
                0x4E,
                0x47,
                0x0D,
                0x0A,
                0x1A,
                0x0A
        };

        MockMultipartFile arquivo = new MockMultipartFile(
                "arquivo",
                "corrompida.png",
                "image/png",
                conteudo
        );

        ResponseStatusException erro = assertThrows(
                ResponseStatusException.class,
                () -> fotografiaService.salvar(arquivo)
        );

        assertEquals(
                HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                erro.getStatusCode()
        );

        // Garante que nenhum arquivo invalido foi armazenado
        try (Stream<Path> arquivos =
                     Files.list(diretorioTemporario)) {

            assertEquals(0L, arquivos.count());
        }
    }

    // ============================
    // RECUPERACAO
    // ============================

    @Test
    void deveRecuperarFotografiaExistente()
            throws IOException {

        byte[] dados = criarImagem("png");

        MockMultipartFile arquivo = new MockMultipartFile(
                "arquivo",
                "corolla.png",
                "image/png",
                dados
        );

        String nome = fotografiaService.salvar(arquivo);

        Resource recurso = fotografiaService.recuperar(nome);

        assertTrue(recurso.exists());
        assertTrue(recurso.isReadable());
        assertEquals(nome, recurso.getFilename());

        try (var entrada = recurso.getInputStream()) {

            assertArrayEquals(
                    dados,
                    entrada.readAllBytes()
            );
        }
    }

    @Test
    void naoDeveRecuperarFotografiaInexistente() {

        String nome =
                "550e8400-e29b-41d4-a716-446655440000.png";

        ResponseStatusException erro = assertThrows(
                ResponseStatusException.class,
                () -> fotografiaService.recuperar(nome)
        );

        assertEquals(
                HttpStatus.NOT_FOUND,
                erro.getStatusCode()
        );
    }

    @Test
    void naoDevePermitirCaminhoInvalido() {

        ResponseStatusException erro = assertThrows(
                ResponseStatusException.class,
                () -> fotografiaService.recuperar(
                        "../arquivo.png"
                )
        );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                erro.getStatusCode()
        );
    }

    // ============================
    // EXCLUSAO
    // ============================

    @Test
    void deveExcluirFotografia() throws IOException {

        MockMultipartFile arquivo = new MockMultipartFile(
                "arquivo",
                "corolla.png",
                "image/png",
                criarImagem("png")
        );

        String nome = fotografiaService.salvar(arquivo);

        Path caminho = diretorioTemporario.resolve(nome);

        assertTrue(Files.exists(caminho));

        fotografiaService.excluir(nome);

        assertFalse(Files.exists(caminho));
    }

    // ============================
    // CONTENT TYPE
    // ============================

    @Test
    void deveIdentificarContentTypes() {

        assertEquals(
                "image/jpeg",
                fotografiaService.identificarContentType("foto.jpg")
        );

        assertEquals(
                "image/png",
                fotografiaService.identificarContentType("foto.png")
        );

        assertEquals(
                "image/webp",
                fotografiaService.identificarContentType("foto.webp")
        );
    }
}