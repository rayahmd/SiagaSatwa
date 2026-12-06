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
import id.siagasatwa.core.data.local.SosDao
import id.siagasatwa.core.data.local.SosEventEntity
import id.siagasatwa.core.data.repository.ReportRepository
import id.siagasatwa.core.data.repository.TeamRepository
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
import javax.inject.Inject

@OptIn(ExperimentalTestApi::class)
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, sdk = [34], qualifiers = "w390dp-h844dp-xhdpi")
class OfficerNavigationTest {
    @get:Rule(order = 0) val hilt = HiltAndroidRule(this)
    @get:Rule(order = 1) val compose = createEmptyComposeRule()

    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var reportRepository: ReportRepository
    @Inject lateinit var teamRepository: TeamRepository
    @Inject lateinit var sosDao: SosDao
    private var scenario: ActivityScenario<MainActivity>? = null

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
        runBlocking {
            reportRepository.submit(
                ReportDraft(
                    eventType = EventType.CROP_RAID,
                    animalGroup = AnimalGroup.LARGE_MAMMAL,
                    userUrgency = RiskLevel.DARURAT,
                    description = "Uji navigasi petugas",
                ),
                GeoPoint(-5.0288, 105.7745, 8f),
            )
            teamRepository.addTeam("Tim Uji", "4 personel")
            sosDao.insert(
                SosEventEntity(
                    id = "test-sos-1",
                    createdAt = System.currentTimeMillis(),
                    lat = -5.0312,
                    lng = 105.7718,
                    accuracyM = 8f,
                    delivered = true,
                    userName = "Warga Uji",
                    userPhone = "081200001111",
                    resolved = false,
                ),
            )
        }
        scenario = ActivityScenario.launch(MainActivity::class.java)
    }

    @After
    fun tearDown() { scenario?.close() }

    private fun waitText(text: String, substring: Boolean = false, timeout: Long = 10_000) =
        compose.waitUntil(timeout) { compose.onAllNodesWithText(text, substring = substring, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }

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

    private fun type(tag: String, value: String) {
        compose.waitUntil(10_000) { compose.onAllNodes(androidx.compose.ui.test.hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag(tag).performTextClearance()
        compose.onNodeWithTag(tag).performTextInput(value)
    }

    @Test
    fun officerCanAlwaysReturnToInboxFromEveryScreen() {
        // Masuk sebagai petugas
        click("MULAI")
        click("Belum punya akun?", substring = true)
        type("register_name", "Petugas Test")
        type("register_email", "petugas@test.id")
        type("register_password", "petugas2026")
        scrollClick("Register")
        waitText("IZIN & PRIVASI")
        scrollClick("Masuk sebagai Petugas")
        type("officer_code", "BKSDA-WK-2026")
        scrollClick("Masuk")
        waitText("Inbox Petugas")

        // 1. Inbox → Peta (bottom bar) → Inbox (bottom bar)
        click("Peta")
        waitText("Peta Laporan")
        click("Inbox")
        waitText("Inbox Petugas")

        // 2. Inbox → Akun (bottom bar) → Inbox (bottom bar)
        click("Akun")
        waitText("Akun Petugas")
        click("Inbox")
        waitText("Inbox Petugas")

        // 3. Inbox → 1 SOS aktif (buka Peta dengan filter SOS, restore=false) → Inbox (bottom bar)
        click("1 SOS aktif")
        waitText("Peta Laporan")
        click("Inbox")
        waitText("Inbox Petugas")

        // 4. Inbox → Detail laporan → tombol Kembali ke inbox
        compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Mamalia Besar", substring = true))
        click("Mamalia Besar", substring = true)
        waitText("Bukti & identifikasi")
        compose.onAllNodesWithContentDescription("Kembali ke inbox").onFirst().performClick()
        waitText("Inbox Petugas")

        // 5. Inbox → Detail laporan → Buka di peta → Inbox (bottom bar)
        compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Mamalia Besar", substring = true))
        click("Mamalia Besar", substring = true)
        waitText("Bukti & identifikasi")
        click("Buka di peta")
        waitText("Peta Laporan")
        click("Inbox")
        waitText("Inbox Petugas")

        // 6. Inbox → Peta → klik pin → Buka detail → Tugaskan tim → Submit → Kembali ke inbox → Peta lagi (harus Peta, bukan layar Tim ditugaskan!)
        click("Peta")
        waitText("Peta Laporan")
        compose.onAllNodesWithContentDescription("Darurat: Mamalia Besar", substring = true).onFirst().performClick()
        click("Buka detail")
        waitText("Bukti & identifikasi")
        click("Tugaskan", substring = true)
        waitText("Tugaskan Tim")
        click("TUGASKAN TIM")
        waitText("Tim ditugaskan")
        scrollClick("Kembali ke inbox")
        waitText("Inbox Petugas")

        // Pastikan tab Peta sekarang benar-benar buka Peta Laporan (bukan nyangkut di layar Tim ditugaskan!)
        click("Peta")
        waitText("Peta Laporan")
        click("Inbox")
        waitText("Inbox Petugas")
    }
}
