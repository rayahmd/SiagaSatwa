package id.siagasatwa.feature.responder

import androidx.compose.foundation.background
import id.siagasatwa.core.ui.component.animatedTabColor
import id.siagasatwa.core.ui.component.tabBounce
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.siagasatwa.core.model.Report
import id.siagasatwa.core.model.ReportStatus
import id.siagasatwa.core.ui.component.RiskBadge
import id.siagasatwa.core.ui.component.TagChip
import id.siagasatwa.core.ui.component.formatDateTime
import id.siagasatwa.core.ui.theme.ActionPink
import id.siagasatwa.core.ui.theme.Divider
import id.siagasatwa.core.ui.theme.Ink
import id.siagasatwa.core.ui.theme.InkMuted
import id.siagasatwa.core.ui.theme.InkSubtle
import id.siagasatwa.core.ui.theme.Outline
import id.siagasatwa.core.ui.theme.PinkDeep
import id.siagasatwa.core.ui.theme.SiagaTheme
import id.siagasatwa.core.ui.theme.SurfaceMuted
import id.siagasatwa.core.ui.theme.TintLime
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

enum class OfficerTab { INBOX, MAP, ACCOUNT }

/** Navigasi bawah petugas: Inbox, Peta, Akun (layar 12, 13, 18). */
@Composable
fun OfficerBottomBar(current: OfficerTab?, onInbox: () -> Unit, onMap: () -> Unit, onAccount: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(Color.White).navigationBarsPadding()) {
        HorizontalDivider(color = Divider)
        Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
            NavItem(Icons.Rounded.Inbox, "Inbox", current == OfficerTab.INBOX, onInbox, Modifier.weight(1f))
            NavItem(Icons.Rounded.Map, "Peta", current == OfficerTab.MAP, onMap, Modifier.weight(1f))
            NavItem(Icons.Rounded.Person, "Akun", current == OfficerTab.ACCOUNT, onAccount, Modifier.weight(1f))
        }
    }
}

@Composable
private fun NavItem(icon: ImageVector, label: String, active: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val color = animatedTabColor(active)
    Column(
        modifier.heightIn(min = 56.dp).clickable(role = Role.Tab, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.tabBounce(active))
        Text(label, fontSize = 11.sp, style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp), color = color)
    }
}

/** Alasan menolak laporan (dipilih petugas, dikirim ke pelapor sebagai status "Tidak valid"). */
val RejectReasons = listOf("Foto/bukti kurang jelas", "Bukan satwa liar", "Laporan ganda", "Lokasi tidak sesuai", "Lainnya")

@Composable
fun RejectDialog(report: Report, onDismiss: () -> Unit, onReject: (String) -> Unit) {
    var choice by remember { mutableStateOf(RejectReasons.first()) }
    var other by remember { mutableStateOf("") }
    val reason = if (choice == "Lainnya") other.trim() else choice
    AlertDialog(
        containerColor = Color.White,
        onDismissRequest = onDismiss,
        title = { Text(style = MaterialTheme.typography.titleLarge, text = "Tolak laporan ${report.displayCode}?") },
        text = {
            Column(Modifier.selectableGroup()) {
                Text("Pelapor akan melihat status \"Tidak valid\" beserta alasannya.", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                RejectReasons.forEach { r ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 44.dp).selectable(selected = choice == r, role = Role.RadioButton) { choice = r },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = choice == r, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = ActionPink))
                        Text(r, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 8.dp))
                    }
                }
                if (choice == "Lainnya") {
                    OutlinedTextField(
                        value = other, onValueChange = { other = it.take(120) }, modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Tulis alasan") }, singleLine = true, shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ActionPink),
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = { onReject(reason) }, enabled = reason.isNotBlank()) { Text("Tolak", color = PinkDeep) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal", color = Ink) } },
    )
}

