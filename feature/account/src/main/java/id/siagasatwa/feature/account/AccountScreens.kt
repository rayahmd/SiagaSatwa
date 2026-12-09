package id.siagasatwa.feature.account

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.siagasatwa.core.data.auth.AuthRepository
import id.siagasatwa.core.data.auth.AuthResult
import id.siagasatwa.core.data.auth.AuthValidation
import id.siagasatwa.core.data.local.UserPreferences
import id.siagasatwa.core.data.repository.ReportRepository
import id.siagasatwa.core.model.DebugInfo
import id.siagasatwa.core.model.Report
import id.siagasatwa.core.model.UserAccount
import id.siagasatwa.core.ui.component.DangerPillButton
import id.siagasatwa.core.ui.component.HeaderTint
import id.siagasatwa.core.ui.component.InfoBox
import id.siagasatwa.core.ui.component.LabeledField
import id.siagasatwa.core.ui.component.OutlinePillButton
import id.siagasatwa.core.ui.component.SolidPillButton
import id.siagasatwa.core.ui.theme.ActionPink
import id.siagasatwa.core.ui.theme.Divider
import id.siagasatwa.core.ui.theme.ForestGreen
import id.siagasatwa.core.ui.theme.Ink
import id.siagasatwa.core.ui.theme.InkMuted
import id.siagasatwa.core.ui.theme.InkSubtle
import id.siagasatwa.core.ui.theme.PinkDeep
import id.siagasatwa.feature.report.list.ReportRow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AccountViewModel @Inject constructor(
    private val auth: AuthRepository,
    private val prefs: UserPreferences,
    repository: ReportRepository,
) : ViewModel() {
    val user = auth.currentUser.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val reports = repository.observeMine().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val anonymous = prefs.settings.map { it.anonymous }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    init {
        viewModelScope.launch { repository.refreshMine() }
    }

    fun setAnonymous(enabled: Boolean) = viewModelScope.launch { prefs.setAnonymous(enabled) }
    fun logout(done: () -> Unit) = viewModelScope.launch {
        auth.logout()
        done()
    }
}

/** 16 — Akun saya: identitas, 4 laporan terbaru, pengaturan anonim, keluar. */
@Composable
fun AccountScreen(
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onAllReports: () -> Unit,
    onOpenReport: (String) -> Unit,
    onLoggedOut: () -> Unit,
    viewModel: AccountViewModel = hiltViewModel(),
) {
    val user by viewModel.user.collectAsStateWithLifecycle()
    val reports by viewModel.reports.collectAsStateWithLifecycle()
    val anonymous by viewModel.anonymous.collectAsStateWithLifecycle()
    var confirmLogout by remember { mutableStateOf(false) }
    AccountContent(
        user = user,
        reports = reports,
        anonymous = anonymous,
        onBack = onBack,
        onEdit = onEdit,
        onAllReports = onAllReports,
        onOpenReport = onOpenReport,
        onAnonymous = viewModel::setAnonymous,
        onLogout = { confirmLogout = true },
    )
    if (confirmLogout) {
        AlertDialog(
            containerColor = Color.White,
            onDismissRequest = { confirmLogout = false },
            title = { Text(style = MaterialTheme.typography.titleLarge, text = "Keluar dari akun?") },
            text = { Text("Laporan yang belum terkirim tetap tersimpan dan dikirim otomatis saat ada sinyal.") },
            confirmButton = {
                TextButton(onClick = { confirmLogout = false; viewModel.logout(onLoggedOut) }) { Text("Keluar", color = PinkDeep) }
            },
            dismissButton = { TextButton(onClick = { confirmLogout = false }) { Text("Batal", color = Ink) } },
        )
    }
}

