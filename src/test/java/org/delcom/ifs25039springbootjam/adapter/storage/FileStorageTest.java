package org.delcom.ifs25039springbootjam.adapter.storage;

import org.delcom.ifs25039springbootjam.domain.exception.DomainException;
import org.delcom.ifs25039springbootjam.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Menguji FileStorage: validasi ukuran/ekstensi, simpan, hapus, dan keamanan path traversal. */
class FileStorageTest {

    @Test
    void storesValidatesAndDeletesFiles(@TempDir Path dir) throws Exception {
        Path uploadRoot = dir.resolve("uploads");
        FileStorage storage = new FileStorage(uploadRoot.toString());
        assertThat(storage.getRoot()).isEqualTo(uploadRoot.toAbsolutePath().normalize());

        String stored = storage.store("foto.PNG", new byte[]{1, 2, 3});
        assertThat(stored).endsWith(".png");
        assertThat(FileStorage.urlOf(stored)).isEqualTo("/uploads/" + stored);
        assertThat(Files.exists(storage.getRoot().resolve(stored))).isTrue();

        storage.delete(stored);
        assertThat(Files.exists(storage.getRoot().resolve(stored))).isFalse();

        // Kasus aman/diabaikan pada delete
        storage.delete(null);
        storage.delete("   ");
        storage.delete("../outside.png");

        // Direktori tidak kosong memicu IOException yang diabaikan pada delete
        Path nonEmptyDir = Files.createDirectory(storage.getRoot().resolve("folder-isi"));
        Files.writeString(nonEmptyDir.resolve("a.txt"), "isi");
        storage.delete("folder-isi");

        // Validasi store gagal
        assertThatThrownBy(() -> storage.store("a.png", null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> storage.store("a.png", new byte[0])).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> storage.store("a.png", new byte[(int) FileStorage.MAX_BYTES + 1]))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> storage.store(null, new byte[]{1})).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> storage.store("tanpaekstensi", new byte[]{1})).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> storage.store("virus.exe", new byte[]{1})).isInstanceOf(ValidationException.class);

        // IO error saat root tidak bisa ditulis (dihapus terlebih dahulu)
        Path missingRoot = dir.resolve("hilang");
        FileStorage tempStorage = new FileStorage(missingRoot.toString());
        Files.delete(missingRoot);
        assertThatThrownBy(() -> tempStorage.store("ok.jpg", new byte[]{1}))
                .isInstanceOf(DomainException.class);
    }

    @Test
    void constructorThrowsIfRootPathIsFile(@TempDir Path dir) throws Exception {
        Path file = Files.writeString(dir.resolve("bukan-dir"), "x");
        String path = file.toString();
        assertThatThrownBy(() -> new FileStorage(path))
                .isInstanceOf(IllegalStateException.class);
    }
}
