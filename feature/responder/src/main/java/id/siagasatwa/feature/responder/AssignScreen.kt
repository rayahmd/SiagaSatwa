package id.siagasatwa.feature.responder

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.siagasatwa.core.location.GeoMath
import id.siagasatwa.core.model.Assignment
import id.siagasatwa.core.model.AssignmentInstructions
import id.siagasatwa.core.model.Report
import id.siagasatwa.core.model.ResponseTeam
import id.siagasatwa.core.ui.component.SolidPillButton
import id.siagasatwa.core.ui.component.StatusArt
import id.siagasatwa.core.ui.component.StatusIllustration
import id.siagasatwa.core.ui.component.formatClock
import id.siagasatwa.core.ui.component.riskColor
import id.siagasatwa.core.ui.theme.ActionPink
import id.siagasatwa.core.ui.theme.Divider
import id.siagasatwa.core.ui.theme.ForestGreen
import id.siagasatwa.core.ui.theme.Ink
import id.siagasatwa.core.ui.theme.InkMuted
import id.siagasatwa.core.ui.theme.Outline
import id.siagasatwa.core.ui.theme.SiagaTheme
import id.siagasatwa.core.ui.theme.SurfaceMuted
import id.siagasatwa.core.ui.theme.TintLime
import id.siagasatwa.core.ui.theme.TintPeach
import id.siagasatwa.core.ui.theme.TintPink
import id.siagasatwa.core.ui.theme.TintSage

