package org.delcom.ifs25039springbootjam.usecase;

import org.delcom.ifs25039springbootjam.domain.entity.Role;
import org.delcom.ifs25039springbootjam.domain.entity.User;
import org.delcom.ifs25039springbootjam.domain.exception.ValidationException;
import org.delcom.ifs25039springbootjam.support.InMemoryUserRepository;
import org.delcom.ifs25039springbootjam.support.StubPasswordHasher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Menguji AuthUseCase: registrasi (min 8 karakter), login, dan seeding admin. */
class AuthUseCaseTest {

    private AuthUseCase auth;

    @BeforeEach
    void setUp() {
        auth = new AuthUseCase(new InMemoryUserRepository(), new StubPasswordHasher());
    }

    @Test
    void registerLoginAndDuplicateChecks() throws Exception {
        User user = auth.register("  Budi.01 ", "rahasia123", "  Budi Santoso  ");
        assertThat(user.getUsername()).isEqualTo("budi.01");
        assertThat(user.getFullName()).isEqualTo("Budi Santoso");
        assertThat(user.getRole()).isEqualTo(Role.USER);

        User loggedIn = auth.login("BUDI.01", "rahasia123");
        assertThat(loggedIn.getId()).isEqualTo(user.getId());

        assertThatThrownBy(() -> auth.register("budi.01", "rahasia123", "Budi"))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("dipakai");
        assertThatThrownBy(() -> auth.register("x", "rahasia123", "X"))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> auth.register(null, "rahasia123", "X"))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> auth.register("andi", "1234567", "Andi"))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("8");
        assertThatThrownBy(() -> auth.register("andi", null, "Andi"))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> auth.register("andi", "rahasia123", "   "))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> auth.register("andi", "rahasia123", null))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void loginRejectsInvalidCredentialsAndBlankInputs() throws Exception {
        auth.register("citra", "password123", "Citra");

        assertThatThrownBy(() -> auth.login("", "password123")).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> auth.login("citra", "")).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> auth.login("citra", null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> auth.login("tidakada", "password123")).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> auth.login("citra", "salahpass")).isInstanceOf(ValidationException.class);
    }

    @Test
    void ensureRootAdminIsIdempotentAndValidatesInputs() throws Exception {
        assertThatThrownBy(() -> auth.ensureRootAdmin("", "admin1234")).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> auth.ensureRootAdmin("admin", "")).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> auth.ensureRootAdmin("admin", null)).isInstanceOf(ValidationException.class);

        User first = auth.ensureRootAdmin("AdminRoot", "admin-pass-123");
        User second = auth.ensureRootAdmin("adminroot", "admin-pass-123");
        assertThat(first.getRole()).isEqualTo(Role.ADMIN);
        assertThat(second.getId()).isEqualTo(first.getId());
    }
}
