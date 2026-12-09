package org.delcom.ifs25052proyekpbo2026springboot.domain.model;

import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteSubCategory;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Basis pengetahuan terkurasi untuk panduan pemilahan dan pembuangan sampah di Indonesia.
 * Sumber rujukan umum: panduan pemilahan sampah rumah tangga Kementerian LHK RI dan praktik
 * bank sampah di Indonesia (warna wadah default: Organik hijau, Anorganik kuning, B3 merah,
 * Residu abu-abu; ikuti aturan pengelola sampah setempat apabila berbeda).
 */
public final class DisposalGuides {

    private static final String LOCAL_RULE_NOTE = "Catatan: warna tempat sampah dan titik pengumpulan dapat berbeda antar daerah; ikuti aturan pengelola sampah setempat.";

    private static final Map<WasteCategory, DisposalGuide> CATEGORY_GUIDES = buildCategoryGuides();
    private static final Map<WasteSubCategory, DisposalGuide> SUBCATEGORY_GUIDES = buildSubCategoryGuides();

    private DisposalGuides() {
    }

    public static DisposalGuide forItem(WasteCategory category, WasteSubCategory subCategory) {
        if (subCategory != null) {
            return SUBCATEGORY_GUIDES.get(subCategory);
        }
        return CATEGORY_GUIDES.get(category);
    }

    public static DisposalGuide forCategory(WasteCategory category) {
        return CATEGORY_GUIDES.get(category);
    }

    public static DisposalGuide forSubCategory(WasteSubCategory subCategory) {
        return SUBCATEGORY_GUIDES.get(subCategory);
    }

    public static String localRuleNote() {
        return LOCAL_RULE_NOTE;
    }

    private static Map<WasteCategory, DisposalGuide> buildCategoryGuides() {
        Map<WasteCategory, DisposalGuide> map = new EnumMap<>(WasteCategory.class);
        map.put(WasteCategory.ORGANIK, new DisposalGuide(
                "Hijau (Organik)",
                List.of("Pisahkan dari plastik, karet, atau tusuk sate.", "Tiriskan cairan berlebih agar tidak berbau."),
                List.of("Masukkan ke tempat sampah organik atau komposter rumah tangga.", "Tutup rapat wadah untuk mencegah lalat dan bau."),
                List.of(),
                "Komposter rumah tangga, lubang biopori, atau pengangkutan sampah organik setempat."
        ));
        map.put(WasteCategory.ANORGANIK, new DisposalGuide(
                "Kuning (Anorganik)",
                List.of("Kosongkan isi dan bilas bila terkena sisa makanan atau minuman.", "Keringkan sejenak lalu pipihkan atau lipat untuk menghemat ruang."),
                List.of("Masukkan ke tempat sampah anorganik dalam keadaan bersih dan kering.", "Pisahkan benda tajam atau mudah pecah dalam wadah tertutup."),
                List.of(),
                "Bank sampah terdekat, pelapak daur ulang, atau drop-off daur ulang setempat."
        ));
        map.put(WasteCategory.B3, new DisposalGuide(
                "Merah (B3)",
                List.of("Jangan dibongkar, dibakar, atau dihancurkan secara manual.", "Simpan di wadah terpisah yang tertutup dan aman dari jangkauan anak."),
                List.of("Serahkan ke titik pengumpulan sampah B3 atau fasilitas pengolahan resmi.", "Beri label jelas bila wadah berisi benda pecah atau beracun."),
                List.of("Hati-hati: ini sampah B3. Jangan dibuang ke tempat sampah biasa atau saluran air."),
                "Titik pengumpulan B3 (drop box e-waste/baterai), puskesmas/apotek untuk obat, atau TPS B3 setempat."
        ));
        map.put(WasteCategory.RESIDU, new DisposalGuide(
                "Abu-abu (Residu)",
                List.of("Pastikan sampah sudah dibungkus rapi agar tidak tercecer.", "Keluarkan cairan atau kotoran padat ke toilet bila memungkinkan."),
                List.of("Buang ke tempat sampah residu tertutup yang diangkut ke TPA.", "Jangan dicampur ke wadah organik atau anorganik daur ulang."),
                List.of(),
                "Tempat penampungan sementara (TPS) menuju pengangkutan residu oleh petugas kebersihan."
        ));
        return Map.copyOf(map);
    }

