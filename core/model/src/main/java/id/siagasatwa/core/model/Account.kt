package id.siagasatwa.core.model

enum class AuthProvider { EMAIL, GOOGLE }

/** Akun yang sedang masuk. Peran PETUGAS membuka inbox, peta, dan penugasan tim. */
data class UserAccount(
    val id: String,
    val name: String,
    val email: String,
    val phone: String,
    val domicile: String,
    val role: UserRole,
    val provider: AuthProvider,
    val createdAtMillis: Long,
) {
    val isOfficer: Boolean get() = role == UserRole.PETUGAS
    val firstName: String get() = name.trim().substringBefore(' ').ifBlank { "warga" }
    val initials: String
        get() = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.take(2)
            .joinToString("") { it.first().uppercase() }.ifBlank { "SS" }
}

/** Tim respons yang bisa ditugaskan petugas (F13). Nantinya diatur per wilayah dari server. */
enum class ResponseTeam(
    val label: String,
    val code: String,
    val detail: String,
    val etaMinutes: Int,
) {
    VILLAGE("Tim Respon Desa Braja Selebah", "TR", "4 anggota siaga · 1,2 km", 6),
    ELEPHANT_UNIT("Unit Respon Gajah (mitra)", "UR", "5 orang + gajah jinak · 9 km", 25),
    BKSDA("Satgas Konflik Satwa BKSDA", "BK", "6 orang · 18 km", 35),
}

/** Instruksi singkat untuk tim (boleh lebih dari satu). */
val AssignmentInstructions = listOf(
    "Giring kembali ke hutan",
    "Pantau dari jarak aman",
    "Amankan warga",
    "Evakuasi satwa terluka",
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
