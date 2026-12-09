package org.delcom.ifs25052proyekpbo2026springboot.framework.view;

import com.github.mvysny.kaributesting.v10.MockVaadin;
import com.github.mvysny.kaributesting.v10.UploadKt;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.repository.UserRepository;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.image.JavaImageProcessor;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.presenter.ScanPresenter;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.repository.DictionaryRepository;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.repository.DictionarySeed;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.repository.ScanRepository;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.storage.FileStorage;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ImageQuality;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.Role;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanSource;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteSubCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.AiUnavailableException;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.ClassificationResult;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.ClassifiedItem;
import org.delcom.ifs25052proyekpbo2026springboot.domain.port.IWasteClassifier;
import org.delcom.ifs25052proyekpbo2026springboot.framework.auth.AuthSession;
import org.delcom.ifs25052proyekpbo2026springboot.usecase.DictionaryUseCase;
import org.delcom.ifs25052proyekpbo2026springboot.usecase.ScanUseCase;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import static com.github.mvysny.kaributesting.v10.LocatorJ._click;
import static com.github.mvysny.kaributesting.v10.LocatorJ._get;
import static com.github.mvysny.kaributesting.v10.LocatorJ._setValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScanViewTest {

    @TempDir
    Path tempDir;

    private AtomicReference<Supplier<ClassificationResult>> aiBehavior;
    private ScanRepository scanRepository;
    private ScanUseCase scanUseCase;
    private byte[] validJpegBytes;

    @BeforeEach
    void setUp() throws Exception {
        Clock clock = Clock.fixed(Instant.parse("2026-12-09T03:00:00Z"), ZoneId.of("Asia/Jakarta"));
        DictionaryRepository dictRepo = new DictionaryRepository();
        DictionarySeed.seedIfEmpty(dictRepo, clock);
        DictionaryUseCase dictUseCase = new DictionaryUseCase(dictRepo, clock);

        aiBehavior = new AtomicReference<>(() -> new ClassificationResult(
                true,
                ImageQuality.OK,
                List.of(
                        new ClassifiedItem("Baterai AA", WasteCategory.B3, WasteSubCategory.BATERAI, 0.45, "Mengandung logam berat"),
                        new ClassifiedItem("Botol PET", WasteCategory.ANORGANIK, WasteSubCategory.PLASTIK, 0.91, "Plastik jernih")
                ),
                ScanSource.AI_VISION
        ));
        IWasteClassifier fakeAi = req -> aiBehavior.get().get();
        scanRepository = new ScanRepository();
        scanUseCase = new ScanUseCase(
                scanRepository, dictUseCase, fakeAi,
                new JavaImageProcessor(), new FileStorage(tempDir.toString()), clock, 2);

        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "jpg", out);
        validJpegBytes = out.toByteArray();

        UserRepository userRepo = new UserRepository();
        ScanPresenter presenter = new ScanPresenter();
        JavaImageProcessor imgProc = new JavaImageProcessor();
        KaribuTestSupport.setup(type -> {
            if (type == MainLayout.class) return new MainLayout(userRepo);
            if (type == LoginView.class) return new LoginView(new org.delcom.ifs25052proyekpbo2026springboot.usecase.AuthUseCase(userRepo), userRepo);
            if (type == ScanView.class) return new ScanView(scanUseCase, dictUseCase, imgProc, presenter, 2);
            return null;
        });
        AuthSession.login(new User(1, "dimas", "hash", "Dimas", Role.USER, null));
        UI.getCurrent().navigate(ScanView.class);
    }

    @AfterEach
    void tearDown() {
        AuthSession.logout();
        MockVaadin.tearDown();
    }

    @Test
    void handlesTextScanFeedbackFallbackManualAndPhotoStates() throws Exception {
        // 1. Text scan via kamus + feedback
        _click(_get(Button.class, s -> s.withText("Ketik nama benda")));
        _setValue(_get(TextField.class, s -> s.withId("scan-text-field")), "botol plastik");
        _click(_get(Button.class, s -> s.withId("scan-text-submit")));

        Div resultBox = _get(Div.class, s -> s.withId("scan-result"));
        assertTrue(resultBox.isVisible());
        _click(_get(Button.class, s -> s.withId("feedback-correct")));
        assertEquals(1, scanRepository.findByUserId(1).size());

        // 2. AI unavailable fallback -> manual wizard
        aiBehavior.set(() -> { throw new AiUnavailableException("AI sedang tidak tersedia."); });
        _setValue(_get(TextField.class, s -> s.withId("scan-text-field")), "benda misterius xyz");
        _click(_get(Button.class, s -> s.withId("scan-text-submit")));
        _click(_get(Button.class, s -> s.withText("Pilih manual")));
        _setValue(_get(TextField.class, s -> s.withLabel("Nama benda sampah")), "Bungkus sachet");
        _click(_get(Button.class, s -> s.withText("Simpan Pilihan Manual")));
        assertEquals(2, scanRepository.findByUserId(1).size());

        // 3. Upload foto -> low-confidence B3 caution + multi-item
        aiBehavior.set(() -> new ClassificationResult(
                true, ImageQuality.OK,
                List.of(
                        new ClassifiedItem("Baterai AA", WasteCategory.B3, WasteSubCategory.BATERAI, 0.45, "Baterai bekas"),
                        new ClassifiedItem("Botol PET", WasteCategory.ANORGANIK, WasteSubCategory.PLASTIK, 0.91, "PET")
                ),
                ScanSource.AI_VISION));
        _click(_get(Button.class, s -> s.withText("Pindai Lagi")));
        UploadKt._upload(_get(Upload.class), "foto.jpg", "image/jpeg", validJpegBytes);
        _click(_get(Button.class, s -> s.withId("scan-submit")));
        waitForAsyncUi();
        assertTrue(resultBox.getElement().getTextRecursively().contains("Ditemukan 2 benda"));
        assertTrue(resultBox.getElement().getTextRecursively().contains("Perlu kehati-hatian"));

        // 4. NOT_WASTE photo
        aiBehavior.set(() -> new ClassificationResult(false, ImageQuality.DARK, List.of(), ScanSource.AI_VISION));
        _click(_get(Button.class, s -> s.withText("Pindai Lagi")));
        UploadKt._upload(_get(Upload.class), "gelap.jpg", "image/jpeg", validJpegBytes);
        _click(_get(Button.class, s -> s.withId("scan-submit")));
        waitForAsyncUi();
        assertTrue(resultBox.getElement().getTextRecursively().contains("terlalu gelap"));

        // 5. Quota exceeded (limit = 2, already used 2 AI_VISION calls)
        _click(_get(Button.class, s -> s.withText("Coba foto lain")));
        UploadKt._upload(_get(Upload.class), "ketiga.jpg", "image/jpeg", validJpegBytes);
        _click(_get(Button.class, s -> s.withId("scan-submit")));
        waitForAsyncUi();
    }

    private static void waitForAsyncUi() throws InterruptedException {
        for (int i = 0; i < 20; i++) {
            MockVaadin.clientRoundtrip();
            Thread.sleep(25);
        }
    }
}
