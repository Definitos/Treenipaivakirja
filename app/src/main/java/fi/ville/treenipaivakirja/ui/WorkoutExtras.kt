package fi.ville.treenipaivakirja.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fi.ville.treenipaivakirja.ExerciseGroup
import fi.ville.treenipaivakirja.PrKind
import fi.ville.treenipaivakirja.R
import fi.ville.treenipaivakirja.RestTimer
import fi.ville.treenipaivakirja.data.Workout
import fi.ville.treenipaivakirja.epley
import kotlinx.coroutines.delay
import java.time.LocalDate

private val Gold = Color(0xFFFFD54F)

private fun mmss(ms: Long): String {
    val total = ((ms + 999) / 1000).coerceAtLeast(0)
    return "%d:%02d".format(total / 60, total % 60)
}

// ---------- Lepoajastin ----------

/** Alalaidan lepoajastin. Näkyy vain kun lepo on käynnissä. */
@Composable
fun RestTimerBar(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val endAt by RestTimer.endAt.collectAsStateWithLifecycle()
    val total by RestTimer.total.collectAsStateWithLifecycle()
    val end = endAt ?: return

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(end) {
        while (true) {
            now = System.currentTimeMillis()
            delay(200)
        }
    }
    val left = (end - now).coerceAtLeast(0)
    val frac = if (total > 0) (left.toFloat() / total).coerceIn(0f, 1f) else 0f
    val shape = RoundedCornerShape(20.dp)

    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(CardBg2)
            .border(1.dp, AccentBrush, shape)
    ) {
        Row(
            Modifier.padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Timer, null, tint = Lime, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.rest), color = Muted, fontSize = 12.sp)
                Text(
                    mmss(left),
                    style = MaterialTheme.typography.titleLarge.copy(brush = AccentBrush),
                    fontWeight = FontWeight.ExtraBold
                )
            }
            TimerChip("−15") { RestTimer.adjust(context, -15) }
            Spacer(Modifier.width(6.dp))
            TimerChip("+15") { RestTimer.adjust(context, 15) }
            IconButton(onClick = { RestTimer.stop(context) }) {
                Icon(Icons.Filled.Close, stringResource(R.string.rest_skip), tint = Muted)
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(4.dp)
                .background(CardBg)
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(frac)
                    .background(AccentBrush)
            )
        }
    }
}

@Composable
private fun TimerChip(text: String, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(CardBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) { Text(text, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp) }
}

// ---------- Treenin yhteenveto ----------

/** Päivän treenin tunnusluvut (vain työsarjat, paitsi kesto joka lasketaan kaikista sarjoista). */
data class WorkoutSummary(
    val durationMs: Long?,
    val exercises: Int,
    val sets: Int,
    val warmups: Int,
    val reps: Int,
    val volumeKg: Double,
    val prCount: Int
)

/**
 * Treenin kokonaiskesto: aloituksesta (Aloita treeni tai ensimmäinen sarja) lopetukseen
 * (Lopeta treeni). Käynnissä olevalle tämän päivän treenille kesto tähän hetkeen asti.
 * Vanhoille päiville ilman kelloa: ensimmäisestä sarjasta viimeiseen.
 */
fun workoutDuration(w: Workout?, groups: List<ExerciseGroup>, isToday: Boolean, now: Long): Long? {
    val times = groups.flatMap { it.sets }.map { it.createdAt }
    if (w != null) {
        val end = w.endedAt ?: if (isToday) now else (times.maxOrNull() ?: w.startedAt)
        return (end - w.startedAt).coerceAtLeast(0)
    }
    return if (times.size >= 2) times.max() - times.min() else null
}

fun formatDuration(ms: Long): String {
    val totalMin = ms / 60_000
    return if (totalMin >= 60) "%d:%02d h".format(totalMin / 60, totalMin % 60) else "$totalMin min"
}

fun summarize(groups: List<ExerciseGroup>, durationMs: Long?): WorkoutSummary {
    val all = groups.flatMap { it.sets }
    val work = groups.flatMap { it.working }
    return WorkoutSummary(
        durationMs = durationMs?.takeIf { it >= 60_000 },
        exercises = groups.count { it.sets.isNotEmpty() },
        sets = work.size,
        warmups = all.size - work.size,
        reps = work.sumOf { it.reps },
        volumeKg = work.sumOf { it.weight * it.reps },
        prCount = groups.sumOf { it.prs.size }
    )
}

