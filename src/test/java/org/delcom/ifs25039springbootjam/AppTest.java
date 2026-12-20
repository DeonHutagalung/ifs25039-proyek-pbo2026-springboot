package org.delcom.ifs25039springbootjam;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Menguji pemuatan .env (DotEnv) yang dipanggil sebelum SpringApplication.run. */
class AppTest {

    @Test
    void parseLine() {
        assertThat(DotEnv.parseLine("A=1")).hasValueSatisfying(e -> {
            assertThat(e.getKey()).isEqualTo("A");
            assertThat(e.getValue()).isEqualTo("1");
        });
        assertThat(DotEnv.parseLine("AA=10")).hasValueSatisfying(e ->
                assertThat(e.getValue()).isEqualTo("10"));
        assertThat(DotEnv.parseLine("  B = \"dua kata\"  ").orElseThrow().getValue()).isEqualTo("dua kata");
        assertThat(DotEnv.parseLine("C='x'").orElseThrow().getValue()).isEqualTo("x");
        assertThat(DotEnv.parseLine("D=a=b").orElseThrow().getValue()).isEqualTo("a=b");
        assertThat(DotEnv.parseLine("E=\"").orElseThrow().getValue()).isEqualTo("\"");
        assertThat(DotEnv.parseLine("F=")).isPresent();
        assertThat(DotEnv.parseLine("G=\"abc").orElseThrow().getValue()).isEqualTo("\"abc");
        assertThat(DotEnv.parseLine("H='abc").orElseThrow().getValue()).isEqualTo("'abc");
        assertThat(DotEnv.parseLine("# komentar")).isEmpty();
        assertThat(DotEnv.parseLine("   ")).isEmpty();
        assertThat(DotEnv.parseLine("tanpa-sama-dengan")).isEmpty();
        assertThat(DotEnv.parseLine("=nilai")).isEmpty();
        assertThat(DotEnv.parseLine(null)).isEmpty();
    }

    @Test
    void loadSetsSystemPropertiesWithoutOverridingExisting(@TempDir Path dir) throws Exception {
        Path env = dir.resolve(".env");
        Files.writeString(env, "JAM_TEST_NEW=nilai-baru\nJAM_TEST_OLD=dari-file\nPATH=diabaikan\n# x\nJAM_TEST_EMPTY=\n");
        System.setProperty("JAM_TEST_OLD", "sudah-ada");
        try {
            DotEnv.load(env);
            assertThat(System.getProperty("JAM_TEST_NEW")).isEqualTo("nilai-baru");
            assertThat(System.getProperty("JAM_TEST_OLD")).isEqualTo("sudah-ada");
            assertThat(System.getProperty("JAM_TEST_EMPTY")).isEmpty();
            DotEnv.load(dir.resolve("tidak-ada.env"));
            DotEnv.load();
        } finally {
            System.clearProperty("JAM_TEST_NEW");
            System.clearProperty("JAM_TEST_OLD");
            System.clearProperty("JAM_TEST_EMPTY");
        }
    }

    @Test
    void loadSkipsDirectoryAndWrapsIoErrors(@TempDir Path dir) throws Exception {
        Path directoryNamedEnv = Files.createDirectory(dir.resolve("dir.env"));
        DotEnv.load(directoryNamedEnv);
        assertThat(Files.isDirectory(directoryNamedEnv)).isTrue();

        Path invalidUtf8 = dir.resolve("broken.env");
        Files.write(invalidUtf8, new byte[]{(byte) 0xFF, (byte) 0xFE, (byte) 0x80});
        assertThatThrownBy(() -> DotEnv.load(invalidUtf8))
                .isInstanceOf(UncheckedIOException.class);
    }
}
