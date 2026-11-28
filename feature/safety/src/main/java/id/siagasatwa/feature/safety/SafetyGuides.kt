package id.siagasatwa.feature.safety

import id.siagasatwa.core.ui.component.Animal

data class GuideItem(val title: String, val body: String)

data class SafetyGuide(
    val tab: String,
    val heading: String,
    val animal: Animal,
    val dos: List<GuideItem>,
    val donts: List<GuideItem>,
)

/**
 * Panduan statis = versi offline (F7). Isi wajib direview mitra konservasi sebelum dipakai
 * di lapangan (PRD Bagian 13). AI-4 (RAG) menambah saran sesuai konteks di pengembangan lanjut.
 */
object SafetyGuides {
    val all = listOf(
        SafetyGuide(
            "Gajah", "Gajah liar di kebun", Animal.ELEPHANT,
            dos = listOf(
                GuideItem("Jaga jarak, mundur perlahan.", "Minimal 50 m, jangan membelakangi kawanan."),
                GuideItem("Perhatikan arah angin.", "Usahakan bau tubuh tidak mengarah ke satwa."),
                GuideItem("Matikan lampu sorot dan flash.", "Cahaya tajam di malam hari memicu stres."),
            ),
            donts = listOf(
                GuideItem("Mengepung atau melukai.", "Laporkan agar petugas memandu penggiringan."),
                GuideItem("Menghalangi jalur kawanan.", "Terutama bila ada anak gajah."),
            ),
        ),
        SafetyGuide(
            "Harimau", "Harimau atau jejaknya", Animal.TIGER_TRACK,
            dos = listOf(
                GuideItem("Tetap tenang, menghadap satwa.", "Mundur perlahan, jangan berlari."),
                GuideItem("Bergerak berkelompok.", "Hindari jalur hutan sendirian setelah petang."),
                GuideItem("Kandangkan ternak di malam hari.", "Gunakan kandang yang tertutup rapat."),
            ),
            donts = listOf(
                GuideItem("Memasang jerat.", "Melukai satwa dilindungi dan melanggar hukum."),
                GuideItem("Mendekat untuk memotret.", "Cukup laporkan lokasi dan waktu."),
            ),
        ),
        SafetyGuide(
            "Monyet", "Monyet di kebun dan rumah", Animal.MONKEY,
            dos = listOf(
                GuideItem("Tutup rapat tempat sampah.", "Simpan hasil panen di gudang terkunci."),
                GuideItem("Tutup pintu dan jendela.", "Terutama saat kelompok monyet terlihat."),
                GuideItem("Usir bersama secara tenang.", "Tanpa melukai atau melempar benda tajam."),
            ),
            donts = listOf(
                GuideItem("Memberi makan.", "Membuat mereka terbiasa mendekati pemukiman."),
                GuideItem("Menatap tajam atau merebut barang.", "Bisa dianggap ancaman."),
            ),
        ),
        SafetyGuide(
            "Ular", "Ular di sekitar rumah", Animal.SNAKE,
            dos = listOf(
                GuideItem("Diam dan beri jalan.", "Jaga jarak minimal 2 m."),
                GuideItem("Pantau dari jauh.", "Catat ke mana ular bergerak, lalu laporkan."),
                GuideItem("Jika tergigit, tenang dan imobilisasi.", "Segera ke fasilitas kesehatan terdekat."),
            ),
            donts = listOf(
                GuideItem("Menangkap atau membunuh.", "Serahkan evakuasi pada petugas."),
                GuideItem("Menyayat atau mengisap luka.", "Memperburuk kondisi korban."),
            ),
        ),
    )
}
