package id.siagasatwa.feature.responder

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.siagasatwa.core.model.ResponseTeam
import id.siagasatwa.core.ui.component.DangerPillButton
import id.siagasatwa.core.ui.component.formatCoord
import id.siagasatwa.core.ui.component.formatRelative
import id.siagasatwa.core.ui.theme.ActionPink
import id.siagasatwa.core.ui.theme.ForestGreen
import id.siagasatwa.core.ui.theme.Ink
import id.siagasatwa.core.ui.theme.PinkDeep
import id.siagasatwa.core.ui.theme.SiagaTheme
import id.siagasatwa.core.ui.theme.SurfaceMuted
import id.siagasatwa.core.ui.theme.TintPink
import id.siagasatwa.core.ui.theme.TintSage

private val TeamMuted = Color(0xFF53564E)
private val TeamHeaderCard = Color(0xFF376849)

/** Akun Tim Lapangan (1 Akun = 1 Tim): identitas tim, ringkasan tugas, dan keluar. */
@Composable
fun TeamAccountScreen(onLoggedOut: () -> Unit, viewModel: TeamAccountViewModel = hiltViewModel()) {
    val user by viewModel.user.collectAsStateWithLifecycle()
    val team by viewModel.team.collectAsStateWithLifecycle()
    val counts by viewModel.counts.collectAsStateWithLifecycle()
    val updatingLocation by viewModel.updatingLocation.collectAsStateWithLifecycle()
    val savingProfile by viewModel.savingProfile.collectAsStateWithLifecycle()
    val saveError by viewModel.saveError.collectAsStateWithLifecycle()
    var confirm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(SurfaceMuted)) {
        Column(
            Modifier.fillMaxWidth().background(ForestGreen).statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                "SIAGASATWA · TIM LAPANGAN",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = Color.White,
                modifier = Modifier.background(TeamHeaderCard, RoundedCornerShape(15.dp)).padding(horizontal = 12.dp, vertical = 6.dp),
            )
            Text("Akun Tim", style = MaterialTheme.typography.headlineMedium, color = Color.White)
        }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
            Box(
                Modifier.fillMaxWidth().background(ForestGreen, RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
                    .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 16.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth().background(TeamHeaderCard, RoundedCornerShape(20.dp)).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(Modifier.size(56.dp, 48.dp).background(TintSage, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                        Text(
                            team?.code ?: user?.initials ?: "TM",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = ForestGreen,
                        )
                    }
                    Column {
                        Text(team?.label ?: user?.name ?: "Tim Lapangan", style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp), color = Color.White)
                        val emailText = user?.email ?: team?.accountEmail
                        if (!emailText.isNullOrBlank()) {
                            Text(
                                emailText,
                                style = MaterialTheme.typography.bodySmall,
                                color = TintSage,
                            )
                        }
                    }
                }
            }
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Identitas tim", style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp), color = Ink)
                    Row(
                        Modifier
                            .clip(CircleShape)
                            .background(TintPink)
                            .clickable(role = Role.Button) {
                                viewModel.clearError()
                                editing = true
                            }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, tint = PinkDeep, modifier = Modifier.size(15.dp))
                        Text("Edit", style = MaterialTheme.typography.labelMedium, color = PinkDeep)
                    }
                }
                Column(Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(21.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    InfoRow("Nama tim", team?.label ?: user?.name ?: "—")
                    HorizontalDivider(color = Color(0xFFE8EAE2))
                    InfoRow("Kode singkat", team?.code ?: "—")
                    HorizontalDivider(color = Color(0xFFE8EAE2))
                    InfoRow("Email akun tim", user?.email ?: team?.accountEmail ?: "—")
                    HorizontalDivider(color = Color(0xFFE8EAE2))
                    InfoRow("No. telepon", user?.phone?.ifBlank { null } ?: "Belum diisi")
                    HorizontalDivider(color = Color(0xFFE8EAE2))
                    InfoRow("Wilayah / domisili", user?.domicile?.ifBlank { null } ?: "Belum diisi")
                    HorizontalDivider(color = Color(0xFFE8EAE2))
                    val locText = team?.takeIf { it.hasLocation }?.let { t ->
                        val label = t.locationLabel ?: "${formatCoord(t.lat!!)}, ${formatCoord(t.lng!!)}"
                        val whenText = t.locationUpdatedAtMillis?.let { " · ${formatRelative(it)}" }.orEmpty()
                        "$label$whenText"
                    } ?: "Belum tercatat (tekan tombol di bawah untuk kirim GPS)"
                    InfoRow("Posisi terakhir tim", locText)
                }
                ActionButton(
                    text = if (updatingLocation) "Memperbarui posisi GPS…" else "Perbarui posisi GPS tim",
                    bg = ForestGreen,
                    fg = Color.White,
                    onClick = viewModel::updateMyLocation,
                    enabled = !updatingLocation,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text("Ringkasan tugas", style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp), color = Ink, modifier = Modifier.padding(top = 8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TeamStat(counts.waiting, "Tugas baru", TintPink, PinkDeep, PinkDeep, Modifier.weight(1f))
                    TeamStat(counts.inProgress, "Berjalan", Color.White, ForestGreen, TeamMuted, Modifier.weight(1f))
                    TeamStat(counts.completed, "Selesai", Color.White, ForestGreen, TeamMuted, Modifier.weight(1f))
                }

                DangerPillButton("Keluar dari akun", onClick = { confirm = true }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            }
        }
    }

    if (editing) {
        EditTeamAccountDialog(
            initialLabel = team?.label ?: user?.name.orEmpty(),
            initialCode = team?.code.orEmpty(),
            initialPhone = user?.phone.orEmpty(),
            initialDomicile = user?.domicile.orEmpty(),
            saving = savingProfile,
            error = saveError,
            onDismiss = {
                viewModel.clearError()
                editing = false
            },
            onSave = { label, code, phone, domicile ->
                viewModel.saveAccount(label, code, phone, domicile) { editing = false }
            },
        )
    }

    if (confirm) {
        AlertDialog(
            containerColor = Color.White,
            onDismissRequest = { confirm = false },
            title = { Text(style = MaterialTheme.typography.titleLarge, text = "Keluar dari akun tim?") },
            confirmButton = { TextButton(onClick = { confirm = false; viewModel.logout(onLoggedOut) }) { Text("Keluar", color = PinkDeep) } },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Batal", color = Ink) } },
        )
    }
}

