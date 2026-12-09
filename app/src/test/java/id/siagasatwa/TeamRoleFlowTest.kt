package id.siagasatwa

import android.Manifest
import android.app.Application
import android.util.Log
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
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
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import id.siagasatwa.core.data.repository.ReportRepository
import id.siagasatwa.core.model.AnimalGroup
import id.siagasatwa.core.model.EventType
import id.siagasatwa.core.model.GeoPoint
import id.siagasatwa.core.model.ReportDraft
import id.siagasatwa.core.model.RiskLevel
import kotlinx.coroutines.runBlocking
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
 * Uji alur 3 role (Petugas Posko → Tim Lapangan 1 akun = 1 tim → Petugas lihat hasil penanganan):
 * Petugas tambah tim dengan email → tugaskan laporan → akun email tim daftar & otomatis masuk
 * ruang kerja Tim Lapangan → Berangkat → Tiba → Selesai (+ hasil) → tab Peta & Akun Tim →
 * Petugas login kembali dan melihat hasil penanganan lapangan.
 */
@OptIn(ExperimentalTestApi::class)
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, sdk = [34], qualifiers = "w390dp-h844dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TeamRoleFlowTest {
    @get:Rule(order = 0) val hilt = HiltAndroidRule(this)
    @get:Rule(order = 1) val compose = createEmptyComposeRule()

    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var reportRepository: ReportRepository
    private var scenario: ActivityScenario<MainActivity>? = null

    @Before
    fun setUp() {
        hilt.inject()
        val app = ApplicationProvider.getApplicationContext<Application>()
        WorkManagerTestInitHelper.initializeTestWorkManager(
            app,
            Configuration.Builder().setExecutor(SynchronousExecutor()).setWorkerFactory(workerFactory).setMinimumLoggingLevel(Log.DEBUG).build(),
        )
        shadowOf(app).grantPermissions(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.CAMERA,
            Manifest.permission.POST_NOTIFICATIONS,
        )
        runBlocking {
            reportRepository.submit(
                ReportDraft(
                    eventType = EventType.CROP_RAID,
                    animalGroup = AnimalGroup.REPTILE_OTHER,
                    userUrgency = RiskLevel.DARURAT,
                    description = "Ular masuk pekarangan rumah warga",
                ),
                GeoPoint(-7.289, 112.748, 8f),
            )
        }
        scenario = ActivityScenario.launch(MainActivity::class.java)
    }

    @After
    fun tearDown() { scenario?.close() }

    private fun waitText(text: String, substring: Boolean = false, timeout: Long = 15_000) =
        compose.waitUntil(timeout) {
            compose.onAllNodesWithText(text, substring = substring, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }

    private fun click(text: String, substring: Boolean = false) {
        waitText(text, substring)
        compose.onAllNodesWithText(text, substring = substring, useUnmergedTree = true).onFirst().performClick()
    }

    private fun scrollClick(text: String, substring: Boolean = false) {
        waitText(text, substring)
        val node = compose.onAllNodesWithText(text, substring = substring).onFirst()
        runCatching { node.performScrollTo() }
        node.performClick()
    }

    private fun lazyScrollClick(text: String, substring: Boolean = false) {
        compose.waitUntil(15_000) {
            compose.onAllNodes(hasScrollToIndexAction()).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToNode(hasText(text, substring = substring))
        compose.onAllNodesWithText(text, substring = substring).onFirst().performClick()
    }

    private fun type(tag: String, value: String) {
        compose.waitUntil(15_000) { compose.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag(tag).performTextClearance()
        compose.onNodeWithTag(tag).performTextInput(value)
    }

    @Test
    fun officerAssignsAndFieldTeamCompletesTask() {
        // 1. Petugas daftar & klaim peran Petugas
        click("MULAI")
        click("Belum punya akun?", substring = true)
        waitText("Buat akun baru")
        type("register_name", "Koordinator Posko")
        type("register_email", "posko@bksda.id")
        type("register_password", "petugas2026")
        scrollClick("Register")

        waitText("IZIN & PRIVASI")
        scrollClick("Masuk sebagai Petugas")
        type("officer_code", "BKSDA-WK-2026")
        scrollClick("Masuk")
        waitText("Inbox Petugas")

        // 2. Petugas buka tab Akun → CRUD Tim: Create, Update, & Delete (mulai kosong tanpa tim simulasi)
        click("Akun")
        waitText("Akun Petugas")
        waitText("Belum ada tim respons", substring = true)

        scrollClick("Tambah tim")
        waitText("Tambah tim respons")
        type("team_name", "Damkar SBY")
        type("team_detail", "5 personel")
        type("team_email", "damkar.sby@example.com")
        scrollClick("Pakai lokasi GPS saat ini sebagai posko")
        click("Simpan")
        waitText("Akun tim: damkar.sby@example.com")

        // Tambah tim kedua untuk diuji hapus
        scrollClick("Tambah tim")
        waitText("Tambah tim respons")
        type("team_name", "Tim Patroli")
        type("team_detail", "3 personel")
        click("Simpan")
        waitText("Tim Patroli")

        // Update tim pertama (ubah nama & keterangan)
        compose.waitUntil(15_000) {
            compose.onAllNodesWithContentDescription("Edit Damkar SBY").fetchSemanticsNodes().isNotEmpty()
        }
        val editBtn = compose.onAllNodesWithContentDescription("Edit Damkar SBY").onFirst()
        runCatching { editBtn.performScrollTo() }
        editBtn.performClick()
        waitText("Edit tim respons")
        type("edit_team_name", "Damkar Surabaya")
        type("edit_team_detail", "6 personel · evakuasi")
        click("Simpan")
        waitText("Damkar Surabaya")
        waitText("6 personel · evakuasi")

        // Delete tim kedua (dengan konfirmasi)
        val delBtn = compose.onAllNodesWithContentDescription("Hapus Tim Patroli").onFirst()
        runCatching { delBtn.performScrollTo() }
        delBtn.performClick()
        waitText("Hapus Tim Patroli?")
        click("Hapus")
        compose.waitUntil(15_000) {
            compose.onAllNodesWithText("Tim Patroli", useUnmergedTree = true).fetchSemanticsNodes().isEmpty()
        }

        // 3. Petugas kembali ke Inbox → buka laporan nyata → Tugaskan ke Damkar Surabaya (ETA otomatis)
        click("Inbox")
        waitText("Inbox Petugas")
        lazyScrollClick("Reptil & Lain", substring = true)
        waitText("Bukti & identifikasi")
        click("Tugaskan")
        waitText("Pilih tim")
        waitText("dari posisi tim")
        scrollClick("Damkar Surabaya")
        click("TUGASKAN TIM")
        waitText("Tim ditugaskan")
        scrollClick("Kembali ke inbox")
        waitText("Inbox Petugas")

        // Cek pin tim di Peta Laporan Petugas
        click("Peta")
        waitText("Peta Laporan")
        scrollClick("Tim")
        waitText("DS")

        // Petugas keluar
        click("Akun")
        scrollClick("Keluar dari akun")
        click("Keluar")
        waitText("Login ke akunmu")

        // 4. Tim Lapangan daftar pakai email tim → otomatis masuk ruang kerja Tim Lapangan!
        click("Belum punya akun?", substring = true)
        waitText("Buat akun baru")
        type("register_name", "Regu Damkar SBY")
        type("register_email", "damkar.sby@example.com")
        type("register_password", "damkar2026")
        scrollClick("Register")

        waitText("Damkar Surabaya")
        waitText("Tugas baru")
        waitText("Reptil & Lain", substring = true)

        // 5. Progres bertahap: Berangkat → Tiba → Selesai + hasil penanganan
        click("Berangkat ke lokasi")
        waitText("Tim menuju lokasi")

        click("Tiba di lokasi")
        waitText("Tim tiba di lokasi")

        click("Selesaikan tugas")
        waitText("Instruksi Petugas Posko")
        click("Selesai ditangani")
        waitText("Pilih hasil penanganan di lapangan:")
        click("Satwa dievakuasi")
        click("Selesaikan")
        waitText("Tugas selesai ditangani")
        waitText("Satwa dievakuasi")

        // 6. Cek tab Peta & Akun Tim
        compose.onAllNodesWithText("Kembali ke daftar tugas", useUnmergedTree = true)
        androidx.test.espresso.Espresso.pressBack()
        waitText("Damkar Surabaya")
        click("Peta")
        waitText("Peta Tugas · DS")
        click("Akun")
        waitText("SIAGASATWA · TIM LAPANGAN")
        click("Edit")
        waitText("Edit akun tim")
        type("team_account_phone", "0812 9988 7766")
        type("team_account_domicile", "Surabaya Timur")
        click("Simpan")
        waitText("0812 9988 7766")
        waitText("Surabaya Timur")
        scrollClick("Keluar dari akun")
        click("Keluar")
        waitText("Login ke akunmu")

        // 7. Petugas login kembali dan melihat hasil penanganan dari Tim Lapangan
        type("login_email", "posko@bksda.id")
        type("login_password", "petugas2026")
        scrollClick("Login")
        waitText("Inbox Petugas")
        lazyScrollClick("Reptil & Lain", substring = true)
        waitText("Hasil penanganan Tim Lapangan")
        waitText("Satwa dievakuasi")
    }
}
