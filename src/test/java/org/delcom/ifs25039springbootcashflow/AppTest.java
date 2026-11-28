package org.delcom.ifs25039springbootcashflow;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/** Menguji pemuatan .env (DotEnv) yang dipanggil sebelum SpringApplication.run. */
class AppTest {

    @Test
    void parseLine() {
        assertThat(DotEnv.parseLine("A=1")).hasValueSatisfying(e -> {
            assertThat(e.getKey()).isEqualTo("A");
            assertThat(e.getValue()).isEqualTo("1");
        });
        assertThat(DotEnv.parseLine("  B = \"dua kata\"  ").orElseThrow().getValue()).isEqualTo("dua kata");
        assertThat(DotEnv.parseLine("C='x'").orElseThrow().getValue()).isEqualTo("x");
        assertThat(DotEnv.parseLine("D=a=b").orElseThrow().getValue()).isEqualTo("a=b");
        assertThat(DotEnv.parseLine("E=\"").orElseThrow().getValue()).isEqualTo("\"");
        assertThat(DotEnv.parseLine("F=")).isPresent();
        assertThat(DotEnv.parseLine("# komentar")).isEmpty();
        assertThat(DotEnv.parseLine("   ")).isEmpty();
        assertThat(DotEnv.parseLine("tanpa-sama-dengan")).isEmpty();
        assertThat(DotEnv.parseLine("=nilai")).isEmpty();
        assertThat(DotEnv.parseLine(null)).isEmpty();
    }

    @Test
    void loadSetsSystemPropertiesWithoutOverridingExisting(@TempDir Path dir) throws Exception {
        Path env = dir.resolve(".env");
        Files.writeString(env, "CF_TEST_NEW=nilai-baru\nCF_TEST_OLD=dari-file\n# x\nCF_TEST_EMPTY=\n");
        System.setProperty("CF_TEST_OLD", "sudah-ada");
        try {
            DotEnv.load(env);
            assertThat(System.getProperty("CF_TEST_NEW")).isEqualTo("nilai-baru");
            assertThat(System.getProperty("CF_TEST_OLD")).isEqualTo("sudah-ada");
            assertThat(System.getProperty("CF_TEST_EMPTY")).isEmpty();
            DotEnv.load(dir.resolve("tidak-ada.env")); // file tidak ada: diabaikan
            DotEnv.load(); // .env default (bila ada di cwd) tidak boleh melempar
        } finally {
            System.clearProperty("CF_TEST_NEW");
            System.clearProperty("CF_TEST_OLD");
            System.clearProperty("CF_TEST_EMPTY");
        }
    }

    @Test
    void loadWrapsIoErrors(@TempDir Path dir) throws Exception {
        Path directoryNamedEnv = Files.createDirectory(dir.resolve("dir.env"));
        // direktori bukan file reguler -> dilewati tanpa error
        DotEnv.load(directoryNamedEnv);
        assertThat(Files.isDirectory(directoryNamedEnv)).isTrue();
    }
}
