package br.edu.utfpr.edufeed.storage;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class FileSystemImageStorage implements ImageStorage {

    private static final Pattern SHA256_KEY = Pattern.compile("^[0-9a-f]{64}$");

    private final Path baseDir;

    public FileSystemImageStorage(@Value("${edufeed.storage.image-dir:/data/imagens}") String imageDir) {
        this.baseDir = Path.of(imageDir).toAbsolutePath().normalize();
    }

    @Override
    public void save(String key, byte[] content) {
        Path target = resolveSafe(key);
        if (Files.exists(target)) {
            return;
        }
        try {
            Files.createDirectories(target.getParent());
            Path tmp = target.resolveSibling(target.getFileName() + ".tmp-" + UUID.randomUUID());
            Files.write(tmp, content);
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException ex) {
            // Fallback caso o sistema de arquivos não suporte ATOMIC_MOVE
            try {
                if (!Files.exists(target)) {
                    Files.createDirectories(target.getParent());
                    Files.write(target, content);
                }
            } catch (IOException fallbackEx) {
                throw new UncheckedIOException("Falha ao salvar imagem no armazenamento em disco.", fallbackEx);
            }
        }
    }

    @Override
    public byte[] load(String key) {
        Path target = resolveSafe(key);
        try {
            return Files.readAllBytes(target);
        } catch (IOException ex) {
            throw new UncheckedIOException("Não foi possível carregar a imagem armazenada.", ex);
        }
    }

    @Override
    public void delete(String key) {
        Path target = resolveSafe(key);
        try {
            Files.deleteIfExists(target);
        } catch (IOException ex) {
            throw new UncheckedIOException("Não foi possível excluir a imagem armazenada.", ex);
        }
    }

    @Override
    public boolean exists(String key) {
        return Files.isRegularFile(resolveSafe(key));
    }

    private Path resolveSafe(String key) {
        if (key == null || !SHA256_KEY.matcher(key).matches()) {
            throw new IllegalArgumentException("Chave de imagem inválida (esperado SHA-256 hex de 64 caracteres).");
        }
        Path shardDir = baseDir.resolve(key.substring(0, 2));
        Path target = shardDir.resolve(key).normalize();
        if (!target.startsWith(baseDir)) {
            throw new IllegalArgumentException("Caminho de imagem fora do diretório permitido.");
        }
        return target;
    }
}
