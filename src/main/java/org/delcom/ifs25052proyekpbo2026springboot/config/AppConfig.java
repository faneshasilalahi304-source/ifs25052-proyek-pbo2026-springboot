package org.delcom.ifs25052proyekpbo2026springboot.config;

import org.delcom.ifs25052proyekpbo2026springboot.adapter.ai.AiHttpTransport;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.ai.ClaudeVisionWasteClassifier;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.ai.DisabledWasteClassifier;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.ai.JdkAiHttpTransport;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.ai.OpenAiVisionWasteClassifier;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.image.JavaImageProcessor;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.presenter.ScanPresenter;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.repository.DictionarySeed;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.repository.JdbcDictionaryRepository;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.repository.JdbcScanRepository;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.repository.JdbcUserRepository;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.repository.SchemaInitializer;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.security.TokenSigner;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.storage.FileStorage;
import org.delcom.ifs25052proyekpbo2026springboot.domain.port.IImageProcessor;
import org.delcom.ifs25052proyekpbo2026springboot.domain.port.IImageStore;
import org.delcom.ifs25052proyekpbo2026springboot.domain.port.IWasteClassifier;
import org.delcom.ifs25052proyekpbo2026springboot.domain.repository.IDictionaryRepository;
import org.delcom.ifs25052proyekpbo2026springboot.domain.repository.IScanRepository;
import org.delcom.ifs25052proyekpbo2026springboot.domain.repository.IUserRepository;
import org.delcom.ifs25052proyekpbo2026springboot.usecase.AdminStatsUseCase;
import org.delcom.ifs25052proyekpbo2026springboot.usecase.AuthUseCase;
import org.delcom.ifs25052proyekpbo2026springboot.usecase.DictionaryUseCase;
import org.delcom.ifs25052proyekpbo2026springboot.usecase.ScanUseCase;
import org.delcom.ifs25052proyekpbo2026springboot.usecase.UserUseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import tools.jackson.databind.ObjectMapper;

import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.ZoneId;
import java.util.concurrent.TimeUnit;

/**
 * Composition root aplikasi PilahPintar.
 */
@Configuration
public class AppConfig {

    private static final Logger log = LoggerFactory.getLogger(AppConfig.class);

    @Bean
    public Clock clock() {
        return Clock.system(ZoneId.of("Asia/Jakarta"));
    }

    @Bean
    public IUserRepository userRepository(DataSource dataSource) {
        SchemaInitializer.initialize(dataSource);
        return new JdbcUserRepository(dataSource);
    }

    @Bean
    public IScanRepository scanRepository(DataSource dataSource) {
        return new JdbcScanRepository(dataSource);
    }

    @Bean
    public IDictionaryRepository dictionaryRepository(DataSource dataSource) {
        return new JdbcDictionaryRepository(dataSource);
    }

    @Bean
    public IImageProcessor imageProcessor() {
        return new JavaImageProcessor();
    }

    @Bean
    public FileStorage fileStorage(@Value("${app.upload-dir:uploads}") String uploadDir) {
        return new FileStorage(uploadDir);
    }

