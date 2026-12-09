package org.delcom.ifs25052proyekpbo2026springboot.adapter.repository;

import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.DictionaryEntry;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteSubCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.repository.IDictionaryRepository;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

/**
 * Mengisi data awal Kamus Sampah (>= 60 benda umum di Indonesia mencakup seluruh sub-kategori)
 * ketika tabel kamus masih kosong.
 */
public final class DictionarySeed {

    private DictionarySeed() {
    }

    public static void seedIfEmpty(IDictionaryRepository repository, Clock clock) {
        if (repository.count() > 0) {
            return;
        }
        LocalDateTime now = LocalDateTime.now(clock);
        List<SeedItem> items = List.of(
                // Organik - SISA_MAKANAN
                item("Sisa nasi", List.of("nasi basi", "nasi sisa"), WasteSubCategory.SISA_MAKANAN, "Tiriskan cairan sebelum dimasukkan ke komposter."),
                item("Kulit pisang", List.of("kulit buah", "sisa buah"), WasteSubCategory.SISA_MAKANAN, "Potong kecil agar lebih cepat terurai menjadi kompos."),
                item("Kulit jeruk", List.of("ampas jeruk"), WasteSubCategory.SISA_MAKANAN, "Gunakan secukupnya pada komposter agar keasaman tetap seimbang."),
                item("Ampas kopi", List.of("bubuk kopi bekas"), WasteSubCategory.SISA_MAKANAN, "Cocok dicampur ke kompos sebagai sumber nitrogen."),
                item("Kantong teh celup", List.of("ampas teh", "teh celup"), WasteSubCategory.SISA_MAKANAN, "Lepas tali dan label kertas berbahan plastik jika ada."),
                item("Cangkang telur", List.of("kulit telur"), WasteSubCategory.SISA_MAKANAN, "Remukkan terlebih dahulu agar lebih cepat terurai."),
                item("Potongan sayur", List.of("sisa sayuran", "batang sayur"), WasteSubCategory.SISA_MAKANAN, "Pisahkan dari karet pengikat atau plastik pembungkus."),
                item("Tulang ikan dan ayam", List.of("sisa lauk", "tulang ayam"), WasteSubCategory.SISA_MAKANAN, "Bungkus rapat bila tidak memakai komposter khusus daging."),
                item("Kulit bawang", List.of("sisa bumbu dapur"), WasteSubCategory.SISA_MAKANAN, "Campurkan bersama sampah cokelat seperti daun kering."),

                // Organik - DAUN_RANTING
                item("Daun kering", List.of("dedaunan gugur", "daun halaman"), WasteSubCategory.DAUN_RANTING, "Kumpulkan untuk bahan cokelat kompos; hindari membakarnya."),
                item("Ranting pohon", List.of("dahan kecil", "potongan kayu"), WasteSubCategory.DAUN_RANTING, "Potong pendek agar mudah diolah menjadi mulsa."),
                item("Potongan rumput", List.of("rumput liar", "babatan rumput"), WasteSubCategory.DAUN_RANTING, "Angin-anginkan sebentar sebelum dicampur ke kompos."),
                item("Serabut kelapa", List.of("sabut kelapa"), WasteSubCategory.DAUN_RANTING, "Cacah kecil agar mudah terurai atau dijadikan media tanam."),
                item("Bunga layu", List.of("kelopak bunga", "rangkaian bunga"), WasteSubCategory.DAUN_RANTING, "Lepas busa basah sintetis atau kawat pengikat sebelum dikomposkan."),

                // Anorganik - PLASTIK
                item("Botol plastik bening", List.of("botol air mineral", "botol PET", "botol minum"), WasteSubCategory.PLASTIK, "Kosongkan, bilas singkat, lepas tutup jika perlu, lalu pipihkan."),
                item("Gelas plastik minuman", List.of("cup plastik", "gelas boba"), WasteSubCategory.PLASTIK, "Bilas sisa minuman dan pisahkan sedotan serta tutupnya."),
                item("Kantong kresek", List.of("kantong plastik", "tas kresek"), WasteSubCategory.PLASTIK, "Kumpulkan yang bersih dan kering untuk dipakai ulang atau disetor."),
                item("Sedotan plastik", List.of("pipet plastik"), WasteSubCategory.PLASTIK, "Bilas dan kumpulkan terpisah; pertimbangkan memakai sedotan guna ulang."),
                item("Botol sampo plastik", List.of("botol sabun cair", "botol HDPE"), WasteSubCategory.PLASTIK, "Bilas sisa sabun hingga bersih lalu keringkan."),
                item("Jerigen minyak atau deterjen", List.of("wadah deterjen plastik"), WasteSubCategory.PLASTIK, "Kosongkan dan tiriskan sebelum disetor ke bank sampah."),
                item("Tutup botol plastik", List.of("tutup galon", "tutup botol"), WasteSubCategory.PLASTIK, "Kumpulkan terpisah agar tidak tercecer di mesin sortir."),
                item("Ember plastik pecah", List.of("baskom plastik rusak"), WasteSubCategory.PLASTIK, "Bersihkan dari tanah lalu setor sebagai plastik keras."),
                item("Bungkus plastik bening", List.of("plastik kemasan", "plastik PP"), WasteSubCategory.PLASTIK, "Pastikan bebas minyak dan sisa makanan."),

                // Anorganik - KERTAS
                item("Kardus bekas", List.of("karton paket", "kotak kardus"), WasteSubCategory.KERTAS, "Lepas lakban plastik besar dan lipat kardus hingga rata."),
                item("Kertas HVS bekas", List.of("kertas kantor", "kertas print"), WasteSubCategory.KERTAS, "Tumpuk rata dan jaga tetap kering; pisahkan dari klip logam."),
                item("Koran dan majalah bekas", List.of("surat kabar", "brosur kertas"), WasteSubCategory.KERTAS, "Ikat rapi agar mudah ditimbang di bank sampah."),
                item("Karton telur", List.of("wadah telur kertas"), WasteSubCategory.KERTAS, "Pastikan tidak basah atau terkena pecahan telur."),
                item("Buku tulis bekas", List.of("kertas catatan", "buku bekas"), WasteSubCategory.KERTAS, "Lepas jilid spiral kawat atau plastik jika ada."),
                item("Kantong kertas belanja", List.of("paper bag"), WasteSubCategory.KERTAS, "Lipat rapi; lepaskan tali plastik jika berbeda bahan."),

                // Anorganik - LOGAM
                item("Kaleng minuman soda", List.of("kaleng aluminium", "kaleng bir"), WasteSubCategory.LOGAM, "Kosongkan, bilas, lalu pipihkan agar hemat tempat."),
                item("Kaleng susu atau sarden", List.of("kaleng makanan", "kaleng besi"), WasteSubCategory.LOGAM, "Bilas bersih dan tekuk bagian tutup yang tajam ke dalam."),
                item("Tutup botol logam", List.of("tutup kecap besi", "tutup mahkota"), WasteSubCategory.LOGAM, "Kumpulkan dalam satu wadah agar tidak melukai petugas."),
                item("Wajan atau panci rusak", List.of("panci aluminium bekas"), WasteSubCategory.LOGAM, "Bersihkan dari kerak makanan sebelum disetor ke pengepul logam."),
                item("Aluminium foil bersih", List.of("kertas aluminium"), WasteSubCategory.LOGAM, "Gulung menjadi bola padat bila bersih; jika berminyak berat masuk residu."),

                // Anorganik - KACA
                item("Botol kaca sirup", List.of("botol kecap kaca", "botol beling"), WasteSubCategory.KACA, "Bilas bagian dalam dan lepaskan tutup logamnya."),
                item("Stoples selai kaca", List.of("jar kaca", "toples kaca"), WasteSubCategory.KACA, "Cuci bersih; sangat cocok digunakan ulang sebagai wadah bumbu."),
                item("Botol parfum kaca", List.of("botol kosmetik kaca"), WasteSubCategory.KACA, "Kosongkan isinya terlebih dahulu; tidak perlu dipecahkan."),
                item("Pecahan gelas atau piring kaca", List.of("beling pecah", "kaca pecah"), WasteSubCategory.KACA, "Bungkus tebal dengan kardus dan beri tulisan hati-hati kaca pecah."),

                // Anorganik - KEMASAN_KOMPOSIT
                item("Bungkus kopi sachet", List.of("sachet kopi", "kemasan sachet", "bungkus mi instan"), WasteSubCategory.KEMASAN_KOMPOSIT, "Kosongkan serbuk/minyak dan setor ke bank sampah mitra sachet bila ada."),
                item("Karton minuman UHT", List.of("kotak susu UHT", "kemasan tetrapak"), WasteSubCategory.KEMASAN_KOMPOSIT, "Bilas, buka lipatan ujungnya, lalu pipihkan dan keringkan."),
                item("Bungkus camilan metalized", List.of("bungkus keripik", "kemasan snack"), WasteSubCategory.KEMASAN_KOMPOSIT, "Bersihkan remahan; jika belum ada drop-off komposit, masukkan residu."),
                item("Tube pasta gigi", List.of("wadah odol"), WasteSubCategory.KEMASAN_KOMPOSIT, "Keluarkan sisa pasta gigi sebanyak mungkin sebelum dibuang."),

                // B3 - BATERAI
                item("Baterai AA dan AAA bekas", List.of("baterai jam", "baterai remot"), WasteSubCategory.BATERAI, "Tutup kedua kutub dengan selotip lalu kumpulkan ke drop box baterai."),
                item("Baterai ponsel atau laptop", List.of("baterai litium", "baterai kembung"), WasteSubCategory.BATERAI, "Jangan ditekan atau ditusuk; segera serahkan ke titik pengumpulan e-waste."),
                item("Powerbank rusak", List.of("pengisi daya portabel"), WasteSubCategory.BATERAI, "Simpan di tempat sejuk kering jauh dari bahan mudah terbakar sebelum diserahkan."),
                item("Aki kendaraan bekas", List.of("aki motor", "aki mobil"), WasteSubCategory.BATERAI, "Serahkan langsung ke bengkel resmi atau pengumpul B3 berizin."),

                // B3 - ELEKTRONIK
                item("Kabel charger rusak", List.of("kabel data putus", "adaptor rusak"), WasteSubCategory.ELEKTRONIK, "Gulung rapi dan serahkan ke drop box e-waste setempat."),
                item("Ponsel rusak", List.of("hp bekas", "telepon genggam mati"), WasteSubCategory.ELEKTRONIK, "Hapus data pribadi jika masih menyala sebelum disetor ke e-waste."),
                item("Earphone atau headset rusak", List.of("headphone bekas"), WasteSubCategory.ELEKTRONIK, "Kumpulkan bersama sampah elektronik kecil di kotak e-waste."),
                item("Mouse atau keyboard rusak", List.of("perangkat komputer bekas"), WasteSubCategory.ELEKTRONIK, "Lepas baterainya jika nirkabel, lalu serahkan ke titik e-waste."),
                item("Stopkontak atau colokan terbakar", List.of("terminal listrik rusak"), WasteSubCategory.ELEKTRONIK, "Pastikan tidak terhubung listrik dan buang sebagai limbah elektronik."),

                // B3 - LAMPU
                item("Lampu neon atau CFL", List.of("lampu hemat energi", "lampu spiral", "lampu TL"), WasteSubCategory.LAMPU, "Bungkus kardus agar tidak pecah karena mengandung uap merkuri."),
                item("Lampu LED bekas", List.of("bohlam LED mati"), WasteSubCategory.LAMPU, "Mengandung komponen elektronik; kumpulkan ke titik pengumpulan B3."),
                item("Lampu pijar putus", List.of("bohlam kaca"), WasteSubCategory.LAMPU, "Bungkus dengan kardus tebal sebelum diserahkan agar tidak melukai petugas."),

                // B3 - OBAT_KIMIA
                item("Obat kedaluwarsa", List.of("obat sisa", "tablet rusak", "sirup obat"), WasteSubCategory.OBAT_KIMIA, "Kembalikan ke apotek atau puskesmas; jangan dibuang ke wastafel atau kloset."),
                item("Kaleng semprot nyamuk", List.of("kaleng aerosol", "obat nyamuk semprot"), WasteSubCategory.OBAT_KIMIA, "Jangan ditusuk atau dibakar karena bertekanan dan mudah meledak."),
                item("Botol pemutih dan pembersih lantai", List.of("cairan pembersih kimia", "karbol"), WasteSubCategory.OBAT_KIMIA, "Tutup rapat wadah aslinya dan jauhkan dari jangkauan anak-anak."),
                item("Sisa cat dan tiner", List.of("kaleng cat", "pelarut cat"), WasteSubCategory.OBAT_KIMIA, "Biarkan tertutup rapat dan serahkan ke fasilitas pengumpulan limbah B3."),
                item("Termometer air raksa", List.of("alat ukur merkuri"), WasteSubCategory.OBAT_KIMIA, "Simpan dalam wadah keras tertutup agar tidak pecah dan serahkan ke fasilitas B3."),

                // Residulain - POPOK_PEMBALUT
                item("Popok bayi sekali pakai", List.of("pampers bekas", "diapers"), WasteSubCategory.POPOK_PEMBALUT, "Buang kotoran ke kloset, gulung rapat, dan bungkus sebelum masuk residu."),
                item("Pembalut wanita bekas", List.of("pembalut sekali pakai"), WasteSubCategory.POPOK_PEMBALUT, "Bungkus rapat dengan kertas atau plastik pembungkusnya lalu buang ke residu."),

                // Residu - RESIDU_LAIN
                item("Tisu bekas", List.of("tisu kotor", "kertas minyak makanan"), WasteSubCategory.RESIDU_LAIN, "Tisu yang sudah tercemar kotoran atau minyak tidak dapat didaur ulang."),
                item("Masker medis sekali pakai", List.of("masker bedah", "masker KF94"), WasteSubCategory.RESIDU_LAIN, "Gunting tali pengait, lipat sisi dalam ke dalam, dan bungkus sebelum dibuang."),
                item("Puntung rokok", List.of("abu rokok"), WasteSubCategory.RESIDU_LAIN, "Pastikan bara benar-benar padam dengan air sebelum dibuang ke residu."),
                item("Styrofoam bekas makanan", List.of("kotak gabus makanan"), WasteSubCategory.RESIDU_LAIN, "Bersihkan sisa makanan terlebih dahulu lalu buang ke tempat sampah residu."),
                item("Kertas struk belanja", List.of("kertas termal", "struk ATM"), WasteSubCategory.RESIDU_LAIN, "Mengandung lapisan termal sehingga masuk ke sampah residu, bukan daur ulang kertas.")
        );

        for (SeedItem item : items) {
            String key = item.name().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").trim();
            repository.saveNew(new DictionaryEntry(
                    0,
                    item.name(),
                    key,
                    item.aliases(),
                    item.subCategory().parent(),
                    item.subCategory(),
                    item.tip(),
                    now,
                    now
            ));
        }
    }

    private static SeedItem item(String name, List<String> aliases, WasteSubCategory subCategory, String tip) {
        return new SeedItem(name, aliases, subCategory, tip);
    }

    private record SeedItem(String name, List<String> aliases, WasteSubCategory subCategory, String tip) {
    }
}
