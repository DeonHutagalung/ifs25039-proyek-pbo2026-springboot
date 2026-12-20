package org.delcom.ifs25039springbootjam.usecase;

import org.delcom.ifs25039springbootjam.domain.entity.Chronotype;
import org.delcom.ifs25039springbootjam.domain.entity.Role;
import org.delcom.ifs25039springbootjam.domain.entity.User;
import org.delcom.ifs25039springbootjam.domain.exception.EntityNotFoundException;
import org.delcom.ifs25039springbootjam.domain.exception.ValidationException;
import org.delcom.ifs25039springbootjam.support.InMemoryUserRepository;
import org.delcom.ifs25039springbootjam.support.StubPasswordHasher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Menguji UserUseCase: list, get, updateProfile (chronotype, target, jam kerja, password), updatePhoto. */
class UserUseCaseTest {

    private InMemoryUserRepository repo;
    private UserUseCase users;
    private User saved;

    @BeforeEach
    void setUp() {
        repo = new InMemoryUserRepository();
        StubPasswordHasher hasher = new StubPasswordHasher();
        users = new UserUseCase(repo, hasher);
        saved = repo.save("user1", hasher.hash("pass1234"), "User Satu", Role.USER);
        repo.save("user2", hasher.hash("pass1234"), "User Dua", Role.USER);
    }

    @Test
    void listAndGetUsers() throws Exception {
        assertThat(users.listUsers()).hasSize(2);
        assertThat(users.getUser(saved.getId()).getUsername()).isEqualTo("user1");

        assertThatThrownBy(() -> users.getUser(0)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> users.getUser(999)).isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void updateProfileAndPhotoValidatesAllFields() throws Exception {
        // Update tanpa mengubah password (null & empty)
        User updated = users.updateProfile(saved.getId(), "  User Baru  ", null, null,
                Chronotype.MORNING, 12_000_000L, 160);
        assertThat(updated.getFullName()).isEqualTo("User Baru");
        assertThat(updated.getChronotype()).isEqualTo(Chronotype.MORNING);
        assertThat(updated.hourlyValue()).isEqualTo(75_000L);

        User updatedEmptyPass = users.updateProfile(saved.getId(), "User Baru 2", "", "",
                Chronotype.NIGHT, null, null);
        assertThat(updatedEmptyPass.getPasswordHash()).isEqualTo("hashed:pass1234");
        assertThat(updatedEmptyPass.getChronotype()).isEqualTo(Chronotype.NIGHT);

        // Update dengan password baru valid
        User withNewPass = users.updateProfile(saved.getId(), "User Baru 3", "baru12345", "baru12345",
                Chronotype.NIGHT, 0L, 744);
        assertThat(withNewPass.getPasswordHash()).isEqualTo("hashed:baru12345");

        // Update foto
        User withPhoto = users.updatePhoto(saved.getId(), "avatars/u1.png");
        assertThat(withPhoto.getPhotoPath()).isEqualTo("avatars/u1.png");

        // Error validasi
        int id = saved.getId();
        assertThatThrownBy(() -> users.updateProfile(id, null, null, null, null, null, null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> users.updateProfile(id, "  ", null, null, null, null, null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> users.updateProfile(id, "Nama", null, null, null, -1L, null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> users.updateProfile(id, "Nama", null, null, null, null, 0))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> users.updateProfile(id, "Nama", null, null, null, null, 745))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> users.updateProfile(id, "Nama", "1234567", "1234567", null, null, null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> users.updateProfile(id, "Nama", "password1", "password2", null, null, null))
                .isInstanceOf(ValidationException.class);
    }
}
