package com.espfor.demo.service;

import com.espfor.demo.config.AppProperties;
import com.espfor.demo.exception.BusinessException;
import com.espfor.demo.exception.ResourceNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FileStorageService {

    public static final Set<String> IMAGE_EXTENSIONS = Set.of("png", "jpg", "jpeg", "webp");
    public static final Set<String> IMAGE_CONTENT_TYPES = Set.of("image/png", "image/jpeg", "image/webp");
    public static final Set<String> DOCUMENT_EXTENSIONS = Set.of("pdf", "png", "jpg", "jpeg", "webp");
    public static final Set<String> DOCUMENT_CONTENT_TYPES = Set.of("application/pdf", "image/png", "image/jpeg", "image/webp");
    public static final Set<String> MATERIAL_EXTENSIONS = Set.of(
            "pdf", "ppt", "pptx", "doc", "docx", "xls", "xlsx", "txt", "png", "jpg", "jpeg", "webp", "zip"
    );
    public static final Set<String> MATERIAL_CONTENT_TYPES = Set.of(
            "application/pdf",
            "application/vnd.ms-powerpoint",
            "application/vnd.openxmlformats-officedocument.presentationml.presentation",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/vnd.ms-excel",
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            "text/plain",
            "image/png",
            "image/jpeg",
            "image/webp",
            "application/zip",
            "application/x-zip-compressed",
            "application/octet-stream"
    );

    private final Path rootLocation;

    public FileStorageService(AppProperties appProperties) {
        this.rootLocation = Paths.get(appProperties.getStorage().getBaseDir()).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.rootLocation);
        } catch (IOException ex) {
            throw new IllegalStateException("Nao foi possivel inicializar diretorio de armazenamento: " + rootLocation, ex);
        }
    }

    public String store(MultipartFile file, String subdirectory, Set<String> allowedExtensions, Set<String> allowedContentTypes, long maxBytes) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("Arquivo obrigatorio e nao pode estar vazio.");
        }
        if (file.getSize() > maxBytes) {
            throw new BusinessException("Arquivo excede o tamanho maximo permitido de " + (maxBytes / (1024 * 1024)) + "MB.");
        }

        String originalName = StringUtils.cleanPath(file.getOriginalFilename() != null ? file.getOriginalFilename() : "");
        String extension = extractExtension(originalName);
        if (extension.isBlank() || !allowedExtensions.contains(extension)) {
            throw new BusinessException("Extensao de arquivo nao permitida. Permitidas: " + String.join(", ", allowedExtensions));
        }

        String contentType = file.getContentType();
        if (allowedContentTypes != null && !allowedContentTypes.isEmpty()) {
            if (contentType == null || !allowedContentTypes.contains(contentType.toLowerCase(Locale.ROOT))) {
                throw new BusinessException("Tipo MIME nao permitido: " + contentType);
            }
        }

        Path targetDir = resolveSafe(subdirectory);
        try {
            Files.createDirectories(targetDir);
            String filename = UUID.randomUUID() + "." + extension;
            Path targetFile = targetDir.resolve(filename).normalize();
            if (!targetFile.startsWith(this.rootLocation)) {
                throw new BusinessException("Caminho de destino invalido.");
            }
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, targetFile, StandardCopyOption.REPLACE_EXISTING);
            }
            return this.rootLocation.relativize(targetFile).toString().replace('\\', '/');
        } catch (IOException ex) {
            throw new IllegalStateException("Erro ao armazenar arquivo.", ex);
        }
    }

    public Resource loadAsResource(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            throw new ResourceNotFoundException("Arquivo nao encontrado.");
        }
        Path filePath = resolveSafe(relativePath);
        if (!Files.exists(filePath) || !Files.isReadable(filePath)) {
            throw new ResourceNotFoundException("Arquivo nao encontrado no armazenamento.");
        }
        try {
            return new UrlResource(filePath.toUri());
        } catch (MalformedURLException ex) {
            throw new ResourceNotFoundException("Caminho do arquivo invalido.");
        }
    }

    public String detectContentType(String relativePath) {
        try {
            Path filePath = resolveSafe(relativePath);
            String detected = Files.probeContentType(filePath);
            return detected != null ? detected : "application/octet-stream";
        } catch (IOException ex) {
            return "application/octet-stream";
        }
    }

    public void deleteQuietly(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            return;
        }
        try {
            Path filePath = resolveSafe(relativePath);
            Files.deleteIfExists(filePath);
        } catch (Exception ignored) {
        }
    }

    private Path resolveSafe(String relativePath) {
        Path resolved = this.rootLocation.resolve(relativePath).normalize();
        if (!resolved.startsWith(this.rootLocation)) {
            throw new BusinessException("Caminho de arquivo fora do diretorio permitido.");
        }
        return resolved;
    }

    private String extractExtension(String filename) {
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            return "";
        }
        return filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    public String salvarBytes(byte[] bytes, String subpasta, String nomeOriginal) {
        try {
            Path dir = Path.of("storage", subpasta).toAbsolutePath().normalize();
            Files.createDirectories(dir);
            String nomeArquivo = UUID.randomUUID() + "_" + nomeOriginal;
            Path destino = dir.resolve(nomeArquivo);
            Files.write(destino, bytes);
            return subpasta + "/" + nomeArquivo;
        } catch (IOException e) {
            throw new IllegalStateException("Falha ao salvar arquivo gerado: " + e.getMessage(), e);
        }
    }

    public Resource carregarComoResource(String caminhoRelativo) {
        try {
            Path base = Path.of("storage").toAbsolutePath().normalize();
            Path arquivo = base.resolve(caminhoRelativo).normalize();
            if (!arquivo.startsWith(base) || !Files.exists(arquivo)) {
                throw new IllegalArgumentException("Arquivo não encontrado: " + caminhoRelativo);
            }
            return new UrlResource(arquivo.toUri());
        } catch (MalformedURLException e) {
            throw new IllegalStateException("Caminho de arquivo inválido: " + caminhoRelativo, e);
        }
    }
}