@Composable
fun AccountContent(
    user: UserAccount?,
    reports: List<Report>,
    anonymous: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onAllReports: () -> Unit,
    onOpenReport: (String) -> Unit,
    onAnonymous: (Boolean) -> Unit,
    onLogout: () -> Unit,
) {
    Column(Modifier.fillMaxSize().background(Color.White).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Akun saya", style = MaterialTheme.typography.headlineMedium, color = Ink)
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.Home, contentDescription = "Beranda", tint = ForestGreen)
            }
        }
        HorizontalDivider(color = Divider)
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Box(Modifier.fillMaxWidth().background(HeaderTint, RoundedCornerShape(24.dp)).padding(16.dp)) {
                    Column(Modifier.fillMaxWidth().padding(end = 76.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(user?.name ?: "—", style = MaterialTheme.typography.titleLarge, color = ForestGreen)
                        Text(user?.email.orEmpty(), style = MaterialTheme.typography.bodySmall, fontSize = 13.sp, color = InkSubtle)
                        Text(user?.phone?.ifBlank { null } ?: "Nomor telepon belum diisi", style = MaterialTheme.typography.bodySmall, fontSize = 13.sp, color = InkSubtle)
                        Text(user?.domicile?.ifBlank { null } ?: "Domisili belum diisi", style = MaterialTheme.typography.labelSmall, color = InkSubtle)
                    }
                    Text(
                        "Edit",
                        style = MaterialTheme.typography.labelMedium,
                        color = PinkDeep,
                        modifier = Modifier.align(Alignment.TopEnd).background(Color.White, CircleShape)
                            .clickable(role = Role.Button, onClick = onEdit).padding(horizontal = 22.dp, vertical = 10.dp),
                    )
                }
            }
            item {
                Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Laporan saya", style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp), color = Ink)
                        Text(
                            if (reports.isEmpty()) "Belum ada laporan" else "${minOf(4, reports.size)} laporan terbaru · status penanganan",
                            style = MaterialTheme.typography.bodySmall, color = InkMuted,
                        )
                    }
                    Text(
                        "Semua", style = MaterialTheme.typography.labelMedium, color = PinkDeep,
                        modifier = Modifier.clickable(role = Role.Button, onClick = onAllReports).padding(12.dp),
                    )
                }
            }
            items(reports.take(4), key = { it.id }) { r -> ReportRow(r) { onOpenReport(r.id) } }
            item {
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp).background(Color(0xFFF4F5F0), RoundedCornerShape(20.dp))
                        .clickable(role = Role.Switch) { onAnonymous(!anonymous) }.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Lapor sebagai anonim", style = MaterialTheme.typography.labelMedium, color = Ink)
                        Text("Nama & nomormu tidak dikirim ke petugas", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                    }
                    Switch(checked = anonymous, onCheckedChange = onAnonymous, colors = SwitchDefaults.colors(checkedTrackColor = ActionPink))
                }
            }
            item { DangerPillButton("Keluar dari akun", onClick = onLogout, modifier = Modifier.fillMaxWidth()) }
            DebugInfo.appCheckDebugToken?.let { token -> item { AppCheckTokenCard(token) } }
        }
    }
}

/** Build debug: token App Check HP ini, untuk didaftarkan di Firebase console (AI Gemini butuh ini). */
@Composable
private fun AppCheckTokenCard(token: String) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().padding(top = 8.dp).background(Color(0xFFF4F5F0), RoundedCornerShape(20.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text("Token App Check (debug)", style = MaterialTheme.typography.labelMedium, color = Ink)
        Text(
            "Daftarkan di Firebase console › App Check › Apps › Manage debug tokens agar AI Gemini aktif di HP ini.",
            style = MaterialTheme.typography.labelSmall, color = InkMuted,
        )
        SelectionContainer { Text(token, style = MaterialTheme.typography.bodySmall, color = ForestGreen) }
        Text(
            if (copied) "Tersalin" else "Salin token",
            style = MaterialTheme.typography.labelMedium, color = PinkDeep,
            modifier = Modifier.clickable(role = Role.Button) {
                clipboard.setText(AnnotatedString(token))
                copied = true
            }.padding(vertical = 8.dp),
        )
    }
}

data class EditState(
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val domicile: String = "",
    val nameError: String? = null,
    val emailError: String? = null,
    val phoneError: String? = null,
    val message: String? = null,
    val busy: Boolean = false,
    val saved: Boolean = false,
    val loaded: Boolean = false,
)

@HiltViewModel
class EditProfileViewModel @Inject constructor(private val auth: AuthRepository) : ViewModel() {
    private val _state = MutableStateFlow(EditState())
    val state: StateFlow<EditState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val u = auth.currentUser.first()
            if (u != null) _state.update { it.copy(name = u.name, email = u.email, phone = u.phone, domicile = u.domicile, loaded = true) }
        }
    }

    fun onName(v: String) = _state.update { it.copy(name = v, nameError = null, message = null) }
    fun onEmail(v: String) = _state.update { it.copy(email = v, emailError = null, message = null) }
    fun onPhone(v: String) = _state.update { it.copy(phone = v.filter { c -> c.isDigit() || c == ' ' || c == '+' }.take(18), phoneError = null, message = null) }
    fun onDomicile(v: String) = _state.update { it.copy(domicile = v.take(80), message = null) }

    fun save() {
        val s = _state.value
        val nameError = AuthValidation.name(s.name)
        val emailError = AuthValidation.email(s.email)
        val phoneError = AuthValidation.phone(s.phone)
        if (nameError != null || emailError != null || phoneError != null) {
            _state.update { it.copy(nameError = nameError, emailError = emailError, phoneError = phoneError) }
            return
        }
        _state.update { it.copy(busy = true, message = null) }
        viewModelScope.launch {
            when (val r = auth.updateProfile(s.name, s.email, s.phone, s.domicile)) {
                is AuthResult.Success -> _state.update { it.copy(busy = false, saved = true) }
                is AuthResult.Error -> _state.update { it.copy(busy = false, message = r.message) }
            }
        }
    }
}

