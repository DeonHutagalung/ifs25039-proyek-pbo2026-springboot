package org.delcom.ifs25039springbootjam.config;

import org.delcom.ifs25039springbootjam.adapter.BcryptPasswordHasher;
import org.delcom.ifs25039springbootjam.adapter.ai.OpenAiJamService;
import org.delcom.ifs25039springbootjam.adapter.presenter.JamPresenter;
import org.delcom.ifs25039springbootjam.adapter.repository.JdbcAdaptationStepRepository;
import org.delcom.ifs25039springbootjam.adapter.repository.JdbcTimeEntryRepository;
import org.delcom.ifs25039springbootjam.adapter.repository.JdbcTripRepository;
import org.delcom.ifs25039springbootjam.adapter.repository.JdbcUserRepository;
import org.delcom.ifs25039springbootjam.adapter.repository.SchemaInitializer;
import org.delcom.ifs25039springbootjam.adapter.storage.FileStorage;
import org.delcom.ifs25039springbootjam.domain.PasswordHasher;
import org.delcom.ifs25039springbootjam.domain.entity.User;
import org.delcom.ifs25039springbootjam.domain.repository.IAdaptationStepRepository;
import org.delcom.ifs25039springbootjam.domain.repository.IJamAiService;
import org.delcom.ifs25039springbootjam.domain.repository.ITimeEntryRepository;
import org.delcom.ifs25039springbootjam.domain.repository.ITripRepository;
import org.delcom.ifs25039springbootjam.domain.repository.IUserRepository;
import org.delcom.ifs25039springbootjam.framework.auth.AuthSession;
import org.delcom.ifs25039springbootjam.usecase.AuthUseCase;
import org.delcom.ifs25039springbootjam.usecase.JamAiUseCase;
import org.delcom.ifs25039springbootjam.usecase.TimeToolsUseCase;
import org.delcom.ifs25039springbootjam.usecase.TripUseCase;
import org.delcom.ifs25039springbootjam.usecase.UserUseCase;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import javax.sql.DataSource;
import java.nio.file.Paths;
import java.time.Clock;

/**
 * Composition root aplikasi Jam Saya.
 * Seluruh wiring bean dikelola terpusat di sini (tidak ada new tersebar di view).
 */
@Configuration
public class AppConfig implements WebMvcConfigurer {

    private final String uploadDir;
    private final String sessionSecret;

    public AppConfig(
            @Value("${app.upload-dir}") String uploadDir,
            @Value("${app.session-secret:}") String sessionSecret) {
        this.uploadDir = uploadDir;
        this.sessionSecret = requireNonBlank(sessionSecret, "SESSION_SECRET");
        AuthSession.configureSecret(this.sessionSecret);
    }

    /** Clock standar sistem agar seluruh perhitungan waktu deterministik saat diuji. */
    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }

    @Bean
    public PasswordHasher passwordHasher() {
        return new BcryptPasswordHasher();
    }

    @Bean
    public IUserRepository userRepository(DataSource dataSource) {
        SchemaInitializer.initialize(dataSource);
        return new JdbcUserRepository(dataSource);
    }

    @Bean
    public ITripRepository tripRepository(DataSource dataSource) {
        SchemaInitializer.initialize(dataSource);
        return new JdbcTripRepository(dataSource);
    }

    @Bean
    public IAdaptationStepRepository adaptationStepRepository(DataSource dataSource) {
        SchemaInitializer.initialize(dataSource);
        return new JdbcAdaptationStepRepository(dataSource);
    }

    @Bean
    public ITimeEntryRepository timeEntryRepository(DataSource dataSource) {
        SchemaInitializer.initialize(dataSource);
        return new JdbcTimeEntryRepository(dataSource);
    }

    @Bean
    public IJamAiService jamAiService(
            @Value("${app.openai.endpoint:}") String endpoint,
            @Value("${app.openai.key:}") String key,
            @Value("${app.openai.model:}") String model) {
        return new OpenAiJamService(endpoint, key, model);
    }

    @Bean
    public AuthUseCase authUseCase(IUserRepository userRepository, PasswordHasher passwordHasher) {
        return new AuthUseCase(userRepository, passwordHasher);
    }

    @Bean
    public UserUseCase userUseCase(IUserRepository userRepository, PasswordHasher passwordHasher) {
        return new UserUseCase(userRepository, passwordHasher);
    }

    @Bean
    public TripUseCase tripUseCase(
            ITripRepository tripRepository,
            IAdaptationStepRepository stepRepository,
            IUserRepository userRepository,
            Clock clock) {
        return new TripUseCase(tripRepository, stepRepository, userRepository, clock);
    }

    @Bean
    public JamAiUseCase jamAiUseCase(
            IJamAiService jamAiService,
            ITripRepository tripRepository,
            IAdaptationStepRepository stepRepository,
            Clock clock) {
        return new JamAiUseCase(jamAiService, tripRepository, stepRepository, clock);
    }

    @Bean
    public TimeToolsUseCase timeToolsUseCase(
            ITimeEntryRepository timeEntryRepository,
            IUserRepository userRepository,
            Clock clock) {
        return new TimeToolsUseCase(timeEntryRepository, userRepository, clock);
    }

    @Bean
    public JamPresenter jamPresenter() {
        return new JamPresenter();
    }

    @Bean
    public FileStorage fileStorage() {
        return new FileStorage(uploadDir);
    }

    @Bean
    public ApplicationRunner seedRootAdmin(
            AuthUseCase authUseCase,
            TripUseCase tripUseCase,
            @Value("${app.root-username}") String rootUsername,
            @Value("${app.root-password}") String rootPassword) {
        return args -> {
            User admin = authUseCase.ensureRootAdmin(rootUsername, rootPassword);
            tripUseCase.seedDemoData(admin.getId());
        };
    }

    public String getSessionSecret() {
        return sessionSecret;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = Paths.get(uploadDir).toAbsolutePath().normalize().toUri().toString();
        registry.addResourceHandler("/uploads/**").addResourceLocations(location);
    }

    static String requireNonBlank(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(name + " wajib diisi dan tidak boleh kosong.");
        }
        return value;
    }
}
