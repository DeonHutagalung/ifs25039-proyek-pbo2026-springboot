package org.delcom.ifs25039springbootjam.config;

import org.delcom.ifs25039springbootjam.adapter.presenter.JamPresenter;
import org.delcom.ifs25039springbootjam.domain.PasswordHasher;
import org.delcom.ifs25039springbootjam.domain.entity.Role;
import org.delcom.ifs25039springbootjam.domain.entity.User;
import org.delcom.ifs25039springbootjam.domain.repository.IAdaptationStepRepository;
import org.delcom.ifs25039springbootjam.domain.repository.IJamAiService;
import org.delcom.ifs25039springbootjam.domain.repository.ITimeEntryRepository;
import org.delcom.ifs25039springbootjam.domain.repository.ITripRepository;
import org.delcom.ifs25039springbootjam.domain.repository.IUserRepository;
import org.delcom.ifs25039springbootjam.usecase.AuthUseCase;
import org.delcom.ifs25039springbootjam.usecase.JamAiUseCase;
import org.delcom.ifs25039springbootjam.usecase.TimeToolsUseCase;
import org.delcom.ifs25039springbootjam.usecase.TripUseCase;
import org.delcom.ifs25039springbootjam.usecase.UserUseCase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;

import javax.sql.DataSource;
import java.nio.file.Path;
import java.time.Clock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Menguji composition root AppConfig tanpa menjalankan server web (H2 in-memory). */
class AppConfigTest {

    @Test
    void wiresAllBeansAndSeedsDemoIdempotently(@TempDir Path dir) throws Exception {
        AppConfig config = new AppConfig(dir.resolve("uploads").toString(), "rahasia-sesi-yang-cukup-panjang");
        DataSource ds = new DriverManagerDataSource(
                "jdbc:h2:mem:appconfig_test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1", "sa", "");

        Clock clock = config.clock();
        PasswordHasher hasher = config.passwordHasher();
        IUserRepository users = config.userRepository(ds);
        ITripRepository trips = config.tripRepository(ds);
        IAdaptationStepRepository steps = config.adaptationStepRepository(ds);
        ITimeEntryRepository timeEntries = config.timeEntryRepository(ds);
        IJamAiService ai = config.jamAiService("http://localhost:1", "k", "m");
        AuthUseCase auth = config.authUseCase(users, hasher);
        UserUseCase userUseCase = config.userUseCase(users, hasher);
        TripUseCase tripUseCase = config.tripUseCase(trips, steps, users, clock);
        JamAiUseCase jamAiUseCase = config.jamAiUseCase(ai, trips, steps, clock);
        TimeToolsUseCase timeToolsUseCase = config.timeToolsUseCase(timeEntries, users, clock);
        JamPresenter presenter = config.jamPresenter();

        assertThat(config.getSessionSecret()).isEqualTo("rahasia-sesi-yang-cukup-panjang");
        assertThat(ai).isNotNull();
        assertThat(userUseCase).isNotNull();
        assertThat(jamAiUseCase).isNotNull();
        assertThat(timeToolsUseCase).isNotNull();
        assertThat(presenter).isNotNull();
        assertThat(config.fileStorage().getRoot()).exists();

        ApplicationRunner runner = config.seedRootAdmin(auth, tripUseCase, "admin", "admin-password-123");
        runner.run(null);
        runner.run(null); // idempoten

        User admin = users.findByUsername("admin").orElseThrow();
        assertThat(admin.getRole()).isEqualTo(Role.ADMIN);
        assertThat(tripUseCase.listTrips(admin.getId())).hasSize(4);

        String uploadPath = dir.toString();
        assertThatThrownBy(() -> new AppConfig(uploadPath, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("SESSION_SECRET");
        assertThatThrownBy(() -> new AppConfig(uploadPath, "   "))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("SESSION_SECRET");
    }

    @Test
    void mapsUploadsResourceHandler(@TempDir Path dir) {
        AppConfig config = new AppConfig(dir.toString(), "rahasia-sesi-yang-cukup-panjang");
        ResourceHandlerRegistry registry = mock(ResourceHandlerRegistry.class);
        ResourceHandlerRegistration registration = mock(ResourceHandlerRegistration.class);
        when(registry.addResourceHandler(anyString())).thenReturn(registration);

        config.addResourceHandlers(registry);

        verify(registry).addResourceHandler("/uploads/**");
        verify(registration).addResourceLocations(dir.toUri().toString());
    }
}
