package br.org.edu.ifrn.LojaCarro.services;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.Iterator;
import java.util.Locale;
import java.util.UUID;

@Service
public class FotografiaService {

    private static final long TAMANHO_MAXIMO =
            5L * 1024 * 1024;

    private static final int MAX_DIMENSAO = 10000;

    private static final long MAX_PIXELS = 25000000L;

    private final Path diretorio;

    public FotografiaService(
            @Value("${app.upload.dir:IMG}") String pasta
    ) {
        this.diretorio = Paths.get(pasta)
                .toAbsolutePath()
                .normalize();
    }

    // ============================
    // ARMAZENAR FOTOGRAFIA
    // ============================

    public String salvar(MultipartFile arquivo) {

        if (arquivo == null || arquivo.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Nenhuma fotografia foi enviada."
            );
        }

        if (arquivo.getSize() > TAMANHO_MAXIMO) {
            throw new ResponseStatusException(
                    HttpStatus.PAYLOAD_TOO_LARGE,
                    "A fotografia deve ter no maximo 5 MB."
            );
        }

        try {

            byte[] dados = arquivo.getBytes();

            String extensao = identificarFormato(dados);

            validarExtensao(
                    arquivo.getOriginalFilename(),
                    extensao
            );

            // Valida a integridade antes de salvar
            validarIntegridadeImagem(dados);

            String nomeArquivo =
                    UUID.randomUUID() + "." + extensao;

            Files.createDirectories(diretorio);

            Path destino = resolverCaminho(nomeArquivo);

            Files.write(
                    destino,
                    dados,
                    StandardOpenOption.CREATE_NEW
            );

            return nomeArquivo;

        } catch (IOException e) {

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Nao foi possivel armazenar a fotografia.",
                    e
            );
        }
    }

    // ============================
    // RECUPERAR FOTOGRAFIA
    // ============================

    public Resource recuperar(String nomeArquivo) {

        try {

            Path caminho = resolverCaminho(nomeArquivo);

            if (!Files.isRegularFile(caminho)) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Fotografia nao encontrada."
                );
            }

            Resource recurso =
                    new UrlResource(caminho.toUri());

            if (!recurso.exists() || !recurso.isReadable()) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Fotografia nao encontrada."
                );
            }

            return recurso;

        } catch (IOException e) {

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Erro ao recuperar a fotografia.",
                    e
            );
        }
    }

    // ============================
    // EXCLUIR ARQUIVO
    // ============================

    public void excluir(String nomeArquivo) {

        if (nomeArquivo == null || nomeArquivo.isBlank()) {
            return;
        }

        try {

            Files.deleteIfExists(
                    resolverCaminho(nomeArquivo)
            );

        } catch (IOException e) {

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Erro ao excluir a fotografia.",
                    e
            );
        }
    }

    // ============================
    // VALIDAR CAMINHO
    // ============================

    private Path resolverCaminho(String nomeArquivo) {

        if (nomeArquivo == null
                || !nomeArquivo.matches(
                "[a-f0-9-]{36}\\.(jpg|png|webp)"
        )) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Nome de fotografia invalido."
            );
        }

        Path caminho = diretorio.resolve(nomeArquivo)
                .normalize();

        if (!caminho.startsWith(diretorio)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Caminho de arquivo invalido."
            );
        }

        return caminho;
    }

    // ============================
    // IDENTIFICAR FORMATO
    // ============================

    private String identificarFormato(byte[] dados) {

        // JPEG
        if (dados.length >= 4
                && (dados[0] & 0xFF) == 0xFF
                && (dados[1] & 0xFF) == 0xD8
                && (dados[2] & 0xFF) == 0xFF) {

            return "jpg";
        }

        // PNG
        if (dados.length >= 8
                && (dados[0] & 0xFF) == 0x89
                && dados[1] == 0x50
                && dados[2] == 0x4E
                && dados[3] == 0x47
                && dados[4] == 0x0D
                && dados[5] == 0x0A
                && dados[6] == 0x1A
                && dados[7] == 0x0A) {

            return "png";
        }

        // WebP
        if (dados.length >= 12
                && dados[0] == 'R'
                && dados[1] == 'I'
                && dados[2] == 'F'
                && dados[3] == 'F'
                && dados[8] == 'W'
                && dados[9] == 'E'
                && dados[10] == 'B'
                && dados[11] == 'P') {

            return "webp";
        }

        throw new ResponseStatusException(
                HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                "Formato invalido. Utilize JPG, JPEG, PNG ou WebP."
        );
    }

    // ============================
    // VALIDAR EXTENSAO
    // ============================

    private void validarExtensao(
            String nomeOriginal,
            String formato
    ) {

        if (nomeOriginal == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Nome de arquivo invalido."
            );
        }

        String nome =
                nomeOriginal.toLowerCase(Locale.ROOT);

        boolean valido = switch (formato) {

            case "jpg" ->
                    nome.endsWith(".jpg")
                            || nome.endsWith(".jpeg");

            case "png" ->
                    nome.endsWith(".png");

            case "webp" ->
                    nome.endsWith(".webp");

            default -> false;
        };

        if (!valido) {

            throw new ResponseStatusException(
                    HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                    "A extensao nao corresponde ao formato da imagem."
            );
        }
    }

    // ============================
    // VALIDAR INTEGRIDADE DA IMAGEM
    // ============================

    private void validarIntegridadeImagem(byte[] conteudo) {

        try (ImageInputStream entrada =
                     ImageIO.createImageInputStream(
                             new ByteArrayInputStream(conteudo)
                     )) {

            if (entrada == null) {

                throw new ResponseStatusException(
                        HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                        "Nao foi possivel ler a imagem."
                );
            }

            Iterator<ImageReader> leitores =
                    ImageIO.getImageReaders(entrada);

            if (!leitores.hasNext()) {

                throw new ResponseStatusException(
                        HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                        "Imagem invalida ou corrompida."
                );
            }

            ImageReader leitor = leitores.next();

            try {

                leitor.setInput(entrada, true, true);

                int largura = leitor.getWidth(0);
                int altura = leitor.getHeight(0);

                if (largura <= 0
                        || altura <= 0
                        || largura > MAX_DIMENSAO
                        || altura > MAX_DIMENSAO
                        || (long) largura * altura > MAX_PIXELS) {

                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "A resolucao da imagem excede o limite permitido."
                    );
                }

                if (leitor.read(0) == null) {

                    throw new ResponseStatusException(
                            HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                            "Imagem invalida ou corrompida."
                    );
                }

            } finally {

                leitor.dispose();
            }

        } catch (IOException | IllegalArgumentException e) {

            throw new ResponseStatusException(
                    HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                    "Imagem invalida ou corrompida.",
                    e
            );
        }
    }

    // ============================
    // IDENTIFICAR CONTENT TYPE
    // ============================

    public String identificarContentType(String nomeArquivo) {

        if (nomeArquivo.endsWith(".jpg")) {
            return "image/jpeg";
        }

        if (nomeArquivo.endsWith(".png")) {
            return "image/png";
        }

        if (nomeArquivo.endsWith(".webp")) {
            return "image/webp";
        }

        throw new ResponseStatusException(
                HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                "Formato de imagem nao suportado."
        );
    }
}