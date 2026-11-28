package id.siagasatwa.core.data.domain

data class EmergencyContact(val name: String, val phone: String?)

/**
 * Konfigurasi wilayah. Di MVP satu wilayah demo; nantinya diatur per wilayah dari server
 * (daftar spesies, pusat permukiman, nomor kontak).
 */
data class Region(
    val id: String,
    val name: String,
    val settlementLat: Double,
    val settlementLng: Double,
    val contacts: List<EmergencyContact>,
)

object Regions {
    val DEMO = Region(
        id = "lampung-braja-selebah",
        name = "Kec. Braja Selebah",
        settlementLat = -5.0290,
        settlementLng = 105.7755,
        contacts = listOf(
            // Nomor sengaja kosong: isi nomor resmi sebelum uji lapangan.
            EmergencyContact("Tim Respon Desa", null),
            EmergencyContact("Balai KSDA", null),
        ),
    )
}