    @Bean
    public TokenSigner tokenSigner(@Value("${app.cookie-secret:}") String cookieSecret) {
        byte[] keyBytes = cookieSecret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length >= 32) {
            return new TokenSigner(keyBytes);
        }
        log.warn("APP_COOKIE_SECRET kosong atau kurang dari 32 byte; menggunakan secret acak per proses (khusus pengembangan).");
        byte[] random = new byte[32];
        new SecureRandom().nextBytes(random);
        return new TokenSigner(random);
    }

    @Bean
    public ObjectMapper aiObjectMapper() {
        return new ObjectMapper();
    }

    @Bean
    public AiHttpTransport aiHttpTransport() {
        return new JdkAiHttpTransport();
    }

    @Bean
    public IWasteClassifier wasteClassifier(
            AiHttpTransport transport,
            ObjectMapper aiObjectMapper,
            @Value("${app.ai.provider:openai}") String provider,
            @Value("${app.ai.openai-endpoint:https://delcom.org/api/v1}") String openaiEndpoint,
            @Value("${app.ai.openai-key:}") String openaiKey,
            @Value("${app.ai.openai-model:deepseek-v4-flash}") String openaiModel,
            @Value("${app.ai.api-key:}") String anthropicApiKey,
            @Value("${app.ai.model:claude-haiku-5-5}") String anthropicModel,
            @Value("${app.ai.timeout-seconds:25}") long timeoutSeconds,
            @Value("${app.ai.max-tokens:700}") int maxTokens
    ) {
        if ("openai".equalsIgnoreCase(provider)) {
            if (!openaiKey.isBlank() && !openaiEndpoint.isBlank()) {
                return new OpenAiVisionWasteClassifier(
                        transport, aiObjectMapper, openaiEndpoint.trim(), openaiKey.trim(),
                        openaiModel.trim(), Duration.ofSeconds(timeoutSeconds), maxTokens);
            }
            log.warn("OPENAI_KEY atau OPENAI_ENDPOINT kosong; AI dinonaktifkan.");
        } else if ("anthropic".equalsIgnoreCase(provider)) {
            if (!anthropicApiKey.isBlank()) {
                return new ClaudeVisionWasteClassifier(
                        transport, aiObjectMapper, anthropicApiKey.trim(), anthropicModel,
                        Duration.ofSeconds(timeoutSeconds), maxTokens);
            }
            log.warn("AI_PROVIDER=anthropic tetapi ANTHROPIC_API_KEY kosong; AI dinonaktifkan.");
        }
        return new DisabledWasteClassifier();
    }

    @Bean
    public AuthUseCase authUseCase(IUserRepository userRepository) {
        return new AuthUseCase(userRepository);
    }

    @Bean
    public DictionaryUseCase dictionaryUseCase(IDictionaryRepository dictionaryRepository, Clock clock) {
        return new DictionaryUseCase(dictionaryRepository, clock);
    }

    @Bean
    public ScanUseCase scanUseCase(
            IScanRepository scanRepository,
            DictionaryUseCase dictionaryUseCase,
            IWasteClassifier wasteClassifier,
            IImageProcessor imageProcessor,
            IImageStore imageStore,
            Clock clock,
            @Value("${app.ai.daily-limit:20}") int dailyLimit
    ) {
        return new ScanUseCase(scanRepository, dictionaryUseCase, wasteClassifier,
                imageProcessor, imageStore, clock, dailyLimit);
    }

    @Bean
    public UserUseCase userUseCase(
            IUserRepository userRepository,
            IScanRepository scanRepository,
            IImageProcessor imageProcessor,
            IImageStore imageStore
    ) {
        return new UserUseCase(userRepository, scanRepository, imageProcessor, imageStore);
    }

    @Bean
    public AdminStatsUseCase adminStatsUseCase(IUserRepository userRepository, IScanRepository scanRepository) {
        return new AdminStatsUseCase(userRepository, scanRepository);
    }

    @Bean
    public ScanPresenter scanPresenter() {
        return new ScanPresenter();
    }

    @Bean
    public SecurityHeadersFilter securityHeadersFilter() {
        return new SecurityHeadersFilter();
    }

    @Bean
    public ApplicationRunner seedInitialData(
            AuthUseCase authUseCase,
            IDictionaryRepository dictionaryRepository,
            Clock clock,
            @Value("${app.root-username:admin}") String rootUsername,
            @Value("${app.root-password:admin}") String rootPassword
    ) {
        return args -> {
            authUseCase.ensureRootAdmin(rootUsername, rootPassword);
            DictionarySeed.seedIfEmpty(dictionaryRepository, clock);
        };
    }

    @Bean
    public WebMvcConfigurer uploadResourceConfigurer(FileStorage fileStorage) {
        return new WebMvcConfigurer() {
            @Override
            public void addResourceHandlers(ResourceHandlerRegistry registry) {
                String location = fileStorage.getBaseDir().toUri().toString();
                registry.addResourceHandler("/uploads/**")
                        .addResourceLocations(location)
                        .setCacheControl(CacheControl.maxAge(365, TimeUnit.DAYS).cachePublic().immutable());
            }
        };
    }
}