private fun durationText(ms: Long): String = formatDuration(ms)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutSummarySheet(day: LocalDate, groups: List<ExerciseGroup>, durationMs: Long?, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val sum = remember(groups, durationMs) { summarize(groups, durationMs) }
    val done = groups.filter { it.working.isNotEmpty() }
    val failShort = stringResource(R.string.failure_short)
    val unit = LocalUnit.current

    // Jaettava tekstiversio
    val title = stringResource(R.string.summary_title)
    val dateLabel = day.longLabel()
    val lines = done.map { g ->
        val best = g.working.maxBy { epley(it.weight, it.reps) }
        val sets = g.working.joinToString(" · ") { "${num(unit.fromKg(it.weight))}×${if (it.reps == 0) failShort else it.reps}" }
        Triple(g, best, sets)
    }
    val prLabelW = stringResource(R.string.pr_weight)
    val prLabelE = stringResource(R.string.pr_e1rm)
    val shareText = buildString {
        appendLine("$title – $dateLabel")
        sum.durationMs?.let { appendLine("⏱ ${durationText(it)}") }
        appendLine("${sum.sets} ${context.getString(R.string.sets).lowercase()} · ${num(unit.fromKg(sum.volumeKg))} ${unit.label}")
        appendLine()
        lines.forEach { (g, _, sets) ->
            val prs = g.working.mapNotNull { g.prs[it.id] }
            append("${g.exercise.name}: $sets ${unit.label}")
            if (prs.isNotEmpty()) append(" 🏆")
            appendLine()
        }
        appendLine()
        append(context.getString(R.string.app_name))
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Bg
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column {
                Text(stringResource(R.string.summary_title), color = Lime, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                Text(dateLabel, color = Color.White, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.headlineSmall)
            }

            if (done.isEmpty()) {
                Text(stringResource(R.string.summary_empty), color = Muted)
                return@Column
            }

            val shape = RoundedCornerShape(22.dp)
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(CardBg)
                    .border(1.dp, AccentBrush, shape)
                    .padding(vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row {
                    BigStat(stringResource(R.string.duration), sum.durationMs?.let(::durationText) ?: "–", Modifier.weight(1f))
                    BigStat(stringResource(R.string.exercises), sum.exercises.toString(), Modifier.weight(1f))
                    BigStat(stringResource(R.string.sets), sum.sets.toString(), Modifier.weight(1f))
                }
                Row {
                    BigStat(stringResource(R.string.reps), sum.reps.toString(), Modifier.weight(1f))
                    BigStat(stringResource(R.string.volume), wt(sum.volumeKg), Modifier.weight(1f))
                    BigStat(stringResource(R.string.records), sum.prCount.toString(), Modifier.weight(1f))
                }
            }
            if (sum.warmups > 0) {
                Text(stringResource(R.string.summary_warmups, sum.warmups), color = Muted, fontSize = 12.sp)
            }

            // Ennätykset
            val prRows = done.flatMap { g -> g.working.mapNotNull { s -> g.prs[s.id]?.let { Triple(g.exercise.name, s, it) } } }
            if (prRows.isNotEmpty()) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Gold.copy(alpha = 0.10f))
                        .border(1.dp, Gold.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.EmojiEvents, null, tint = Gold, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.new_records), color = Gold, fontWeight = FontWeight.Bold)
                    }
                    prRows.forEach { (name, s, kind) ->
                        Row {
                            Text(name, color = Color.White, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${wt(s.weight)} × ${s.reps}  ·  ${if (kind == PrKind.WEIGHT) prLabelW else prLabelE}",
                                color = Gold, fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            // Liikkeittäin
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(CardBg)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                lines.forEachIndexed { i, (g, best, sets) ->
                    if (i > 0) HorizontalDivider(color = CardBg2)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(g.exercise.name, color = Color.White, fontWeight = FontWeight.SemiBold)
                            Text("$sets ${unit.label}", color = Muted, fontSize = 13.sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(wt(g.working.sumOf { it.weight * it.reps }), color = Lime, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(
                                stringResource(R.string.best_set, wt(best.weight), if (best.reps == 0) failShort else best.reps.toString()),
                                color = Muted, fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        context.startActivity(
                            Intent.createChooser(
                                Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, shareText),
                                null
                            )
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Share, null, tint = Cyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.share), color = Color.White)
                }
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = Color.Black),
                    modifier = Modifier.weight(1f)
                ) { Text(stringResource(R.string.done), fontWeight = FontWeight.Bold) }
            }
        }
    }
}
