package org.delcom.ifs25052proyekpbo2026springboot.config;

import org.delcom.ifs25052proyekpbo2026springboot.adapter.ai.ClaudeVisionWasteClassifier;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.ai.DisabledWasteClassifier;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.ai.OpenAiVisionWasteClassifier;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.security.TokenSigner;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.storage.FileStorage;
import org.delcom.ifs25052proyekpbo2026springboot.domain.port.IWasteClassifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import tools.jackson.databind.ObjectMapper;

import java.nio.file.Path;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AppConfigTest {

    @TempDir
    Path tempDir;

    @Test
    void testsProviderBranchesCookieSecretBranchesAndResourceConfigurer() {
        AppConfig config = new AppConfig();
        ObjectMapper mapper = config.aiObjectMapper();

        IWasteClassifier disabled = config.wasteClassifier(
                config.aiHttpTransport(), mapper, "none",
                "https://delcom.org/api/v1", "", "deepseek-v4-flash",
                "", "claude-haiku-5-5", 25, 700);
        assertInstanceOf(DisabledWasteClassifier.class, disabled);

        IWasteClassifier openAiMissingKey = config.wasteClassifier(
                config.aiHttpTransport(), mapper, "openai",
                "https://delcom.org/api/v1", "   ", "deepseek-v4-flash",
                "", "claude-haiku-5-5", 25, 700);
        assertInstanceOf(DisabledWasteClassifier.class, openAiMissingKey);

        IWasteClassifier openAiMissingEndpoint = config.wasteClassifier(
                config.aiHttpTransport(), mapper, "openai",
                "  ", "sk-openai-test", "deepseek-v4-flash",
                "", "claude-haiku-5-5", 25, 700);
        assertInstanceOf(DisabledWasteClassifier.class, openAiMissingEndpoint);

        IWasteClassifier openAiEnabled = config.wasteClassifier(
                config.aiHttpTransport(), mapper, "openai",
                "https://delcom.org/api/v1", "sk-openai-test", "deepseek-v4-flash",
                "", "claude-haiku-5-5", 25, 700);
        assertInstanceOf(OpenAiVisionWasteClassifier.class, openAiEnabled);

        IWasteClassifier missingKey = config.wasteClassifier(
                config.aiHttpTransport(), mapper, "anthropic",
                "https://delcom.org/api/v1", "", "deepseek-v4-flash",
                "   ", "claude-haiku-5-5", 25, 700);
        assertInstanceOf(DisabledWasteClassifier.class, missingKey);

        IWasteClassifier enabled = config.wasteClassifier(
                config.aiHttpTransport(), mapper, "anthropic",
                "https://delcom.org/api/v1", "", "deepseek-v4-flash",
                "sk-ant-test", "claude-haiku-5-5", 25, 700);
        assertInstanceOf(ClaudeVisionWasteClassifier.class, enabled);

        TokenSigner fixedSigner = config.tokenSigner("0123456789abcdef0123456789abcdef");
        Instant now = Instant.now();
        String token = fixedSigner.sign(1, now.plusSeconds(60));
        assertEquals(1, fixedSigner.verify(token, now).getAsInt());

        TokenSigner randomSigner = config.tokenSigner("pendek");
        String randToken = randomSigner.sign(2, now.plusSeconds(60));
        assertEquals(2, randomSigner.verify(randToken, now).getAsInt());

        FileStorage storage = config.fileStorage(tempDir.toString());
        WebMvcConfigurer configurer = config.uploadResourceConfigurer(storage);
        ResourceHandlerRegistry registry = mock(ResourceHandlerRegistry.class);
        ResourceHandlerRegistration registration = mock(ResourceHandlerRegistration.class);
        when(registry.addResourceHandler("/uploads/**")).thenReturn(registration);
        when(registration.addResourceLocations(anyString())).thenReturn(registration);
        when(registration.setCacheControl(any())).thenReturn(registration);

        configurer.addResourceHandlers(registry);
        verify(registry).addResourceHandler("/uploads/**");
        verify(registration).setCacheControl(any());
        assertTrue(storage.getBaseDir().toString().contains(tempDir.getFileName().toString()));
    }
}
