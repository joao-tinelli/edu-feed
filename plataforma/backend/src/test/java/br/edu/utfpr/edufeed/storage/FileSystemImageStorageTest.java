package br.edu.utfpr.edufeed.storage;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FileSystemImageStorageTest {

    @TempDir
    Path tempDir;

    @Test
    void detectsJpegAndPngSignaturesAndRejectsTextBytes() {
        byte[] jpeg = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 1, 2};
        byte[] png = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0, 0};
        byte[] fakeText = "texto disfarçado de jpg".getBytes(StandardCharsets.UTF_8);

        assertThat(ImageSignatureValidator.detectMimeType(jpeg)).contains("image/jpeg");
        assertThat(ImageSignatureValidator.detectMimeType(png)).contains("image/png");
        assertThat(ImageSignatureValidator.detectMimeType(fakeText)).isEmpty();
        assertThat(ImageSignatureValidator.detectMimeType(new byte[]{1, 2})).isEmpty();
    }

    @Test
    void savesLoadsDeletesAndRejectsPathTraversalKeys() {
        FileSystemImageStorage storage = new FileSystemImageStorage(tempDir.toString());
        byte[] payload = "conteudo-binario".getBytes(StandardCharsets.UTF_8);
        String key = ImageSignatureValidator.sha256Hex(payload);

        assertThat(storage.exists(key)).isFalse();
        storage.save(key, payload);
        // Segunda gravação da mesma chave é idempotente
        storage.save(key, payload);
        assertThat(storage.exists(key)).isTrue();
        assertThat(storage.load(key)).isEqualTo(payload);

        storage.delete(key);
        assertThat(storage.exists(key)).isFalse();

        assertThatThrownBy(() -> storage.save("../escape", payload))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
