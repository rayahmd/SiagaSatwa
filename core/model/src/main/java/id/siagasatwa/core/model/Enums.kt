package id.siagasatwa.core.model

/** F2 — jenis kejadian, dipilih pelapor (satu-satunya isian wajib). */
enum class EventType(val label: String) {
    SIGHTING("Penampakan"),
    CROP_RAID("Masuk kebun/pemukiman"),
    PROPERTY_DAMAGE("Kerusakan tanaman/properti"),
    LIVESTOCK_PREDATION("Ternak dimangsa"),
    INJURED_TRAPPED("Satwa terluka/terjebak"),
    DEAD("Satwa mati"),
    HUMAN_ATTACK("Serangan ke manusia"),
}

enum class AnimalGroup(val label: String, val examples: String) {
    LARGE_MAMMAL("Mamalia Besar", "Gajah, tapir, beruang madu"),
    CARNIVORE("Karnivora", "Harimau, macan tutul"),
    PRIMATE("Primata", "Monyet, orangutan"),
    REPTILE_OTHER("Reptil & Lain", "Ular, buaya, burung"),
}

/** Urutan penting: ordinal yang lebih besar = lebih mendesak. */
enum class RiskLevel(val label: String) {
    OBSERVASI("Observasi"),
    WASPADA("Waspada"),
    DARURAT("Darurat"),
}

enum class ReportStatus(val label: String) {
    SUBMITTED("Tersimpan di ponsel"),
    RECEIVED("Diterima"),
    VERIFIED("Diverifikasi petugas"),
    HANDLED("Tim ditugaskan"),
    EN_ROUTE("Tim menuju lokasi"),
    ON_SITE("Tim tiba di lokasi"),
    CLOSED("Selesai"),
    REJECTED("Tidak valid"),
}

enum class SyncState { PENDING, UPLOADING, SYNCED, FAILED }

enum class DistanceMethod { PITCH, MANUAL_BUCKET, NONE }

enum class HeadingAccuracy { HIGH, MEDIUM, LOW, UNRELIABLE }

enum class DescriptionSource { AI_DRAFT, AI_DRAFT_EDITED, MANUAL }

enum class UserRole { WARGA, RELAWAN, PETUGAS, TIM }

/** Rentang jarak manual (alternatif S2). Nilai tengah dipakai untuk proyeksi. */
enum class DistanceBucket(val label: String, val midpointM: Double, val uncertaintyM: Double) {
    UNDER_20("< 20 m", 12.0, 10.0),
    FROM_20_TO_50("20–50 m", 35.0, 15.0),
    FROM_50_TO_100("50–100 m", 75.0, 25.0),
    OVER_100("> 100 m", 130.0, 50.0),
}
