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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import id.siagasatwa.core.ui.component.formatCoord
import id.siagasatwa.core.ui.component.formatRelative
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.siagasatwa.core.model.ResponseTeam
import id.siagasatwa.core.ui.component.OutlinePillButton
import id.siagasatwa.core.ui.theme.ActionPink
import id.siagasatwa.core.ui.theme.ForestGreen
import id.siagasatwa.core.ui.theme.Ink
import id.siagasatwa.core.ui.theme.PinkDeep
import id.siagasatwa.core.ui.theme.SurfaceMuted
import id.siagasatwa.core.ui.theme.TintLime
import id.siagasatwa.core.ui.theme.TintPeach
import id.siagasatwa.core.ui.theme.TintPink
import id.siagasatwa.core.ui.theme.TintSage

private val Muted = Color(0xFF53564E)
private val HeaderCard = Color(0xFF376849)

/** 18 — Akun Petugas: profil, akses, ringkasan inbox, kelola tim respons, keluar. */
@Composable
fun OfficerAccountScreen(onLoggedOut: () -> Unit, viewModel: OfficerAccountViewModel = hiltViewModel()) {
    val user by viewModel.user.collectAsStateWithLifecycle()
    val counts by viewModel.counts.collectAsStateWithLifecycle()
    val teams by viewModel.teams.collectAsStateWithLifecycle()
    var confirm by remember { mutableStateOf(false) }
    var showAddTeam by remember { mutableStateOf(false) }
    var editingTeam by remember { mutableStateOf<ResponseTeam?>(null) }
    var deletingTeam by remember { mutableStateOf<ResponseTeam?>(null) }

    Column(Modifier.fillMaxSize().background(SurfaceMuted)) {
        Column(
            Modifier.fillMaxWidth().background(ForestGreen).statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                "SIAGASATWA · PETUGAS", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = Color.White, modifier = Modifier.background(HeaderCard, RoundedCornerShape(15.dp)).padding(horizontal = 12.dp, vertical = 6.dp),
            )
            Text("Akun Petugas", style = MaterialTheme.typography.headlineMedium, color = Color.White)
        }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
            Column(
                Modifier.fillMaxWidth().background(ForestGreen, RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
                    .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Profil dan akses penanganan laporan warga.", style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp), color = TintSage)
                Row(
                    Modifier.fillMaxWidth().background(HeaderCard, RoundedCornerShape(20.dp)).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(Modifier.size(56.dp, 48.dp).background(TintSage, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                        Text(user?.initials ?: "BK", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = ForestGreen)
                    }
                    Column {
                        Text(user?.name ?: "Petugas BKSDA", style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp), color = Color.White)
                        Text(
                            listOfNotNull("Ruang kerja BKSDA", user?.email).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall, color = TintSage,
                        )
                    }
                }
            }
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Akses petugas", style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp), color = Ink, modifier = Modifier.padding(top = 4.dp))
            Column(Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(21.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Access("Wilayah kerja", "Seluruh wilayah Indonesia")
                HorizontalDivider(color = Color(0xFFE8EAE2))
                Access("Penanganan laporan", "Verifikasi laporan dan tugaskan tim respons")
                HorizontalDivider(color = Color(0xFFE8EAE2))
                Access("Akses lokasi", "Koordinat presisi hanya untuk petugas")
            }
            Text("Ringkasan inbox", style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp), color = Ink, modifier = Modifier.padding(top = 8.dp))
            Text("Status laporan di ruang kerja petugas.", style = MaterialTheme.typography.bodySmall, color = Muted)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Stat(counts.actionable, "Perlu tindakan", TintPink, PinkDeep, PinkDeep, Modifier.weight(1f))
                Stat(counts.verified, "Terverifikasi", Color.White, ForestGreen, Muted, Modifier.weight(1f))
                Stat(counts.assigned, "Ditugaskan", Color.White, ForestGreen, Muted, Modifier.weight(1f))
            }

            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Tim respons", style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp), color = Ink)
                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(TintPink)
                        .clickable(role = Role.Button) { showAddTeam = true }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = PinkDeep, modifier = Modifier.size(16.dp))
                    Text("Tambah tim", style = MaterialTheme.typography.labelMedium, color = PinkDeep)
                }
            }
            Text("Kelola tim respons (tambah, edit, hapus). Isi email akun tim agar regu bisa login sebagai Tim Lapangan.", style = MaterialTheme.typography.bodySmall, color = Muted)
            Column(
                Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(21.dp)).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (teams.isEmpty()) {
                    Text(
                        "Belum ada tim respons. Tekan \"+ Tambah tim\" untuk membuat tim baru.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted,
                    )
                }
                teams.forEachIndexed { idx, team ->
                    if (idx > 0) HorizontalDivider(color = Color(0xFFE8EAE2))
                    TeamRow(
                        team = team,
                        onEdit = { editingTeam = team },
                        onDelete = { deletingTeam = team },
                    )
                }
            }

            OutlinePillButton("Keluar dari akun", onClick = { confirm = true }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
        }
        }
    }
    if (showAddTeam) {
        AddTeamDialog(
            onDismiss = { showAddTeam = false },
            onSave = { name, detail, email, useGps ->
                viewModel.addTeam(name, detail, email, useGps)
                showAddTeam = false
            },
        )
    }
    editingTeam?.let { target ->
        EditTeamDialog(
            team = target,
            onDismiss = { editingTeam = null },
            onSave = { name, detail, email, locAction ->
                viewModel.updateTeam(target.id, name, detail, email, locAction)
                editingTeam = null
            },
        )
    }
    deletingTeam?.let { target ->
        AlertDialog(
            containerColor = Color.White,
            onDismissRequest = { deletingTeam = null },
            title = { Text("Hapus ${target.label}?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "Tim ini akan dihapus dari daftar penugasan. Laporan lama yang sudah ditugaskan tetap tersimpan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted,
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.removeTeam(target.id); deletingTeam = null }) {
                    Text("Hapus", color = PinkDeep, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingTeam = null }) { Text("Batal", color = Ink) }
            },
        )
    }
    if (confirm) {
        AlertDialog(
            containerColor = Color.White,
            onDismissRequest = { confirm = false },
            title = { Text(style = MaterialTheme.typography.titleLarge, text = "Keluar dari akun petugas?") },
            confirmButton = { TextButton(onClick = { confirm = false; viewModel.logout(onLoggedOut) }) { Text("Keluar", color = PinkDeep) } },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Batal", color = Ink) } },
        )
    }
}

