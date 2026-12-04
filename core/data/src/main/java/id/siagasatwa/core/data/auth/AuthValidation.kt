package id.siagasatwa.core.data.auth

/** Aturan isian form akun (sama untuk mode lokal dan Firebase). Pesan dalam bahasa Indonesia. */
object AuthValidation {
    private val emailRegex = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val phoneRegex = Regex("^\\+?[0-9 ]{8,16}$")

    fun normalizeEmail(email: String): String = email.trim().lowercase()

    fun name(value: String): String? = when {
        value.isBlank() -> "Nama lengkap wajib diisi."
        value.trim().length < 3 -> "Nama minimal 3 huruf."
        value.length > 60 -> "Nama maksimal 60 karakter."
        else -> null
    }

    fun email(value: String): String? = when {
        value.isBlank() -> "Email wajib diisi."
        !emailRegex.matches(value.trim()) -> "Format email tidak valid."
        else -> null
    }

    fun password(value: String): String? = when {
        value.length < 8 -> "Kata sandi minimal 8 karakter."
        value.none { it.isLetter() } || value.none { it.isDigit() } -> "Gunakan huruf dan angka."
        else -> null
    }

    /** Nomor telepon boleh kosong; bila diisi harus 8–16 digit. */
    fun phone(value: String): String? = when {
        value.isBlank() -> null
        !phoneRegex.matches(value.trim()) -> "Nomor telepon 8–16 digit, contoh 0812 3456 7890."
        else -> null
    }
}
