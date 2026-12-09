package id.siagasatwa.core.model

import kotlinx.serialization.Serializable

enum class AuthProvider { EMAIL, GOOGLE }

/** Akun yang sedang masuk. PETUGAS membuka posko; TIM membuka ruang kerja Tim Lapangan. */
data class UserAccount(
    val id: String,
    val name: String,
    val email: String,
    val phone: String,
    val domicile: String,
    val role: UserRole,
    val provider: AuthProvider,
    val createdAtMillis: Long,
    /** ID tim yang terhubung bila [role] == UserRole.TIM (1 akun = 1 tim). */
    val teamId: String? = null,
) {
    val isOfficer: Boolean get() = role == UserRole.PETUGAS
    val isTeam: Boolean get() = role == UserRole.TIM
    val firstName: String get() = name.trim().substringBefore(' ').ifBlank { "warga" }
    val initials: String
        get() = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.take(2)
            .joinToString("") { it.first().uppercase() }.ifBlank { "SS" }
}

/** Tim respons yang bisa ditugaskan petugas (F13): 3 tim bawaan + tim tambahan petugas. */
@Serializable
data class ResponseTeam(
    val id: String,
    val label: String,
    val code: String,
    val detail: String,
    val etaMinutes: Int = 15,
    val isCustom: Boolean = false,
    /** Email akun login untuk role Tim Lapangan (1 akun = 1 tim). */
    val accountEmail: String? = null,
    /** No. telepon kontak tim lapangan. */
    val phone: String? = null,
    /** Wilayah / domisili operasional tim lapangan. */
    val domicile: String? = null,
    /** Posisi terakhir tim (dari GPS HP Tim Lapangan atau titik posko saat dibuat). */
    val lat: Double? = null,
    val lng: Double? = null,
    /** Label alamat/nama posko posisi tim. */
    val locationLabel: String? = null,
    /** Waktu terakhir posisi tim diperbarui (epoch ms). */
    val locationUpdatedAtMillis: Long? = null,
    /** Penanda hapus untuk tim bawaan agar ikut terhapus lintas perangkat. */
    val deleted: Boolean = false,
) {
    /** Alias kompatibilitas dengan nama enum lama saat serialisasi Firestore. */
    val name: String get() = id
    val hasLocation: Boolean get() = lat != null && lng != null

    companion object {
        val VILLAGE = ResponseTeam("VILLAGE", "Tim Respon Desa", "TR", "4 anggota siaga · 1,2 km", 6)
        val ELEPHANT_UNIT = ResponseTeam("ELEPHANT_UNIT", "Unit Respon Gajah (mitra)", "UR", "5 orang + gajah jinak · 9 km", 25)
        val BKSDA = ResponseTeam("BKSDA", "Satgas Konflik Satwa BKSDA", "BK", "6 orang · 18 km", 35)

        val DEFAULTS: List<ResponseTeam> = listOf(VILLAGE, ELEPHANT_UNIT, BKSDA)

        fun fromId(id: String?): ResponseTeam? = DEFAULTS.firstOrNull { it.id == id }

        /** Buat kode singkat otomatis 2 huruf dari inisial nama tim (mis. "Damkar Surabaya" -> "DS"). */
        fun generateCode(label: String): String {
            val words = label.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
            return when {
                words.size >= 2 -> words.take(2).joinToString("") { it.first().uppercase() }
                words.size == 1 -> words.first().take(2).uppercase()
                else -> "TM"
            }
        }
    }
}

/** Instruksi singkat untuk tim (boleh lebih dari satu). */
val AssignmentInstructions = listOf(
    "Giring kembali ke hutan",
    "Pantau dari jarak aman",
    "Amankan warga",
    "Evakuasi satwa terluka",
)

/** Pilihan hasil penanganan lapangan saat Tim Lapangan menutup tugas. */
val ResolutionOutcomes = listOf(
    "Satwa berhasil digiring",
    "Satwa dievakuasi",
    "Satwa pergi sendiri",
    "Situasi aman terkendali",
    "Lainnya",
)

data class Assignment(
    val team: ResponseTeam,
    val instructions: List<String>,
    val note: String,
    val alertResidents: Boolean,
    val assignedAtMillis: Long,
    val assignedBy: String?,
)

/** SOS warga (F10). Petugas melihatnya di inbox dan peta, lalu menandai sudah ditangani. */
data class SosEvent(
    val id: String,
    val createdAtMillis: Long,
    val lat: Double,
    val lng: Double,
    val accuracyM: Float?,
    val delivered: Boolean,
    val userName: String?,
    val userPhone: String?,
    val resolved: Boolean,
)

/** Profil & posisi GPS petugas di koleksi Firestore `officers` untuk panggilan darurat SOS terdekat. */
data class OfficerContact(
    val id: String,
    val name: String,
    val phone: String?,
    val lat: Double?,
    val lng: Double?,
    val locationLabel: String?,
    val locationUpdatedAtMillis: Long?,
) {
    val hasLocation: Boolean get() = lat != null && lng != null
    val callablePhone: String?
        get() = phone?.filter { it.isDigit() || it == '+' }?.takeIf { it.length >= 6 }
}