/** 17 — Edit identitas. */
@Composable
fun EditProfileScreen(onClose: () -> Unit, onSaved: () -> Unit, viewModel: EditProfileViewModel = hiltViewModel()) {
    val s by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(s.saved) { if (s.saved) onSaved() }
    val focus = LocalFocusManager.current
    Column(
        Modifier.fillMaxSize().background(Color.White).statusBarsPadding().imePadding().navigationBarsPadding(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 22.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Edit identitas", style = MaterialTheme.typography.headlineMedium, color = Ink)
            IconButton(onClick = onClose, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = Ink)
            }
        }
        HorizontalDivider(color = Divider)
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Text(
                "Pastikan data kontakmu benar agar petugas dapat menghubungimu terkait laporan.",
                style = MaterialTheme.typography.bodySmall, fontSize = 13.sp, lineHeight = 20.sp, color = InkMuted,
            )
            LabeledField("Nama lengkap", s.name, viewModel::onName, "Masukkan nama lengkap", error = s.nameError, testTag = "edit_name")
            LabeledField("Email", s.email, viewModel::onEmail, "nama@email.com", keyboardType = KeyboardType.Email, error = s.emailError, testTag = "edit_email")
            LabeledField("Nomor telepon", s.phone, viewModel::onPhone, "0812 3456 7890", keyboardType = KeyboardType.Phone, error = s.phoneError, testTag = "edit_phone")
            LabeledField("Domisili", s.domicile, viewModel::onDomicile, "Desa, kecamatan, kabupaten", testTag = "edit_domicile",
                onIme = { focus.clearFocus() })
            InfoBox("Data kontak hanya untuk keperluan laporan.\nPengaturan anonim tetap mengikuti laporanmu.", Modifier.padding(top = 8.dp))
            Message(s.message)
            Column(Modifier.padding(top = 12.dp).heightIn(min = 0.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SolidPillButton("Simpan perubahan", onClick = { focus.clearFocus(); viewModel.save() }, loading = s.busy, enabled = s.loaded)
                Text(
                    "Perubahan berlaku untuk identitas akunmu.",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal),
                    color = InkMuted,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
        }
    }
}

@HiltViewModel
class OfficerCodeViewModel @Inject constructor(private val auth: AuthRepository) : ViewModel() {
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()
    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    fun submit(code: String, onSuccess: () -> Unit) {
        _busy.value = true
        _error.value = null
        viewModelScope.launch {
            when (val r = auth.claimOfficer(code)) {
                is AuthResult.Success -> onSuccess()
                is AuthResult.Error -> _error.value = r.message
            }
            _busy.value = false
        }
    }

    fun clear() { _error.value = null }
}

/**
 * Panel "Masuk sebagai Petugas" (muncul di bawah tautan pada layar Izin): kode akses dari koordinator
 * BKSDA mengaktifkan peran petugas.
 */
@Composable
fun OfficerCodePanel(onCancel: () -> Unit, onOfficer: () -> Unit, modifier: Modifier = Modifier, viewModel: OfficerCodeViewModel = hiltViewModel()) {
    var code by remember { mutableStateOf("") }
    val error by viewModel.error.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    Column(
        modifier.fillMaxWidth().background(HeaderTint, RoundedCornerShape(22.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Masuk sebagai Petugas", style = MaterialTheme.typography.titleMedium, color = ForestGreen)
        Text(
            "Masukkan kode akses petugas dari koordinator BKSDA. Koordinat presisi dan data pelapor hanya terbuka untuk petugas.",
            style = MaterialTheme.typography.bodySmall, color = InkMuted,
        )
        LabeledField("Kode petugas", code, { code = it; viewModel.clear() }, "Contoh: BKSDA-XXXX", error = error, testTag = "officer_code",
            imeAction = androidx.compose.ui.text.input.ImeAction.Done, onIme = { viewModel.submit(code, onOfficer) })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinePillButton("Batal", onClick = { viewModel.clear(); onCancel() }, modifier = Modifier.weight(1f))
            SolidPillButton("Masuk", onClick = { viewModel.submit(code, onOfficer) }, loading = busy, modifier = Modifier.weight(1f))
        }
    }
}