@Composable
private fun TeamRow(team: ResponseTeam, onEdit: () -> Unit, onDelete: () -> Unit) {
    val tint = when (team.id) {
        ResponseTeam.VILLAGE.id -> TintLime
        ResponseTeam.ELEPHANT_UNIT.id -> TintPeach
        ResponseTeam.BKSDA.id -> TintPink
        else -> TintSage
    }
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(40.dp).background(tint, CircleShape), contentAlignment = Alignment.Center) {
            Text(team.code, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold), color = Ink)
        }
        Column(Modifier.weight(1f)) {
            Text(team.label, style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp), color = Ink)
            Text(team.detail, style = MaterialTheme.typography.bodySmall, color = Muted)
            Text(
                team.accountEmail?.takeIf { it.isNotBlank() }?.let { "Akun tim: $it" } ?: "Belum ada email login tim",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                color = if (!team.accountEmail.isNullOrBlank()) ForestGreen else Muted,
            )
            val locInfo = if (team.hasLocation) {
                val place = team.locationLabel ?: "${formatCoord(team.lat!!)}, ${formatCoord(team.lng!!)}"
                val updated = team.locationUpdatedAtMillis?.let { " · ${formatRelative(it)}" }.orEmpty()
                "Posisi: $place$updated"
            } else {
                "Posisi tim otomatis terdeteksi saat tim login"
            }
            Text(
                locInfo,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                color = if (team.hasLocation) Color(0xFF1D63B8) else Muted,
            )
        }
        IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Rounded.Edit, contentDescription = "Edit ${team.label}", tint = ForestGreen, modifier = Modifier.size(18.dp))
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus ${team.label}", tint = PinkDeep, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun EditTeamDialog(
    team: ResponseTeam,
    onDismiss: () -> Unit,
    onSave: (name: String, detail: String, email: String?, locationAction: TeamLocationAction) -> Unit,
) {
    var name by remember { mutableStateOf(team.label) }
    var detail by remember { mutableStateOf(team.detail) }
    var email by remember { mutableStateOf(team.accountEmail.orEmpty()) }
    var locAction by remember { mutableStateOf(TeamLocationAction.KEEP) }
    val previewCode = remember(name) {
        if (name.trim() == team.label) team.code else ResponseTeam.generateCode(name)
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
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
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Edit tim respons", style = MaterialTheme.typography.titleLarge, color = Ink)
                    Box(Modifier.size(36.dp).background(TintSage, CircleShape), contentAlignment = Alignment.Center) {
                        Text(previewCode, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold), color = ForestGreen)
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(60) },
                    label = { Text("Nama tim") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ActionPink),
                    modifier = Modifier.fillMaxWidth().testTag("edit_team_name"),
                )
                OutlinedTextField(
                    value = detail,
                    onValueChange = { detail = it.take(80) },
                    label = { Text("Keterangan / anggota") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ActionPink),
                    modifier = Modifier.fillMaxWidth().testTag("edit_team_detail"),
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it.take(100) },
                    label = { Text("Email akun tim (opsional)") },
                    placeholder = { Text("Contoh: tim.desa@email.com") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ActionPink),
                    modifier = Modifier.fillMaxWidth().testTag("edit_team_email"),
                )
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(SurfaceMuted).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val statusText = when (locAction) {
                        TeamLocationAction.SET_CURRENT_GPS -> "Akan diperbarui ke lokasi GPS saat ini"
                        TeamLocationAction.CLEAR -> "Koordinat posko akan dihapus"
                        TeamLocationAction.KEEP -> if (team.hasLocation) "Posisi tersimpan: ${team.locationLabel ?: "GPS tim"}" else "Belum ada koordinat posko"
                    }
                    Text("Posisi posko / GPS tim", style = MaterialTheme.typography.labelMedium, color = Ink)
                    Text(statusText, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal), color = Muted)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            if (locAction == TeamLocationAction.SET_CURRENT_GPS) "✓ Pakai GPS ini" else "Pakai GPS saat ini",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(ForestGreen)
                                .clickable(role = Role.Button) {
                                    locAction = if (locAction == TeamLocationAction.SET_CURRENT_GPS) TeamLocationAction.KEEP else TeamLocationAction.SET_CURRENT_GPS
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                        if (team.hasLocation) {
                            Text(
                                if (locAction == TeamLocationAction.CLEAR) "✓ Hapus lokasi" else "Hapus lokasi",
                                style = MaterialTheme.typography.labelMedium,
                                color = PinkDeep,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(TintPink)
                                    .clickable(role = Role.Button) {
                                        locAction = if (locAction == TeamLocationAction.CLEAR) TeamLocationAction.KEEP else TeamLocationAction.CLEAR
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Batal", color = Ink) }
                    TextButton(
                        enabled = name.isNotBlank(),
                        onClick = { onSave(name, detail, email.trim().ifBlank { null }, locAction) },
                    ) {
                        Text("Simpan", color = if (name.isNotBlank()) PinkDeep else Muted, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun AddTeamDialog(
    onDismiss: () -> Unit,
    onSave: (name: String, detail: String, accountEmail: String?, useCurrentGps: Boolean) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var detail by remember { mutableStateOf("") }
    var accountEmail by remember { mutableStateOf("") }
    var useCurrentGps by remember { mutableStateOf(false) }
    val previewCode = remember(name) { ResponseTeam.generateCode(name) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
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
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Tambah tim respons", style = MaterialTheme.typography.titleLarge, color = Ink)
                    Box(Modifier.size(36.dp).background(TintSage, CircleShape), contentAlignment = Alignment.Center) {
                        Text(previewCode, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold), color = ForestGreen)
                    }
                }
                Text(
                    "Kode badge dibuat otomatis dari nama tim. Jarak & ETA dihitung otomatis dari posisi GPS tim.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted,
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(60) },
                    label = { Text("Nama tim") },
                    placeholder = { Text("Contoh: Damkar Surabaya") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ActionPink),
                    modifier = Modifier.fillMaxWidth().testTag("team_name"),
                )
                OutlinedTextField(
                    value = detail,
                    onValueChange = { detail = it.take(80) },
                    label = { Text("Keterangan / anggota") },
                    placeholder = { Text("Contoh: 5 personel · evakuasi reptil") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ActionPink),
                    modifier = Modifier.fillMaxWidth().testTag("team_detail"),
                )
                OutlinedTextField(
                    value = accountEmail,
                    onValueChange = { accountEmail = it.take(100) },
                    label = { Text("Email akun tim (opsional)") },
                    placeholder = { Text("Contoh: damkar.sby@email.com") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ActionPink),
                    modifier = Modifier.fillMaxWidth().testTag("team_email"),
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(SurfaceMuted)
                        .clickable(role = Role.Switch) { useCurrentGps = !useCurrentGps }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Pakai lokasi GPS saat ini sebagai posko", style = MaterialTheme.typography.labelMedium, color = Ink)
                        Text(
                            "Kalau dimatikan, posisi otomatis terisi saat HP Tim Lapangan login.",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                            color = Muted,
                        )
                    }
                    Switch(
                        checked = useCurrentGps,
                        onCheckedChange = { useCurrentGps = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = ActionPink),
                    )
                }
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Batal", color = Ink) }
                    TextButton(
                        enabled = name.isNotBlank(),
                        onClick = { onSave(name, detail, accountEmail.trim().ifBlank { null }, useCurrentGps) },
                    ) {
                        Text("Simpan", color = if (name.isNotBlank()) PinkDeep else Muted, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun Access(title: String, body: String) {
    Column {
        Text(title, style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp), color = Ink)
        Text(body, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal), color = Muted)
    }
}

@Composable
private fun Stat(n: Int, label: String, bg: Color, numberColor: Color, labelColor: Color, modifier: Modifier) {
    Column(modifier.background(bg, RoundedCornerShape(17.dp)).padding(12.dp)) {
        Text(n.toString(), style = MaterialTheme.typography.displaySmall.copy(fontSize = 28.sp), color = numberColor)
        Text(label, style = MaterialTheme.typography.labelSmall, color = labelColor)
    }
}