/** 15 — Tugaskan tim: pilih tim, instruksi, catatan, peringatan warga 2 km. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AssignScreen(
    onBack: () -> Unit,
    onOpenMap: (String) -> Unit,
    onInbox: () -> Unit,
    viewModel: AssignViewModel = hiltViewModel(),
) {
    val report by viewModel.report.collectAsStateWithLifecycle()
    val teamOptions by viewModel.teamOptions.collectAsStateWithLifecycle()
    val form by viewModel.form.collectAsStateWithLifecycle()
    val preview by viewModel.alertPreview.collectAsStateWithLifecycle()
    val r = report ?: return
    val done = form.done
    if (done != null) {
        AssignedView(r, done, onOpenMap = { onOpenMap(r.id) }, onInbox = onInbox)
        return
    }
    Column(Modifier.fillMaxSize().background(SurfaceMuted).imePadding()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Column(
                Modifier.fillMaxWidth().background(ForestGreen, RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                    .statusBarsPadding().padding(start = 6.dp, end = 20.dp, top = 8.dp, bottom = 18.dp),
            ) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali ke detail laporan", tint = Color.White) }
                Column(Modifier.padding(start = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Tugaskan Tim", style = MaterialTheme.typography.displaySmall.copy(fontSize = 28.sp), color = Color.White)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            r.riskLevel.label.uppercase(), style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = Color.White, modifier = Modifier.background(riskColor(r.riskLevel), CircleShape).padding(horizontal = 9.dp, vertical = 3.dp),
                        )
                        Text(
                            "${r.title} · ${r.locationLabel.removePrefix("Kec. ")} · ${r.displayCode}",
                            style = MaterialTheme.typography.bodySmall, color = Color(0xFFD9EBD3), maxLines = 2,
                        )
                    }
                }
            }
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Label("Pilih tim")
                if (teamOptions.isEmpty()) {
                    Text(
                        "Belum ada tim respons. Tambahkan tim dulu di tab Akun Petugas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted,
                        modifier = Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(18.dp)).padding(14.dp),
                    )
                } else {
                    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        teamOptions.forEach { opt ->
                            TeamCard(opt, opt.team.id == form.team?.id) { viewModel.team(opt.team) }
                        }
                    }
                }
                Label("Instruksi")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssignmentInstructions.forEach { i ->
                        val on = i in form.instructions
                        Row(
                            Modifier.clip(CircleShape).background(if (on) Ink else Color.White).border(1.dp, if (on) Ink else Divider, CircleShape)
                                .toggleable(value = on, role = Role.Checkbox) { viewModel.toggleInstruction(i) }
                                .heightIn(min = 40.dp).padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (on) Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Text(i, style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp), color = if (on) Color.White else Ink)
                        }
                    }
                }
                Label("Catatan untuk tim", Modifier.padding(top = 4.dp))
                OutlinedTextField(
                    value = form.note, onValueChange = viewModel::note,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp),
                    placeholder = { Text("Contoh: masuk lewat jalan kebun sisi utara, warga sudah diamankan.", style = MaterialTheme.typography.bodySmall, color = InkMuted) },
                    textStyle = MaterialTheme.typography.bodyMedium, shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = Divider, focusedBorderColor = ActionPink,
                        unfocusedContainerColor = Color.White, focusedContainerColor = Color.White,
                    ),
                )
                Column(
                    Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(22.dp)).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth().toggleable(value = form.alertResidents, role = Role.Switch) { viewModel.alert(it) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Peringatan ke warga sekitar", style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp))
                            Text("Notifikasi ke HP warga radius 2 km, tanpa koordinat presisi", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                        }
                        Switch(checked = form.alertResidents, onCheckedChange = null, colors = SwitchDefaults.colors(checkedTrackColor = ActionPink))
                    }
                    if (form.alertResidents) {
                        Row(
                            Modifier.fillMaxWidth().background(SiagaTheme.status.daruratTint, RoundedCornerShape(16.dp)).padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(Modifier.size(32.dp).background(SiagaTheme.status.darurat, CircleShape), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Notifications, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                            val title = preview.substringBefore('\n')
                            val body = preview.substringAfter('\n', "")
                            Column {
                                Text(title, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = SiagaTheme.status.daruratText)
                                Text(body, style = MaterialTheme.typography.bodySmall, color = SiagaTheme.status.daruratText)
                            }
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = Divider)
        Box(Modifier.fillMaxWidth().background(Color.White).navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp)) {
            SolidPillButton("TUGASKAN TIM", onClick = viewModel::submit, loading = form.busy, enabled = form.team != null && teamOptions.isNotEmpty() && form.instructions.isNotEmpty())
        }
    }
}

@Composable
private fun Label(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp), modifier = modifier.padding(start = 4.dp))
}

@Composable
private fun TeamCard(option: TeamOption, selected: Boolean, onClick: () -> Unit) {
    val t = option.team
    val tint = when (t.id) {
        ResponseTeam.VILLAGE.id -> TintLime
        ResponseTeam.ELEPHANT_UNIT.id -> TintPeach
        ResponseTeam.BKSDA.id -> TintPink
        else -> TintSage
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color.White)
            .border(if (selected) 2.dp else 0.dp, if (selected) ActionPink else Color.Transparent, RoundedCornerShape(22.dp))
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(44.dp).background(tint, CircleShape), contentAlignment = Alignment.Center) {
            Text(t.code, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold), color = Ink)
        }
        Column(Modifier.weight(1f)) {
            Text(t.label, style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp))
            if (option.distanceM != null) {
                val place = t.locationLabel?.let { " · $it" }.orEmpty()
                Text(
                    "${GeoMath.formatDistance(option.distanceM)} dari TKP$place",
                    style = MaterialTheme.typography.bodySmall,
                    color = ForestGreen,
                )
            } else {
                Text(t.detail, style = MaterialTheme.typography.bodySmall, color = InkMuted)
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text("± ${option.etaMinutes} mnt", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold))
            Text(
                if (option.isDynamicEta) "dari posisi tim" else "perkiraan awal",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal, fontSize = 10.sp),
                color = if (option.isDynamicEta) ForestGreen else InkMuted,
            )
        }
    }
}

/** Status setelah penugasan: ringkasan dan linimasa. */
@Composable
private fun AssignedView(r: Report, a: Assignment, onOpenMap: () -> Unit, onInbox: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Color.White).statusBarsPadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.fillMaxWidth().background(TintLime, RoundedCornerShape(32.dp)), contentAlignment = Alignment.Center) {
            StatusIllustration(StatusArt.SENT, Modifier.size(170.dp, 142.dp))
        }
        Text("Tim ditugaskan", style = MaterialTheme.typography.displaySmall)
        Text(
            "${a.team.label} menuju lokasi ${r.title.lowercase()}. Perkiraan tiba ±${a.team.etaMinutes} menit.",
            style = MaterialTheme.typography.bodyMedium, color = InkMuted,
        )
        val ts = formatClock(a.assignedAtMillis)
        Step(true, "Laporan diverifikasi", ts)
        Step(true, "Tim ditugaskan: ${a.team.code}", ts)
        if (a.alertResidents) Step(true, "Peringatan dikirim ke warga radius 2 km", ts)
        Step(false, "Tim tiba di lokasi", "±${a.team.etaMinutes} mnt")
        Step(false, "Selesai", "")
        if (a.instructions.isNotEmpty()) {
            Text("Instruksi: ${a.instructions.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = InkMuted)
        }
        SolidPillButton("Lihat di peta", onClick = onOpenMap)
        androidx.compose.material3.OutlinedButton(
            onClick = onInbox, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = CircleShape,
            border = androidx.compose.foundation.BorderStroke(1.dp, Outline),
        ) { Text("Kembali ke inbox", style = MaterialTheme.typography.labelMedium, color = Ink) }
    }
}

@Composable
private fun Step(done: Boolean, label: String, trailing: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            Modifier.size(28.dp).background(if (done) Ink else Color.White, CircleShape).border(2.dp, if (done) Ink else Color(0xFFD9D9D3), CircleShape),
            contentAlignment = Alignment.Center,
        ) { if (done) Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp)) }
        Text(label, style = MaterialTheme.typography.labelMedium.copy(fontSize = 14.sp), color = if (done) Ink else InkMuted, modifier = Modifier.weight(1f))
        Text(trailing, style = MaterialTheme.typography.labelSmall, color = InkMuted)
    }
}
