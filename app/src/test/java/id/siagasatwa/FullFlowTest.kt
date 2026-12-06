package id.siagasatwa

import android.Manifest
import android.app.Application
import android.util.Log
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.hilt.work.HiltWorkerFactory
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import com.github.takahirom.roborazzi.captureRoboImage
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import javax.inject.Inject

/**
 * Uji ujung-ke-ujung mode lokal (tanpa Firebase), di JVM dengan Robolectric:
 * warga daftar → izin → lapor → akun/edit → keluar; petugas daftar → kode petugas → inbox →
 * verifikasi → tugaskan tim → peta → akun; warga masuk lagi dan melihat status terbaru.
 * Tangkapan layar tiap langkah: app/build/outputs/roborazzi/flow/.
 */
@OptIn(ExperimentalTestApi::class)
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, sdk = [34], qualifiers = "w390dp-h844dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FullFlowTest {
    @get:Rule(order = 0) val hilt = HiltAndroidRule(this)
    @get:Rule(order = 1) val compose = createEmptyComposeRule()

    @Inject lateinit var workerFactory: HiltWorkerFactory
    private var scenario: ActivityScenario<MainActivity>? = null
    private var step = 0

    @Before
    fun setUp() {
        hilt.inject()
        val app = ApplicationProvider.getApplicationContext<Application>()
        WorkManagerTestInitHelper.initializeTestWorkManager(
            app, Configuration.Builder().setExecutor(SynchronousExecutor()).setWorkerFactory(workerFactory).setMinimumLoggingLevel(Log.DEBUG).build(),
        )
        shadowOf(app).grantPermissions(
            Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.CAMERA, Manifest.permission.POST_NOTIFICATIONS, Manifest.permission.RECORD_AUDIO,
        )
        scenario = ActivityScenario.launch(MainActivity::class.java)
    }

    @After
    fun tearDown() { scenario?.close() }

    private fun shot(name: String) {
        compose.waitForIdle()
        step++
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/flow/${"%02d".format(step)}_$name.png")
    }

    private fun waitText(text: String, substring: Boolean = false, timeout: Long = 15_000) =
        compose.waitUntil(timeout) { compose.onAllNodesWithText(text, substring = substring, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }

    private fun waitDesc(desc: String, timeout: Long = 15_000) =
        compose.waitUntil(timeout) { compose.onAllNodesWithContentDescription(desc, substring = true).fetchSemanticsNodes().isNotEmpty() }

    private fun click(text: String, substring: Boolean = false) {
        waitText(text, substring)
        compose.onAllNodesWithText(text, substring = substring, useUnmergedTree = true).onFirst().performClick()
    }

    private fun scrollClick(text: String, substring: Boolean = false) {
        waitText(text, substring)
        val node = compose.onAllNodesWithText(text, substring = substring).onFirst()
        runCatching { node.performScrollTo() } // tidak semua layar bisa digulir
        node.performClick()
    }

    private fun lazyScrollClick(text: String, substring: Boolean = false) {
        compose.waitUntil(15_000) {
            compose.onAllNodes(hasScrollAction()).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText(text, substring = substring))
        compose.onAllNodesWithText(text, substring = substring).onFirst().performClick()
    }

    private fun type(tag: String, value: String) {
        compose.waitUntil(15_000) { compose.onAllNodes(androidx.compose.ui.test.hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag(tag).performTextClearance()
        compose.onNodeWithTag(tag).performTextInput(value)
    }

    private fun register(name: String, email: String, password: String) {
        click("Belum punya akun?", substring = true)
        waitText("Buat akun baru")
        type("register_name", name)
        type("register_email", email)
        type("register_password", password)
        scrollClick("Register")
    }

    @Test
    fun citizenAndOfficerJourney() {
        try {
            journey()
        } catch (e: Throwable) {
            runCatching { shot("GAGAL") }
            throw e
        }
    }

    private fun journey() {
        // ---------- 01 Splash → 01A Login ----------
        waitText("MULAI")
        shot("splash")
        click("MULAI")
        waitText("Login ke akunmu")
        shot("login")

        // Validasi login kosong.
        scrollClick("Login")
        waitText("Email wajib diisi.")
        shot("login_validation")

        // Login Google tanpa Firebase memberi pesan jelas.
        scrollClick("Login dengan Google")
        waitText("Login Google aktif setelah Firebase dipasang", substring = true)

        // ---------- 01B Register (warga) ----------
        click("Belum punya akun?", substring = true)
        waitText("Buat akun baru")
        scrollClick("Register")
        waitText("Nama lengkap wajib diisi.")
        type("register_name", "Dewi Lestari")
        type("register_email", "dewi@example.com")
        type("register_password", "abc")
        scrollClick("Register")
        waitText("Kata sandi minimal 8 karakter.")
        shot("register_validation")
        type("register_password", "rahasia123")
        shot("register_filled")
        scrollClick("Register")

        // ---------- 02 Izin ----------
        waitText("IZIN & PRIVASI")
        shot("izin")
        scrollClick("Saya setuju lokasi", substring = true)
        scrollClick("SETUJU & LANJUT")

        // ---------- 03 Beranda ----------
        waitText("Halo, Dewi")
        shot("beranda")

        // ---------- 05 Lapor Cepat → 08 Terkirim ----------
        click("Lapor Cepat")
        waitText("Apa yang terjadi?")
        click("Masuk kebun/pemukiman")
        scrollClick("Mamalia Besar")
        scrollClick("Darurat")
        shot("lapor")
        click("KIRIM LAPORAN")
        // Tanpa jaringan di uji JVM, laporan masuk antrean offline ("Laporan Tersimpan"); dengan sinyal: "Laporan Terkirim!".
        compose.waitUntil(30_000) {
            listOf("Laporan Terkirim!", "Laporan Tersimpan").any {
                compose.onAllNodesWithText(it, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
            }
        }
        shot("terkirim")
        scrollClick("Kembali ke Beranda")

        // ---------- 16 Akun saya → 17 Edit identitas ----------
        waitDesc("Akun saya")
        compose.onNodeWithContentDescription("Akun saya").performClick()
        waitText("Akun saya")
        waitText("dewi@example.com")
        shot("akun_saya")
        click("Edit")
        waitText("Edit identitas")
        type("edit_phone", "0812 3456 7890")
        type("edit_domicile", "Braja Selebah, Lampung Timur")
        shot("edit_identitas")
        scrollClick("Simpan perubahan")
        waitText("0812 3456 7890")
        waitText("Braja Selebah, Lampung Timur")
        shot("akun_saya_tersimpan")

        // Laporan saya, panduan, SOS (tunggu bilah bawah muncul lagi setelah transisi layar Edit)
        waitDesc("Laporan saya")
        compose.onNodeWithContentDescription("Laporan saya").performClick()
        waitText("Mamalia Besar")
        shot("laporan_saya")
        compose.onNodeWithContentDescription("Panduan").performClick()
        waitText("Lakukan", substring = true)
        shot("panduan")

        // Keluar.
        compose.onNodeWithContentDescription("Beranda").performClick()
        waitDesc("Akun saya")
        compose.onNodeWithContentDescription("Akun saya").performClick()
        lazyScrollClick("Keluar dari akun")
        click("Keluar")
        waitText("Login ke akunmu")

        // ---------- Petugas ----------
        register("Wahyu Pratama", "wahyu@bksda.id", "petugas2026")
        waitText("IZIN & PRIVASI")
        scrollClick("Masuk sebagai Petugas")
        waitText("Kode petugas")
        type("officer_code", "SALAH")
        scrollClick("Masuk")
        waitText("Kode petugas salah", substring = true)
        shot("kode_petugas_salah")
        type("officer_code", "BKSDA-WK-2026")
        scrollClick("Masuk")

        // ---------- 12 Inbox ----------
        waitText("Inbox Petugas")
        waitText("Tidak ada SOS")
        shot("inbox")

        // Buat tim respons dulu di Akun Petugas (tanpa tim simulasi).
        click("Akun")
        waitText("Akun Petugas")
        scrollClick("Tambah tim")
        waitText("Tambah tim respons")
        type("team_name", "Unit Respon Gajah")
        type("team_detail", "5 personel · gajah jinak")
        click("Simpan")
        waitText("Unit Respon Gajah")
        click("Inbox")
        waitText("Inbox Petugas")

        // Laporan warga tadi muncul di inbox petugas → 14 Detail.
        lazyScrollClick("Mamalia Besar — masuk kebun/pemukiman ›")
        waitText("Bukti & identifikasi")
        shot("detail_petugas")
        click("Verifikasi")
        waitText("diverifikasi", substring = true)
        shot("detail_terverifikasi")

        // ---------- 15 Tugaskan ----------
        click("Tugaskan tim")
        waitText("Pilih tim")
        shot("tugaskan")
        click("Unit Respon Gajah")
        click("TUGASKAN TIM")
        waitText("Tim ditugaskan")
        shot("tim_ditugaskan")

        // ---------- 13 Peta ----------
        scrollClick("Lihat di peta")
        waitText("Peta Laporan")
        shot("peta_petugas")
        scrollClick("Darurat")
        waitDesc("Darurat: Mamalia Besar")
        compose.onAllNodesWithContentDescription("Darurat: Mamalia Besar", substring = true).onFirst().performClick()
        waitText("Buka detail")
        shot("peta_pin_terpilih")

        // ---------- 18 Akun petugas ----------
        click("Akun")
        waitText("Akun Petugas")
        shot("akun_petugas")
        scrollClick("Keluar dari akun")
        click("Keluar")
        waitText("Login ke akunmu")

        // ---------- Warga masuk lagi: status terbaru ----------
        type("login_email", "dewi@example.com")
        type("login_password", "salah12345")
        scrollClick("Login")
        waitText("Email atau kata sandi salah.")
        type("login_password", "rahasia123")
        scrollClick("Login")
        waitText("Halo, Dewi")
        waitDesc("status laporan baru")
        shot("beranda_notifikasi")
        compose.onAllNodesWithContentDescription("status laporan baru", substring = true).onFirst().performClick()
        waitText("UR menuju lokasi", substring = true)
        shot("laporan_saya_status")
        click("Mamalia Besar")
        waitText("Unit Respon Gajah ditugaskan", substring = true)
        shot("detail_warga_ditugaskan")

        // SOS terakhir: layar ini punya animasi denyut tanpa henti (uji tidak bisa "idle" sesudahnya).
        androidx.test.espresso.Espresso.pressBack()
        waitDesc("Kontak darurat dan SOS")
        compose.onNodeWithContentDescription("Kontak darurat dan SOS").performClick()
        waitText("Tahan 3 detik", substring = true)
        shot("sos")
    }
}
