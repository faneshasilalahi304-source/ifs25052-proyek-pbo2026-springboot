package org.delcom.ifs25052proyekpbo2026springboot.framework.view;

import com.vaadin.flow.component.details.Details;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.ListItem;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.html.UnorderedList;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.DictionaryEntry;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.DisposalGuide;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.DisposalGuides;
import org.delcom.ifs25052proyekpbo2026springboot.domain.repository.IUserRepository;
import org.delcom.ifs25052proyekpbo2026springboot.framework.auth.AuthSession;
import org.delcom.ifs25052proyekpbo2026springboot.framework.view.component.CategoryBadge;
import org.delcom.ifs25052proyekpbo2026springboot.usecase.DictionaryUseCase;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Panduan Pilah Sampah publik ({@code /guide}), dapat diakses tanpa login
 * dengan orientasi cepat 4 kategori, langkah pembuangan aman, dan FAQ.
 */
@Route("guide")
@PageTitle("Panduan Pilah Sampah - PilahPintar")
public class GuideView extends Div {

    public GuideView(DictionaryUseCase dictionaryUseCase, IUserRepository userRepository) {
        // Header publik berada di luar landmark main agar sesuai hierarki aksesibilitas
        Div header = new Div();
        header.addClassName("pp-public-header");
        header.getElement().setAttribute("role", "banner");

        Div headerInner = new Div();
        headerInner.addClassName("pp-public-header-inner");

        Div brand = new Div(ViewHelpers.brandLogoOnDark(), new Span("PilahPintar"));
        brand.addClassName("pp-brand-link");

        boolean loggedIn = AuthSession.resolveUser(userRepository).isPresent();
        RouterLink actionLink = loggedIn
                ? new RouterLink("Ke Beranda", DashboardView.class)
                : new RouterLink("Masuk untuk memindai", LoginView.class);
        actionLink.addClassName("pp-public-login-link");

        headerInner.add(brand, actionLink);
        header.add(headerInner);
        add(header);

        Div main = new Div();
        ViewHelpers.configureMainRegion(main, "Panduan Pilah Sampah");
        main.addClassName("pp-page");

        Div hero = PageCard.create();
        H1 h1 = new H1("Panduan Pilah Sampah Rumah Tangga");
        h1.addClassName("pp-h1");
        Paragraph heroDesc = new Paragraph(
                "Kenali empat kategori utama sampah di Indonesia: Organik, Anorganik, B3, dan Residu agar daur ulang tetap bersih dan sampah berbahaya tertangani dengan aman.");
        heroDesc.addClassName("pp-muted");
        Paragraph localNote = new Paragraph(DisposalGuides.localRuleNote());
        localNote.addClassName("pp-small");
        hero.add(h1, heroDesc, localNote);
        main.add(hero);

        Div grid = new Div();
        grid.addClassName("pp-guide-grid");
        for (WasteCategory category : WasteCategory.values()) {
            grid.add(buildCategorySection(category, dictionaryUseCase));
        }
        main.add(grid);

        Div faqCard = PageCard.create();
        H2 faqHeading = new H2("Pertanyaan Umum Pemilahan");
        faqHeading.addClassName("pp-h2");
        faqCard.add(faqHeading);

        faqCard.add(
                buildFaq("Bungkus kopi sachet atau karton minuman masuk ke kategori mana?",
                        "Kemasan multilapis (komposit) seperti sachet kopi atau karton berlapis aluminium termasuk kategori Anorganik sub-kategori Kemasan Komposit. Kosongkan dan bilas jika ingin disetor ke bank sampah mitra pengolah sachet; bila daerahmu belum memiliki pengelolanya, masukkan ke wadah Residu."),
                buildFaq("Bagaimana cara membuang baterai bekas dan lampu neon dengan aman?",
                        "Keduanya termasuk sampah B3 (Bahan Berbahaya dan Beracun). Tutup kedua kutub baterai dengan selotip agar tidak korsleting, dan bungkus lampu neon dengan kardus agar tidak pecah. Jangan pernah membuangnya ke tempat sampah rumah tangga biasa; serahkan ke drop box e-waste atau titik pengumpulan B3 setempat."),
                buildFaq("Apakah botol plastik atau stoples makanan perlu dicuci sebelum didaur ulang?",
                        "Cukup kosongkan isinya dan bilas singkat dengan air bekas cucian piring lalu keringkan. Sisa minyak dan kuah yang menempel dapat mencemari tumpukan kertas dan plastik daur ulang lainnya."),
                buildFaq("Mengapa warna tempat sampah di daerah atau gedung tertentu bisa berbeda?",
                        "Warna tempat sampah standar (hijau untuk organik, kuning untuk anorganik, merah untuk B3, abu-abu untuk residu) dapat disesuaikan oleh pemerintah daerah atau pengelola kawasan. Selalu perhatikan label tulisan di wadah dan ikuti aturan pengelola sampah setempat.")
        );

        main.add(faqCard);
        add(main);
    }

    private static Div buildCategorySection(WasteCategory category, DictionaryUseCase dictionaryUseCase) {
        DisposalGuide guide = DisposalGuides.forCategory(category);
        Div card = PageCard.create();

        Div titleRow = new Div();
        titleRow.addClassName("pp-row-wrap");
        Div swatch = new Div();
        swatch.addClassName("pp-guide-swatch");
        swatch.getStyle().set("background", ViewHelpers.binColorHex(category));
        swatch.getElement().setAttribute("aria-hidden", "true");

        H2 catTitle = new H2(category.getLabel());
        catTitle.addClassName("pp-h2");
        titleRow.add(swatch, new CategoryBadge(category), catTitle);

        Paragraph binLabel = new Paragraph("Warna tempat sampah default: " + guide.binColorName());
        binLabel.addClassName("pp-small");

        Paragraph desc = new Paragraph(category.getDescription());
        desc.addClassName("pp-muted");

        List<DictionaryEntry> samples = dictionaryUseCase.search("", category, 5);
        String sampleText = samples.stream()
                .map(DictionaryEntry::getName)
                .collect(Collectors.joining(", "));
        Paragraph samplePara = new Paragraph("Contoh benda: " + (sampleText.isEmpty() ? "-" : sampleText));
        samplePara.addClassName("pp-small");

        card.add(titleRow, binLabel, desc, samplePara);

        if (!guide.warnings().isEmpty()) {
            Div warn = new Div();
            warn.addClassName("pp-warning-callout");
            H3 warnHeading = new H3("Peringatan Keselamatan");
            warnHeading.addClassName("pp-h3");
            UnorderedList warnList = new UnorderedList();
            guide.warnings().forEach(w -> warnList.add(new ListItem(w)));
            warn.add(warnHeading, warnList);
            card.add(warn);
        }

        H3 prepTitle = new H3("Persiapan dan Pembuangan");
        prepTitle.addClassName("pp-h3");
        UnorderedList steps = new UnorderedList();
        guide.preparationSteps().forEach(s -> steps.add(new ListItem(s)));
        guide.disposalSteps().forEach(s -> steps.add(new ListItem(s)));

        Paragraph drop = new Paragraph("Tujuan pembuangan: " + guide.dropOffHint());
        drop.addClassName("pp-small");
        card.add(prepTitle, steps, drop);
        return card;
    }

    private static Details buildFaq(String question, String answer) {
        Paragraph body = new Paragraph(answer);
        body.addClassName("pp-muted");
        Details details = new Details(question, body);
        details.setOpened(false);
        return details;
    }
}
