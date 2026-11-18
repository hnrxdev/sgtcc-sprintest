package br.edu.uvv.sgtcc.service;

import br.edu.uvv.sgtcc.domain.ArquivoArmazenado;
import br.edu.uvv.sgtcc.dto.ArquivoDownload;
import br.edu.uvv.sgtcc.exception.RecursoNaoEncontradoException;
import br.edu.uvv.sgtcc.exception.RegraNegocioException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Grava os arquivos enviados na pasta de uploads e devolve os metadados para o banco. */
@Service
public class ArmazenamentoArquivoService {

    public static final Set<String> PDF_OU_DOCX = Set.of("pdf", "docx");
    public static final Set<String> SOMENTE_PDF = Set.of("pdf");

    private static final Map<String, String> TIPOS = Map.of(
            "pdf", "application/pdf",
            "docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document");

    private final Path pastaUploads;

    public ArmazenamentoArquivoService(@Value("${sgtcc.uploads.dir:uploads}") String pasta) {
        this.pastaUploads = Path.of(pasta).toAbsolutePath().normalize();
        try {
            Files.createDirectories(pastaUploads);
        } catch (IOException e) {
            throw new UncheckedIOException("Não foi possível criar a pasta de uploads: " + pastaUploads, e);
        }
    }

    /** @return os dados do arquivo gravado, ou {@code null} se nenhum arquivo foi enviado. */
    public ArquivoArmazenado salvar(MultipartFile arquivo, Set<String> extensoesPermitidas) {
        if (arquivo == null || arquivo.isEmpty()) {
            return null;
        }
        String nomeOriginal = limparNome(arquivo.getOriginalFilename());
        String extensao = validarExtensao(nomeOriginal, extensoesPermitidas);
        try (InputStream conteudo = arquivo.getInputStream()) {
            return gravar(nomeOriginal, extensao, conteudo, arquivo.getSize());
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao gravar o arquivo enviado", e);
        }
    }

    /** Usado pelos dados de exemplo para criar arquivos sem passar por um upload HTTP. */
    public ArquivoArmazenado salvar(String nomeOriginal, byte[] conteudo) {
        String extensao = validarExtensao(nomeOriginal, PDF_OU_DOCX);
        try (InputStream entrada = new java.io.ByteArrayInputStream(conteudo)) {
            return gravar(nomeOriginal, extensao, entrada, conteudo.length);
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao gravar o arquivo de exemplo", e);
        }
    }

    public ArquivoDownload carregar(ArquivoArmazenado arquivo) {
        Path caminho = pastaUploads.resolve(arquivo.getNomeArmazenado()).normalize();
        if (!caminho.startsWith(pastaUploads) || !Files.exists(caminho)) {
            throw new RecursoNaoEncontradoException("O arquivo não foi encontrado no servidor.");
        }
        return new ArquivoDownload(new FileSystemResource(caminho), arquivo.getNomeOriginal(),
                arquivo.getTipoConteudo());
    }

    private ArquivoArmazenado gravar(String nomeOriginal, String extensao, InputStream conteudo, long tamanho)
            throws IOException {
        String nomeArmazenado = UUID.randomUUID() + "." + extensao;
        Files.copy(conteudo, pastaUploads.resolve(nomeArmazenado), StandardCopyOption.REPLACE_EXISTING);
        return new ArquivoArmazenado(nomeOriginal, nomeArmazenado, TIPOS.get(extensao), tamanho);
    }

    private static String validarExtensao(String nome, Set<String> permitidas) {
        int ponto = nome.lastIndexOf('.');
        String extensao = ponto < 0 ? "" : nome.substring(ponto + 1).toLowerCase(Locale.ROOT);
        if (!permitidas.contains(extensao)) {
            String lista = String.join(" ou ", permitidas.stream().sorted().map(e -> e.toUpperCase(Locale.ROOT)).toList());
            throw new RegraNegocioException("Formato de arquivo não permitido. Envie um arquivo " + lista + ".");
        }
        return extensao;
    }

    /** Remove caminhos ("C:\\pasta\\x.pdf" → "x.pdf") e caracteres de controle do nome original. */
    private static String limparNome(String nome) {
        if (nome == null || nome.isBlank()) {
            return "arquivo";
        }
        String semCaminho = nome.replaceAll(".*[/\\\\]", "");
        return semCaminho.replaceAll("\\p{Cntrl}", "").trim();
    }
}
