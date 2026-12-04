package id.siagasatwa.core.ai

import id.siagasatwa.core.model.SpeciesCandidate

/**
 * Daftar spesies per wilayah. AI hanya boleh memilih dari daftar ini (mengurangi halusinasi).
 * Sama dengan daftar di backend/functions/src/index.ts.
 */
object RegionSpecies {
    const val DEFAULT_REGION = "lampung-braja-selebah"

    private val LAMPUNG = listOf(
        SpeciesCandidate("Gajah sumatera", "Elephas maximus sumatranus", 0f, true),
        SpeciesCandidate("Harimau sumatera", "Panthera tigris sumatrae", 0f, true),
        SpeciesCandidate("Tapir asia", "Tapirus indicus", 0f, true),
        SpeciesCandidate("Beruang madu", "Helarctos malayanus", 0f, true),
        SpeciesCandidate("Babi hutan", "Sus scrofa", 0f, false),
        SpeciesCandidate("Monyet ekor panjang", "Macaca fascicularis", 0f, false),
        SpeciesCandidate("Siamang", "Symphalangus syndactylus", 0f, true),
        SpeciesCandidate("Rangkong badak", "Buceros rhinoceros", 0f, true),
        SpeciesCandidate("Ular sanca kembang", "Malayopython reticulatus", 0f, false),
        SpeciesCandidate("Kobra sumatera", "Naja sumatrana", 0f, false),
        SpeciesCandidate("Buaya muara", "Crocodylus porosus", 0f, true),
    )

    private val BY_REGION = mapOf(DEFAULT_REGION to LAMPUNG)

    fun forRegion(regionId: String?): List<SpeciesCandidate> = BY_REGION[regionId] ?: LAMPUNG
}