/** Bilah "urungkan" yang hilang sendiri setelah 6 detik. */
@Composable
fun UndoBar(notice: UndoNotice?, onUndo: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    if (notice == null) return
    LaunchedEffect(notice) {
        delay(6_000)
        onDismiss()
    }
    Row(
        modifier.fillMaxWidth().padding(16.dp).background(Ink, RoundedCornerShape(16.dp)).padding(start = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(notice.message, color = Color.White, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        TextButton(onClick = onUndo, modifier = Modifier.heightIn(min = 48.dp)) { Text("URUNGKAN", color = Color(0xFFF28DB0), style = MaterialTheme.typography.labelMedium) }
    }
}

/** Kartu laporan di inbox (layar 12). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InboxCard(
    r: Report,
    onOpen: () -> Unit,
    onVerify: () -> Unit,
    onAssign: () -> Unit,
    onReject: () -> Unit,
    onClose: () -> Unit,
    onReopen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Color.White)
            .clickable(role = Role.Button, onClickLabel = "Buka detail", onClick = onOpen)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            RiskBadge(r.riskLevel)
            Text("${formatDateTime(r.occurredAtMillis)} · ${r.displayCode}", style = MaterialTheme.typography.bodySmall, color = InkMuted)
        }
        Text(
            "${r.title} — ${r.eventType.label.lowercase()} ›",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        )
        Text(
            androidx.compose.ui.text.buildAnnotatedString {
                pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = Ink))
                append("Alasan: ")
                pop()
                append(r.rejectReason?.takeIf { r.status == ReportStatus.REJECTED } ?: r.riskReason)
            },
            style = MaterialTheme.typography.bodySmall, color = InkSubtle,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            r.topSpecies?.let {
                val label = if (it.isManual) it.species else "${it.species} · ${(it.confidence * 100).roundToInt()}%"
                TagChip(label, TintLime, SiagaTheme.status.observasiText)
            }
            TagChip(
                (r.uncertaintyM ?: r.gpsAccuracyM?.toDouble())?.let { "±${it.roundToInt()} m · " }.orEmpty() + r.locationLabel.removePrefix("Kec. "),
                SurfaceMuted,
            )
            r.assignment?.let { TagChip("Tim: ${it.team.code} · ±${it.team.etaMinutes} mnt", Color(0xFFE3EEDB), SiagaTheme.status.observasiText) }
        }
        when (r.status) {
            ReportStatus.SUBMITTED, ReportStatus.RECEIVED -> Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ActionButton("Verifikasi", ActionPink, Color.White, onVerify, Modifier.weight(1f))
                ActionButton("Tugaskan", Ink, Color.White, onAssign, Modifier.weight(1f))
                OutlineAction("Tolak", onReject, Modifier.weight(1f))
            }
            ReportStatus.VERIFIED -> StatusRow(r.status.label, "Tugaskan tim", onAssign)
            ReportStatus.HANDLED -> StatusRow("Ditugaskan · ${r.assignment?.team?.code ?: "tim"}", "Selesaikan", onClose)
            ReportStatus.EN_ROUTE -> StatusRow("${r.assignment?.team?.code ?: "Tim"} menuju lokasi", "Selesaikan", onClose)
            ReportStatus.ON_SITE -> StatusRow("${r.assignment?.team?.code ?: "Tim"} tiba di lokasi", "Selesaikan", onClose)
            ReportStatus.CLOSED, ReportStatus.REJECTED -> StatusRow(r.status.label, "Buka lagi", onReopen)
        }
    }
}

@Composable
fun ActionButton(text: String, bg: Color, fg: Color, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Button(
        onClick = onClick, enabled = enabled, modifier = modifier.height(48.dp), shape = CircleShape,
        colors = ButtonDefaults.buttonColors(containerColor = bg, contentColor = fg),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp),
    ) { Text(text, style = MaterialTheme.typography.labelMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), maxLines = 1) }
}

@Composable
fun OutlineAction(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = onClick, modifier = modifier.height(48.dp), shape = CircleShape,
        border = androidx.compose.foundation.BorderStroke(1.dp, Outline),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp),
    ) { Text(text, style = MaterialTheme.typography.labelMedium, color = Ink, maxLines = 1) }
}

@Composable
private fun StatusRow(label: String, action: String, onAction: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(SurfaceMuted, CircleShape).padding(start = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        TextButton(onClick = onAction, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(action, color = PinkDeep, style = MaterialTheme.typography.labelMedium)
            Icon(Icons.AutoMirrored.Rounded.ArrowForwardIos, contentDescription = null, tint = PinkDeep, modifier = Modifier.padding(start = 4.dp).size(12.dp))
        }
    }
}

/** Chip pil kecil di atas peta / header. */
@Composable
fun Pill(text: String, bg: Color, fg: Color, modifier: Modifier = Modifier, dot: Color? = null, onClick: (() -> Unit)? = null) {
    Row(
        modifier.background(bg, CircleShape).then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .heightIn(min = 36.dp).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        dot?.let { Box(Modifier.size(7.dp).background(it, CircleShape)) }
        Text(text, style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp), color = fg)
    }
}
