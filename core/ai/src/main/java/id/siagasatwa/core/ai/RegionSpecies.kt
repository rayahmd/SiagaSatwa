package id.siagasatwa.core.ai

import id.siagasatwa.core.model.SpeciesCandidate

/**
 * Referensi satwa liar umum & dilindungi di seluruh Indonesia.
 * Dipakai untuk:
 * 1) Pilihan cepat saat pelapor mengisi spesies secara manual.
 * 2) Memastikan nama ilmiah & status dilindungi (PermenLHK) akurat untuk satwa kunci Indonesia,
 *    sementara Gemini tetap bebas mengenali spesies satwa Indonesia lainnya di luar daftar ini.
 */
object RegionSpecies {
    const val DEFAULT_REGION = "indonesia"

    val INDONESIA: List<SpeciesCandidate> = listOf(
        // Mamalia besar & karnivora kunci
        SpeciesCandidate("Gajah sumatera", "Elephas maximus sumatranus", 0f, true),
        SpeciesCandidate("Harimau sumatera", "Panthera tigris sumatrae", 0f, true),
        SpeciesCandidate("Macan tutul jawa", "Panthera pardus melas", 0f, true),
        SpeciesCandidate("Beruang madu", "Helarctos malayanus", 0f, true),
        SpeciesCandidate("Tapir asia", "Tapirus indicus", 0f, true),
        SpeciesCandidate("Badak jawa", "Rhinoceros sondaicus", 0f, true),
        SpeciesCandidate("Banteng", "Bos javanicus", 0f, true),
        SpeciesCandidate("Anoa", "Bubalus depressicornis", 0f, true),
        SpeciesCandidate("Babi hutan", "Sus scrofa", 0f, false),
        SpeciesCandidate("Rusa timor", "Rusa timorensis", 0f, true),
        SpeciesCandidate("Musang luwak", "Paradoxurus hermaphroditus", 0f, false),
        // Primata
        SpeciesCandidate("Orangutan kalimantan", "Pongo pygmaeus", 0f, true),
        SpeciesCandidate("Orangutan sumatera", "Pongo abelii", 0f, true),
        SpeciesCandidate("Monyet ekor panjang", "Macaca fascicularis", 0f, false),
        SpeciesCandidate("Lutung jawa", "Trachypithecus auratus", 0f, true),
        SpeciesCandidate("Siamang", "Symphalangus syndactylus", 0f, true),
        SpeciesCandidate("Owa jawa", "Hylobates moloch", 0f, true),
        // Reptil & satwa lain
        SpeciesCandidate("Buaya muara", "Crocodylus porosus", 0f, true),
        SpeciesCandidate("Komodo", "Varanus komodoensis", 0f, true),
        SpeciesCandidate("Biawak air", "Varanus salvator", 0f, false),
        SpeciesCandidate("Ular sanca kembang", "Malayopython reticulatus", 0f, false),
        SpeciesCandidate("Ular kobra", "Naja sputatrix", 0f, false),
        SpeciesCandidate("Ular king kobra", "Ophiophagus hannah", 0f, false),
        SpeciesCandidate("Ular weling", "Bungarus candidus", 0f, false),
        // Burung kunci
        SpeciesCandidate("Rangkong badak", "Buceros rhinoceros", 0f, true),
        SpeciesCandidate("Elang jawa", "Nisaetus bartelsi", 0f, true),
        SpeciesCandidate("Kasuari", "Casuarius casuarius", 0f, true),
    )

    private val PROTECTED_KEYWORDS = listOf(
        "harimau", "macan tutul", "macan dahan", "gajah", "orangutan", "badak",
        "beruang madu", "tapir", "komodo", "anoa", "banteng", "siamang", "owa",
        "lutung", "kukang", "bekantan", "tarsius", "buaya", "penyu", "trenggiling",
        "elang", "rangkong", "kasuari", "cendrawasih", "jalak bali", "rusa",
    )

    fun all(): List<SpeciesCandidate> = INDONESIA

    fun forRegion(regionId: String?): List<SpeciesCandidate> = INDONESIA

    fun findKnown(name: String): SpeciesCandidate? {
        val normalized = name.trim()
        if (normalized.isEmpty()) return null
        return INDONESIA.firstOrNull { it.species.equals(normalized, ignoreCase = true) }
    }

    fun isKnownProtected(name: String): Boolean {
        val lower = name.trim().lowercase()
        if (lower.isEmpty()) return false
        return findKnown(lower)?.isProtected ?: PROTECTED_KEYWORDS.any { lower.contains(it) }
    }

    /** Ubah input nama satwa manual menjadi SpeciesCandidate (otomatis lengkapi info bila dikenal). */
    fun toManualCandidate(rawName: String): SpeciesCandidate? {
        val clean = rawName.trim()
        if (clean.isEmpty()) return null
        val known = findKnown(clean)
        return if (known != null) {
            known.copy(confidence = 1f, isManual = true)
        } else {
            SpeciesCandidate(
                species = clean.replaceFirstChar { it.uppercase() },
                scientificName = "",
                confidence = 1f,
                isProtected = isKnownProtected(clean),
                isManual = true,
            )
        }
    }
}
