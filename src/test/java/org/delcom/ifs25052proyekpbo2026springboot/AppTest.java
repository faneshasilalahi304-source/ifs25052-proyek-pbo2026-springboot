package org.delcom.ifs25052proyekpbo2026springboot;

import org.delcom.ifs25052proyekpbo2026springboot.domain.repository.IDictionaryRepository;
import org.delcom.ifs25052proyekpbo2026springboot.domain.repository.IUserRepository;
import org.delcom.ifs25052proyekpbo2026springboot.usecase.AdminStatsUseCase;
import org.delcom.ifs25052proyekpbo2026springboot.usecase.AuthUseCase;
import org.delcom.ifs25052proyekpbo2026springboot.usecase.DictionaryUseCase;
import org.delcom.ifs25052proyekpbo2026springboot.usecase.ScanUseCase;
import org.delcom.ifs25052proyekpbo2026springboot.usecase.UserUseCase;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

@SpringBootTest
@ActiveProfiles("test")
class AppTest {

    @Autowired
    private AuthUseCase authUseCase;

    @Autowired
    private ScanUseCase scanUseCase;

    @Autowired
    private DictionaryUseCase dictionaryUseCase;

    @Autowired
    private UserUseCase userUseCase;

    @Autowired
    private AdminStatsUseCase adminStatsUseCase;

    @Autowired
    private IUserRepository userRepository;

    @Autowired
    private IDictionaryRepository dictionaryRepository;

    @Test
    void contextLoadsAndSeedsRootAdminAndDictionary() {
        assertNotNull(authUseCase);
        assertNotNull(scanUseCase);
        assertNotNull(dictionaryUseCase);
        assertNotNull(userUseCase);
        assertNotNull(adminStatsUseCase);
        assertTrue(userRepository.findByUsername("admin").isPresent());
        assertTrue(dictionaryRepository.count() >= 60);
    }

    @Test
    void mainInvokesSpringApplicationRun() {
        String[] args = new String[]{"--spring.main.web-application-type=none"};
        try (MockedStatic<SpringApplication> mocked = mockStatic(SpringApplication.class)) {
            mocked.when(() -> SpringApplication.run(App.class, args))
                    .thenReturn(mock(ConfigurableApplicationContext.class));

            App.main(args);

            mocked.verify(() -> SpringApplication.run(App.class, args));
        }
    }
}