@Composable
private fun EditTeamAccountDialog(
    initialLabel: String,
    initialCode: String,
    initialPhone: String,
    initialDomicile: String,
    saving: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onSave: (label: String, code: String, phone: String, domicile: String) -> Unit,
) {
    var label by remember(initialLabel) { mutableStateOf(initialLabel) }
    var code by remember(initialCode) { mutableStateOf(initialCode) }
    var phone by remember(initialPhone) { mutableStateOf(initialPhone) }
    var domicile by remember(initialDomicile) { mutableStateOf(initialDomicile) }
    val previewCode = remember(label, code) {
        code.trim().uppercase().take(4).ifBlank { ResponseTeam.generateCode(label) }
    }

    Dialog(onDismissRequest = { if (!saving) onDismiss() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            shape = RoundedCornerShape(28.dp),
            color = Color.White,
            tonalElevation = 6.dp,
        ) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Edit akun tim", style = MaterialTheme.typography.titleLarge, color = Ink)
                    Box(Modifier.size(38.dp).background(TintSage, CircleShape), contentAlignment = Alignment.Center) {
                        Text(previewCode, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold), color = ForestGreen)
                    }
                }
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it.take(60) },
                    label = { Text("Nama tim") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ActionPink),
                    modifier = Modifier.fillMaxWidth().testTag("team_account_name"),
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.uppercase().filter { c -> c.isLetterOrDigit() }.take(4) },
                    label = { Text("Kode singkat (maks. 4 huruf)") },
                    placeholder = { Text(ResponseTeam.generateCode(label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ActionPink),
                    modifier = Modifier.fillMaxWidth().testTag("team_account_code"),
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.take(24) },
                    label = { Text("No. telepon") },
                    placeholder = { Text("Contoh: 0812 3456 7890") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ActionPink),
                    modifier = Modifier.fillMaxWidth().testTag("team_account_phone"),
                )
                OutlinedTextField(
                    value = domicile,
                    onValueChange = { domicile = it.take(80) },
                    label = { Text("Wilayah / domisili") },
                    placeholder = { Text("Contoh: Surabaya Timur") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ActionPink),
                    modifier = Modifier.fillMaxWidth().testTag("team_account_domicile"),
                )
                if (!error.isNullOrBlank()) {
                    Text(error, style = MaterialTheme.typography.bodySmall, color = SiagaTheme.status.daruratText)
                }
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.End) {
                    TextButton(enabled = !saving, onClick = onDismiss) { Text("Batal", color = Ink) }
                    TextButton(
                        enabled = !saving && label.isNotBlank(),
                        onClick = { onSave(label, code, phone, domicile) },
                    ) {
                        Text(
                            if (saving) "Menyimpan…" else "Simpan",
                            color = if (!saving && label.isNotBlank()) PinkDeep else TeamMuted,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoRow(title: String, body: String) {
    Column {
        Text(title, style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp), color = Ink)
        Text(body, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal), color = TeamMuted)
    }
}

@Composable
private fun TeamStat(n: Int, label: String, bg: Color, numberColor: Color, labelColor: Color, modifier: Modifier) {
    Column(modifier.background(bg, RoundedCornerShape(17.dp)).padding(12.dp)) {
        Text(n.toString(), style = MaterialTheme.typography.displaySmall.copy(fontSize = 28.sp), color = numberColor)
        Text(label, style = MaterialTheme.typography.labelSmall, color = labelColor)
    }
}
