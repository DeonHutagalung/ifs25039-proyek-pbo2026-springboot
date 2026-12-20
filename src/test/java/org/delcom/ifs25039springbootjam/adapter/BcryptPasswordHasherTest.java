package org.delcom.ifs25039springbootjam.adapter;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Menguji implementasi BCrypt sungguhan (salted hash & matches). */
class BcryptPasswordHasherTest {

    @Test
    void hashesWithUniqueSaltAndVerifiesPassword() {
        BcryptPasswordHasher hasher = new BcryptPasswordHasher();

        String hash1 = hasher.hash("rahasia123");
        String hash2 = hasher.hash("rahasia123");

        assertThat(hash1).startsWith("$2");
        assertThat(hash1).isNotEqualTo(hash2);
        assertThat(hasher.matches("rahasia123", hash1)).isTrue();
        assertThat(hasher.matches("rahasia123", hash2)).isTrue();
        assertThat(hasher.matches("salah123", hash1)).isFalse();
        assertThat(hasher.matches(null, hash1)).isFalse();
        assertThat(hasher.matches("rahasia123", null)).isFalse();
        assertThat(hasher.matches("rahasia123", "   ")).isFalse();
    }
}