    private static Map<WasteSubCategory, DisposalGuide> buildSubCategoryGuides() {
        Map<WasteSubCategory, DisposalGuide> map = new EnumMap<>(WasteSubCategory.class);
        map.put(WasteSubCategory.SISA_MAKANAN, new DisposalGuide(
                "Hijau (Organik)",
                List.of("Buang bungkus plastik, steples, dan sendok sekali pakai.", "Tiriskan kuah atau minyak berlebih sebelum dibuang."),
                List.of("Masukkan ke komposter, budidaya maggot, atau tempat sampah organik.", "Tutup rapat tempat sampah agar tidak mengundang hama."),
                List.of("Jangan membuang minyak jelantah langsung ke wastafel atau selokan."),
                "Komposter rumah tangga, lubang biopori, atau pengolah sampah organik RW/bank sampah."
        ));
        map.put(WasteSubCategory.DAUN_RANTING, new DisposalGuide(
                "Hijau (Organik)",
                List.of("Pisahkan kerikil, kawat, atau tali plastik yang menempel.", "Potong ranting besar menjadi bagian pendek."),
                List.of("Kumpulkan di wadah organik untuk dijadikan kompos atau mulsa.", "Hindari membakar daun kering di area pemukiman."),
                List.of(),
                "Area kompos lingkungan, TPS 3R, atau pengangkutan sampah taman setempat."
        ));
        map.put(WasteSubCategory.PLASTIK, new DisposalGuide(
                "Kuning (Anorganik)",
                List.of("Kosongkan isi botol atau wadah lalu bilas singkat dengan air bekas cucian.", "Lepas segel jika perlu dan remas atau pipihkan botol."),
                List.of("Simpan di wadah anorganik kering agar siap disetor ke bank sampah.", "Kumpulkan plastik bersih secara terpisah dari sisa makanan."),
                List.of(),
                "Bank sampah unit, mesin penukar botol plastik, atau pengepul daur ulang setempat."
        ));
        map.put(WasteSubCategory.KERTAS, new DisposalGuide(
                "Kuning (Anorganik)",
                List.of("Pastikan kertas dan kardus tidak basah atau berminyak.", "Lipat kardus hingga rata dan lepas selotip besar bila memungkinkan."),
                List.of("Ikat atau tumpuk rapi di wadah anorganik kering.", "Kertas yang sudah tercemar minyak berat lebih cocok masuk residu."),
                List.of(),
                "Bank sampah atau pengepul kertas/kardus terdekat."
        ));
        map.put(WasteSubCategory.LOGAM, new DisposalGuide(
                "Kuning (Anorganik)",
                List.of("Kosongkan kaleng, bilas singkat, lalu keringkan.", "Tekuk ujung tutup kaleng yang tajam ke dalam agar aman."),
                List.of("Masukkan ke wadah anorganik terpisah dari bahan organik.", "Jangan membuang kaleng bertekanan (aerosol) ke daur ulang logam biasa."),
                List.of("Waspadai tepi kaleng yang tajam saat membersihkan atau memipihkan."),
                "Bank sampah terdekat atau pengepul logam/besi tua."
        ));
        map.put(WasteSubCategory.KACA, new DisposalGuide(
                "Kuning (Anorganik)",
                List.of("Bilas botol atau stoples kaca dan lepas tutup logamnya.", "Jika berupa pecahan kaca, bungkus tebal dengan kardus atau koran."),
                List.of("Letakkan kaca utuh di wadah anorganik yang stabil agar tidak pecah.", "Beri tanda 'Hati-hati kaca pecah' pada bungkusan pecahan kaca."),
                List.of("Tangani pecahan kaca dengan sarung tangan atau alat penjepit agar tidak melukai petugas."),
                "Bank sampah yang menerima beling/kaca atau pengumpulan daur ulang kaca setempat."
        ));
        map.put(WasteSubCategory.KEMASAN_KOMPOSIT, new DisposalGuide(
                "Kuning (Anorganik) / Residu Khusus",
                List.of("Kosongkan sisa cairan atau serbuk di dalam kemasan sachet atau karton minuman.", "Bilas dan buka lipatan kemasan bila ingin disetor ke program daur ulang khusus."),
                List.of("Setor ke program pengumpulan kemasan multilapis atau bank sampah mitra bila tersedia.", "Jika tidak ada pengelola daur ulang komposit di daerahmu, masukkan ke residu."),
                List.of(),
                "Bank sampah mitra pengolah kemasan multilapis/sachet, atau tempat sampah residu bila belum tersedia."
        ));
        map.put(WasteSubCategory.BATERAI, new DisposalGuide(
                "Merah (B3)",
                List.of("Tutup kutub positif dan negatif baterai dengan selotip bening atau isolasi listrik.", "Simpan di wadah kering tertutup yang tidak konduktif."),
                List.of("Kumpulkan sampai jumlah cukup lalu serahkan ke drop box baterai atau e-waste.", "Jangan dicampur ke tempat sampah rumah tangga biasa."),
                List.of("Hati-hati: baterai bekas mengandung logam berat dan berisiko korsleting atau terbakar jika tertusuk."),
                "Drop box baterai/e-waste di gedung publik, toko ritel mitra, atau TPS B3 setempat."
        ));
        map.put(WasteSubCategory.ELEKTRONIK, new DisposalGuide(
                "Merah (B3)",
                List.of("Hapus data pribadi dari perangkat penyimpanan bila perangkat masih menyala.", "Lepas baterai yang bisa dilepas tanpa merusak segel atau sel baterai."),
                List.of("Serahkan ke titik pengumpulan sampah elektronik (e-waste) atau layanan tukar-tambah resmi.", "Jangan dibongkar sembarangan untuk menghindari paparan timbal atau komponen beracun."),
                List.of("Hati-hati: perangkat elektronik mengandung bahan berbahaya dan tidak boleh dibakar atau dibuang ke sampah biasa."),
                "Drop box e-waste pemerintah daerah, produsen elektronik resmi, atau pengumpul B3 berizin."
        ));
        map.put(WasteSubCategory.LAMPU, new DisposalGuide(
                "Merah (B3)",
                List.of("Biarkan lampu dingin terlebih dahulu sebelum dilepas.", "Bungkus lampu dengan kotak aslinya atau kardus tebal agar tidak pecah."),
                List.of("Simpan terpisah dan serahkan ke fasilitas pengumpulan B3 rumah tangga.", "Jika lampu neon/CFL pecah, buka jendela untuk ventilasi dan kumpulkan serpihan memakai kertas kaku."),
                List.of("Hati-hati: lampu neon dan CFL mengandung uap merkuri; jangan disapu dengan penyedot debu biasa bila pecah."),
                "Titik pengumpulan B3 setempat atau pusat layanan pengelolaan limbah B3."
        ));
        map.put(WasteSubCategory.OBAT_KIMIA, new DisposalGuide(
                "Merah (B3)",
                List.of("Biarkan obat atau bahan kimia dalam wadah aslinya agar identitasnya jelas.", "Coret nama dan informasi pribadi pasien pada label kemasan obat."),
                List.of("Kembalikan obat kedaluwarsa ke apotek atau puskesmas yang menerima pemusnahan obat.", "Jangan membuang obat atau cairan kimia ke toilet, wastafel, atau tanah."),
                List.of("Hati-hati: sisa obat, pestisida, cat, dan kaleng aerosol dapat mencemari air serta membahayakan petugas dan anak-anak."),
                "Apotek/puskesmas program pengembalian obat atau titik pengumpulan limbah B3 rumah tangga setempat."
        ));
        map.put(WasteSubCategory.POPOK_PEMBALUT, new DisposalGuide(
                "Abu-abu (Residu)",
                List.of("Buang kotoran padat dari popok ke kloset terlebih dahulu.", "Gulung rapat popok atau pembalut dengan perekatnya lalu bungkus kantong tertutup."),
                List.of("Masukkan langsung ke tempat sampah residu tertutup.", "Jangan dimasukkan ke wadah daur ulang atau dibuang ke sungai."),
                List.of(),
                "Tempat sampah residu rumah tangga untuk diangkut petugas kebersihan ke TPA."
        ));
        map.put(WasteSubCategory.RESIDU_LAIN, new DisposalGuide(
                "Abu-abu (Residu)",
                List.of("Pastikan abu, puntung rokok, atau bara api sudah benar-benar padam dan dingin.", "Masukkan tisu kotor atau residu kecil ke kantong tertutup."),
                List.of("Buang ke tempat sampah residu yang tertutup rapat.", "Kurangi penggunaan barang sekali pakai yang tidak dapat didaur ulang."),
                List.of(),
                "TPS residu lingkungan atau pengangkutan sampah reguler setempat."
        ));
        return Map.copyOf(map);
    }
}
