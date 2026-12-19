package fi.ville.treenipaivakirja.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fi.ville.treenipaivakirja.ExerciseGroup
import fi.ville.treenipaivakirja.R
import fi.ville.treenipaivakirja.UpdateState
import fi.ville.treenipaivakirja.WorkoutViewModel
import fi.ville.treenipaivakirja.data.WorkoutSet
import fi.ville.treenipaivakirja.epley
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.text.input.ImeAction
import fi.ville.treenipaivakirja.repsRange
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.TextStyle as DayNameStyle
import fi.ville.treenipaivakirja.Backup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import android.widget.Toast
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.WindowInsets
import kotlinx.coroutines.delay
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.filled.Flag
import fi.ville.treenipaivakirja.RestTimer
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import android.Manifest
import fi.ville.treenipaivakirja.PrKind
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Switch
import androidx.compose.material.icons.filled.EmojiEvents

/** Lisäysdialogin esitäytöt (paino valitussa yksikössä). lockName = sarja olemassa olevaan liikkeeseen. */
data class AddPrefill(
    val name: String = "",
    val reps: String = "",
    val weight: String = "",
    val lockName: Boolean = false,
    val count: Int = 1
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DayScreen(vm: WorkoutViewModel, snackbar: SnackbarHostState) {
    val day by vm.selectedDay.collectAsStateWithLifecycle()
    val groups by vm.dayGroups.collectAsStateWithLifecycle()
    val trainingDays by vm.trainingDays.collectAsStateWithLifecycle()
    val exercises by vm.exercises.collectAsStateWithLifecycle()
    val templates by vm.templates.collectAsStateWithLifecycle()
    val unit = LocalUnit.current
    val context = LocalContext.current

    var dialog by remember { mutableStateOf<AddPrefill?>(null) }
    var showPicker by remember { mutableStateOf(false) }
    var showTemplates by remember { mutableStateOf(false) }
    var showSaveTemplate by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showSummary by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val restSeconds by vm.restSeconds.collectAsStateWithLifecycle()
    val timerRunning by RestTimer.endAt.collectAsStateWithLifecycle()
    val workout by vm.workout.collectAsStateWithLifecycle()
    val isToday = day == LocalDate.now()
    val ongoing = isToday && workout != null && workout?.endedAt == null

    // Treenikello: päivittyy kerran sekunnissa, kun treeni on käynnissä
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(ongoing) {
        while (ongoing) {
            now = System.currentTimeMillis()
            delay(1_000)
        }
    }
    val durationMs = workoutDuration(workout, groups, isToday, now)

    // Ilmoituslupa (Android 13+) pyydetään kerran, kun lepoajastin käynnistyy ensimmäisen kerran
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    fun startRest() {
        if (restSeconds <= 0) return
        if (Build.VERSION.SDK_INT >= 33 && !vm.notificationAsked &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            vm.notificationAsked = true
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        RestTimer.start(context, restSeconds)
    }

    // Ennätysilmoitus heti kuittauksen jälkeen
    LaunchedEffect(Unit) {
        vm.prEvents.collect { e ->
            val what = context.getString(if (e.kind == PrKind.WEIGHT) R.string.pr_weight else R.string.pr_e1rm)
            snackbar.showSnackbar(
                context.getString(R.string.pr_snackbar, e.exercise, "${num(unit.fromKg(e.weight))} ${unit.label} × ${e.reps}", what)
            )
        }
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = if (timerRunning != null) 190.dp else 100.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                DayHeader(
                    day = day,
                    onPrev = { vm.selectedDay.value = day.minusDays(1) },
                    onNext = { vm.selectedDay.value = day.plusDays(1) },
                    onToday = { vm.selectedDay.value = LocalDate.now() },
                    onPick = { showPicker = true },
                    onSettings = { showSettings = true }
                )
            }
            item { WeekStrip(day, trainingDays) { vm.selectedDay.value = it } }
            item { SummaryCard(groups, durationMs, ongoing, onClick = { showSummary = true }) }
            if (isToday && workout == null && groups.none { it.sets.isNotEmpty() }) {
                item {
                    Button(
                        onClick = { vm.startWorkout() },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.PlayArrow, null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.start_workout), fontWeight = FontWeight.Bold)
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { showTemplates = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Bookmarks, null, tint = Lime, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.load_program), color = Color.White, maxLines = 1)
                    }
                    if (groups.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { showSaveTemplate = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.BookmarkAdd, null, tint = Cyan, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.save_as_program), color = Color.White, maxLines = 1)
                        }
                    }
                }
            }
            if (groups.isEmpty()) item { EmptyDay() }
            items(groups, key = { it.exercise.id }) { g ->
                ExerciseCard(
                    group = g,
                    onLog = { reps, kg, warmup ->
                        vm.logSet(g.exercise.id, reps, kg, warmup)
                        startRest()
                    },
                    onUpdate = vm::updateSet,
                    onNote = { vm.setNote(g.exercise.id, it) },
                    onRemove = { vm.removeExerciseFromDay(g.exercise.id) },
                    onDelete = { set ->
                        vm.deleteSet(set)
                        scope.launch {
                            val r = snackbar.showSnackbar(
                                message = context.getString(R.string.set_deleted),
                                actionLabel = context.getString(R.string.undo),
                                duration = SnackbarDuration.Short
                            )
                            if (r == SnackbarResult.ActionPerformed) vm.restoreSet(set)
                        }
                    }
                )
            }
            if (groups.any { it.working.isNotEmpty() }) {
                item {
                    Button(
                        onClick = {
                            RestTimer.stop(context)
                            vm.finishWorkout()
                            showSummary = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CardBg2, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Flag, null, tint = Lime, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            stringResource(if (ongoing || (isToday && workout == null)) R.string.finish_workout else R.string.summary_title),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        RestTimerBar(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        )

        // Näppäimistön ollessa auki lisäyspainike peittäisi kirjoitettavan rivin
        if (!WindowInsets.isImeVisible) ExtendedFloatingActionButton(
            onClick = { dialog = AddPrefill() },
            containerColor = Lime,
            contentColor = Color.Black,
            shape = RoundedCornerShape(18.dp),
            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
            text = { Text(stringResource(R.string.add_exercise), fontWeight = FontWeight.Bold) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = if (timerRunning != null) 104.dp else 16.dp)
        )
    }

    if (showSummary) {
        WorkoutSummarySheet(day = day, groups = groups, durationMs = durationMs, onDismiss = { showSummary = false })
    }

    dialog?.let { prefill ->
        AddSetDialog(
            prefill = prefill,
            allNames = exercises.map { it.name },
            onDismiss = { dialog = null },
            onSave = { name, reps, weightInUnit, count ->
                vm.addSets(name, reps, unit.toKg(weightInUnit), count)
                dialog = null
            }
        )
    }

    if (showTemplates) {
        ModalBottomSheet(
            onDismissRequest = { showTemplates = false },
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
                Text(
                    stringResource(R.string.choose_program),
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    style = MaterialTheme.typography.titleLarge
                )
                Text(day.longLabel(), color = Muted, fontSize = 14.sp)
                if (templates.isEmpty()) {
                    Text(stringResource(R.string.no_programs_hint), color = Muted)
                }
                templates.forEach { t ->
                    TemplateCard(t, onClick = {
                        vm.applyTemplate(t.template.id)
                        showTemplates = false
                        scope.launch {
                            snackbar.showSnackbar(context.getString(R.string.program_added, t.template.name))
                        }
                    })
                }
            }
        }
    }

    if (showSaveTemplate) {
        var tName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSaveTemplate = false },
            containerColor = CardBg,
            title = { Text(stringResource(R.string.save_as_program), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.save_program_body, groups.size), color = Muted, fontSize = 14.sp)
                    OutlinedTextField(
                        value = tName,
                        onValueChange = { tName = it },
                        label = { Text(stringResource(R.string.program_name)) },
                        placeholder = { Text(stringResource(R.string.program_name_hint)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.saveDayAsTemplate(tName)
                        showSaveTemplate = false
                        scope.launch {
                            snackbar.showSnackbar(context.getString(R.string.program_saved, tName.trim()))
                        }
                    },
                    enabled = tName.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = Color.Black)
                ) { Text(stringResource(R.string.save), fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showSaveTemplate = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    if (showSettings) {
        val update by vm.updateState.collectAsStateWithLifecycle()
        SettingsDialog(
            unit = unit,
            onUnit = vm::setUnit,
            restSeconds = restSeconds,
            onRest = vm::setRestSeconds,
            update = update,
            onCheckUpdates = { vm.checkUpdates(manual = true) },
            onDismiss = { showSettings = false }
        )
    }

    if (showPicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = day.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        vm.selectedDay.value = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    showPicker = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text(stringResource(R.string.cancel)) }
            }
        ) { DatePicker(state = state) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsDialog(
    unit: WeightUnit,
    onUnit: (WeightUnit) -> Unit,
    restSeconds: Int,
    onRest: (Int) -> Unit,
    update: UpdateState,
    onCheckUpdates: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardBg,
        title = { Text(stringResource(R.string.settings), fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.weight_unit), color = Color.White, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WeightUnit.entries.forEach { u ->
                        FilterChip(
                            selected = u == unit,
                            onClick = { onUnit(u) },
                            label = { Text(u.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Lime,
                                selectedLabelColor = Color.Black,
                                labelColor = Color.White
                            )
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(stringResource(R.string.rest_time), color = Color.White, fontWeight = FontWeight.SemiBold)
                Text(stringResource(R.string.rest_time_desc), color = Muted, fontSize = 13.sp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0, 60, 90, 120, 180, 240).forEach { sec ->
                        FilterChip(
                            selected = sec == restSeconds,
                            onClick = { onRest(sec) },
                            label = { Text(if (sec == 0) stringResource(R.string.off) else "%d:%02d".format(sec / 60, sec % 60)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Lime,
                                selectedLabelColor = Color.Black,
                                labelColor = Color.White
                            )
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(stringResource(R.string.language), color = Color.White, fontWeight = FontWeight.SemiBold)
                Text(stringResource(R.string.language_system), color = Muted, fontSize = 14.sp)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    OutlinedButton(onClick = {
                        context.startActivity(
                            Intent(Settings.ACTION_APP_LOCALE_SETTINGS)
                                .setData(Uri.fromParts("package", context.packageName, null))
                        )
                    }) { Text(stringResource(R.string.change_language), color = Color.White) }
                }
                Spacer(Modifier.height(6.dp))
                BackupSection()
                Spacer(Modifier.height(6.dp))
                UpdateSection(update, onCheckUpdates)
                HorizontalDivider(color = CardBg2, modifier = Modifier.padding(top = 8.dp))
                val version = remember {
                    runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
                        .getOrNull() ?: ""
                }
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleSmall.copy(brush = AccentBrush),
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(stringResource(R.string.version, version), color = Muted, fontSize = 12.sp)
                    Text(stringResource(R.string.copyright), color = Muted, fontSize = 12.sp, textAlign = TextAlign.Center)
                    Text(stringResource(R.string.fineli_settings), color = Muted, fontSize = 11.sp, textAlign = TextAlign.Center)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.done)) } }
    )
}

@Composable
private fun BackupSection() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var confirmRestore by remember { mutableStateOf<Uri?>(null) }

    fun toast(res: Int) = Toast.makeText(context, res, Toast.LENGTH_LONG).show()
    fun errorText(r: Backup.Reason) = when (r) {
        Backup.Reason.NOT_A_BACKUP -> R.string.backup_err_not_backup
        Backup.Reason.NEWER_VERSION -> R.string.backup_err_newer
        Backup.Reason.CORRUPT -> R.string.backup_err_corrupt
        Backup.Reason.IO -> R.string.backup_err_io
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) scope.launch {
            busy = true
            when (val r = Backup.export(context, uri)) {
                Backup.Result.Ok -> toast(R.string.backup_saved)
                is Backup.Result.Error -> toast(errorText(r.reason))
            }
            busy = false
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) confirmRestore = uri
    }

    Text(stringResource(R.string.backup), color = Color.White, fontWeight = FontWeight.SemiBold)
    Text(stringResource(R.string.backup_desc), color = Muted, fontSize = 13.sp)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            enabled = !busy,
            onClick = { exportLauncher.launch("treenipaivakirja-${LocalDate.now()}.zip") }
        ) { Text(stringResource(R.string.backup_save), color = Color.White) }
        OutlinedButton(
            enabled = !busy,
            onClick = { importLauncher.launch(arrayOf("application/zip", "application/octet-stream", "application/x-zip-compressed")) }
        ) { Text(stringResource(R.string.backup_restore), color = Color.White) }
    }

    confirmRestore?.let { uri ->
        AlertDialog(
            onDismissRequest = { confirmRestore = null },
            containerColor = CardBg,
            title = { Text(stringResource(R.string.backup_restore_title), fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(R.string.backup_restore_warning)) },
            confirmButton = {
                Button(
                    onClick = {
                        confirmRestore = null
                        scope.launch {
                            busy = true
                            // Onnistuessa sovellus käynnistyy uudelleen eikä tähän palata
                            val r = Backup.restore(context, uri)
                            if (r is Backup.Result.Error) toast(errorText(r.reason))
                            busy = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(stringResource(R.string.backup_restore_confirm), fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { confirmRestore = null }) { Text(stringResource(R.string.cancel)) } }
        )
    }
}

@Composable
private fun DayHeader(
    day: LocalDate,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
    onPick: () -> Unit,
    onSettings: () -> Unit
) {
    val today = LocalDate.now()
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            val top = when (day) {
                today -> stringResource(R.string.today)
                today.minusDays(1) -> stringResource(R.string.yesterday)
                else -> stringResource(R.string.back_to_today)
            }
            Text(
                top,
                color = Lime,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelLarge,
                modifier = if (day != today) Modifier.clickable(onClick = onToday) else Modifier
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable(onClick = onPick)
            ) {
                Text(
                    day.longLabel(),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(Modifier.width(6.dp))
                Icon(
                    Icons.Filled.CalendarMonth,
                    stringResource(R.string.pick_day),
                    tint = Muted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        RoundIcon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.prev_day), onPrev)
        Spacer(Modifier.width(6.dp))
        RoundIcon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.next_day), onNext)
        Spacer(Modifier.width(6.dp))
        RoundIcon(Icons.Filled.Settings, stringResource(R.string.settings), onSettings)
    }
}

@Composable
private fun RoundIcon(icon: ImageVector, desc: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(CardBg2)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(icon, contentDescription = desc, tint = Color.White, modifier = Modifier.size(22.dp)) }
}

@Composable
private fun WeekStrip(day: LocalDate, trainingDays: Set<Long>, onSelect: (LocalDate) -> Unit) {
    val monday = day.with(DayOfWeek.MONDAY)
    val today = LocalDate.now()
    val locale = appLocale()
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (i in 0..6) {
            val d = monday.plusDays(i.toLong())
            val selected = d == day
            val bg = if (selected) Modifier.background(AccentBrush) else Modifier.background(CardBg)
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .then(bg)
                    .clickable { onSelect(d) }
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    d.dayOfWeek.getDisplayName(DayNameStyle.SHORT, locale),
                    fontSize = 12.sp,
                    maxLines = 1,
                    color = if (selected) Color.Black else Muted
                )
                Text(
                    d.dayOfMonth.toString(),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        selected -> Color.Black
                        d == today -> Lime
                        else -> Color.White
                    }
                )
                Spacer(Modifier.height(4.dp))
                val trained = trainingDays.contains(d.toEpochDay())
                Box(
                    Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                !trained -> Color.Transparent
                                selected -> Color.Black
                                else -> Lime
                            }
                        )
                )
            }
        }
    }
}

@Composable
private fun SummaryCard(groups: List<ExerciseGroup>, durationMs: Long?, ongoing: Boolean, onClick: () -> Unit) {
    val setCount = groups.sumOf { it.working.size }
    val volumeKg = groups.sumOf { g -> g.working.sumOf { it.weight * it.reps } }
    val shape = RoundedCornerShape(22.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(CardBg)
            .border(1.dp, AccentBrush, shape)
            .clickable(enabled = setCount > 0, onClickLabel = stringResource(R.string.summary_title), onClick = onClick)
            .padding(vertical = 18.dp)
    ) {
        BigStat(
            stringResource(if (ongoing) R.string.duration_running else R.string.duration),
            durationMs?.let { if (ongoing) clock(it) else formatDuration(it) } ?: "–",
            Modifier.weight(1f)
        )
        BigStat(stringResource(R.string.exercises), groups.size.toString(), Modifier.weight(1f))
        BigStat(stringResource(R.string.sets), setCount.toString(), Modifier.weight(1f))
        BigStat(stringResource(R.string.volume), wt(volumeKg), Modifier.weight(1f))
    }
}

/** Käynnissä oleva kello: 12:05 tai 1:02:05. */
private fun clock(ms: Long): String {
    val t = ms / 1000
    return if (t >= 3600) "%d:%02d:%02d".format(t / 3600, t / 60 % 60, t % 60) else "%d:%02d".format(t / 60, t % 60)
}

@Composable
fun BigStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            value,
            style = MaterialTheme.typography.titleLarge.copy(brush = AccentBrush),
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
        Text(label, color = Muted, fontSize = 12.sp)
    }
}

@Composable
private fun EmptyDay() {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(CardBg)
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Filled.FitnessCenter, null, tint = Lime, modifier = Modifier.size(40.dp))
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.empty_day_title), fontWeight = FontWeight.Bold, color = Color.White)
        Text(
            stringResource(R.string.empty_day_body),
            color = Muted, fontSize = 14.sp, textAlign = TextAlign.Center
        )
    }
}

/** Kirjaamattoman sarjarivin syötteet (paino valitussa yksikössä). */
private data class PendingInput(val weight: String, val reps: String, val weightTouched: Boolean = false, val warmup: Boolean = false)

private val Warn = Color(0xFFFFB04D)
private val Gold = Color(0xFFFFD54F)

/** Lämmittelysarjan merkki sarjanumeron paikalla. */
@Composable
private fun WarmupBadge(modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(Warn.copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center
    ) { Text(stringResource(R.string.warmup_short), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Warn) }
}

@Composable
private fun ExerciseCard(
    group: ExerciseGroup,
    onLog: (reps: Int, weightKg: Double, warmup: Boolean) -> Unit,
    onUpdate: (WorkoutSet) -> Unit,
    onNote: (String) -> Unit,
    onRemove: () -> Unit,
    onDelete: (WorkoutSet) -> Unit
) {
    val unit = LocalUnit.current
    val failureText = stringResource(R.string.failure)
    val failureShort = stringResource(R.string.failure_short)
    var editing by remember { mutableStateOf<Pair<Int, WorkoutSet>?>(null) }
    var editingNote by remember { mutableStateOf(false) }
    val working = group.working
    val best = working.maxByOrNull { epley(it.weight, it.reps) }
    var menu by remember { mutableStateOf(false) }
    val hasTarget = group.targetSets > 0
    val logged = working.size
    val done = hasTarget && logged >= group.targetSets
    val topReps = maxOf(group.targetReps, group.targetRepsMax)
    val goHeavier = done && group.targetReps > 0 && working.all { it.reps >= topReps }

    // Kirjaamattomat sarjarivit: ohjelman jäljellä olevat + käyttäjän lisäämät
    var extra by remember(group.exercise.id) { mutableIntStateOf(0) }
    val pending = remember(group.exercise.id) { mutableStateMapOf<Int, PendingInput>() }
    val slots = if (!hasTarget && logged == 0) maxOf(extra, 1) else maxOf(group.targetSets - logged, 0) + extra

    /** Paino: tämän päivän viimeisin > edellisen kerran vastaava sarja > edellisen kerran viimeinen. */
    fun initialFor(n: Int): PendingInput {
        val kg = working.lastOrNull()?.weight
            ?: group.previous.getOrNull(n)?.weight
            ?: group.previous.lastOrNull()?.weight
        return PendingInput(weight = kg?.let { editable(unit.fromKg(it)) } ?: "", reps = "")
    }

    /** Toistokentän vihje: ohjelman haarukka tai edellisen kerran toistot. */
    fun repsHint(n: Int): String = when {
        group.toFailure -> failureText
        group.targetReps > 0 -> repsRange(group.targetReps, group.targetRepsMax)
        else -> group.previous.getOrNull(n)?.reps?.toString() ?: ""
    }

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(CardBg)
            .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(width = 4.dp, height = 22.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(AccentBrush)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                group.exercise.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.weight(1f)
            )
            if (hasTarget) {
                Text(
                    "$logged/${group.targetSets} × " +
                        if (group.toFailure) failureText else repsRange(group.targetReps, group.targetRepsMax),
                    color = if (done) Color.Black else Lime,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .then(if (done) Modifier.background(AccentBrush) else Modifier.background(Lime.copy(alpha = 0.12f)))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            } else if (best != null) {
                Text(
                    "${wt(best.weight)} × ${if (best.reps == 0) failureShort else best.reps}",
                    color = Lime,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Lime.copy(alpha = 0.12f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Box {
                IconButton(onClick = { menu = true }) {
                    Icon(Icons.Filled.MoreVert, stringResource(R.string.menu), tint = Muted)
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.note)) },
                        leadingIcon = { Icon(Icons.Filled.EditNote, null) },
                        onClick = { menu = false; editingNote = true }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.remove_from_day)) },
                        leadingIcon = { Icon(Icons.Outlined.Delete, null) },
                        onClick = { menu = false; onRemove() }
                    )
                }
            }
        }
        if (group.previous.isNotEmpty()) {
            val prevText = group.previous.joinToString(" · ") {
                "${num(unit.fromKg(it.weight))}×${if (it.reps == 0) failureShort else it.reps}"
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 14.dp, top = 2.dp)) {
                Icon(Icons.Filled.History, null, tint = Muted, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.last_time, prevText), color = Muted, fontSize = 12.sp, maxLines = 1)
            }
        }
        val note = group.exercise.note
        if (!note.isNullOrBlank()) {
            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier
                    .padding(start = 14.dp, top = 6.dp, end = 8.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(CardBg2)
                    .clickable { editingNote = true }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Filled.EditNote, null, tint = Cyan, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(note, color = Color.White, fontSize = 13.sp)
            }
        }
        if (goHeavier) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .padding(start = 14.dp, top = 6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Cyan.copy(alpha = 0.14f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Filled.ArrowUpward, null, tint = Cyan, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.go_heavier), color = Cyan, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.height(8.dp))

        // Kirjatut sarjat (työsarjat numeroidaan, lämmittelyt merkitään L)
        var workNo = 0
        group.sets.forEach { s ->
            val no = if (s.warmup) 0 else ++workNo
            val pr = group.prs[s.id]
            val repsColor = when {
                s.warmup -> Muted
                group.toFailure || s.reps == 0 -> Muted
                group.targetReps > 0 && s.reps < group.targetReps -> Warn
                group.targetReps > 0 && s.reps >= topReps -> Lime
                else -> Muted
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { editing = no to s }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (s.warmup) {
                    WarmupBadge()
                } else {
                    Box(
                        Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(AccentBrush),
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Filled.Check, null, tint = Color.Black, modifier = Modifier.size(16.dp)) }
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    wt(s.weight),
                    color = if (s.warmup) Muted else Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    modifier = Modifier.weight(1f)
                )
                if (pr != null) {
                    Icon(
                        Icons.Filled.EmojiEvents,
                        stringResource(if (pr == PrKind.WEIGHT) R.string.pr_weight else R.string.pr_e1rm),
                        tint = Gold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    if (s.reps == 0) failureText else stringResource(R.string.reps_count, s.reps),
                    color = repsColor, fontSize = 15.sp, fontWeight = FontWeight.SemiBold
                )
                IconButton(onClick = { onDelete(s) }) {
                    Icon(Icons.Outlined.Delete, stringResource(R.string.delete_set), tint = Muted, modifier = Modifier.size(20.dp))
                }
            }
        }

        // Kirjaamattomat sarjat: kg + toistot + ✓
        repeat(slots) { j ->
            val n = logged + j
            key(n) {
                val input = pending[n] ?: initialFor(n)
                val hint = repsHint(n)
                PendingSetRow(
                    number = n + 1,
                    warmup = input.warmup,
                    onToggleWarmup = { pending[n] = input.copy(warmup = !input.warmup) },
                    input = input,
                    unitLabel = unit.label,
                    repsHint = hint,
                    allowEmptyReps = group.toFailure,
                    onChange = { pending[n] = it },
                    onSave = { reps, weightInUnit ->
                        onLog(reps, unit.toKg(weightInUnit), input.warmup)
                        pending.remove(n)
                        // Lämmittely ei kuluta työsarjapaikkaa eikä muuta seuraavien painoja
                        if (input.warmup) return@PendingSetRow
                        // Päivitä seuraavien koskemattomien rivien paino juuri käytettyyn
                        for (k in n + 1 until logged + slots) {
                            val cur = pending[k] ?: initialFor(k)
                            if (!cur.weightTouched) pending[k] = cur.copy(weight = editable(weightInUnit))
                        }
                        if (hasTarget && n >= group.targetSets || !hasTarget) extra = maxOf(extra - 1, 0)
                    }
                )
            }
        }

        TextButton(onClick = { extra++ }) {
            Icon(Icons.Filled.Add, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.add_set), fontWeight = FontWeight.SemiBold)
        }
    }

    editing?.let { (index, set) ->
        EditSetDialog(
            number = index,
            set = set,
            allowEmptyReps = group.toFailure || set.reps == 0,
            onDismiss = { editing = null },
            onSave = { onUpdate(it); editing = null },
            onDelete = { onDelete(set); editing = null }
        )
    }

    if (editingNote) {
        NoteDialog(
            title = group.exercise.name,
            initial = group.exercise.note.orEmpty(),
            onDismiss = { editingNote = false },
            onSave = { onNote(it); editingNote = false }
        )
    }
}

@Composable
private fun EditSetDialog(
    number: Int,
    set: WorkoutSet,
    allowEmptyReps: Boolean,
    onDismiss: () -> Unit,
    onSave: (WorkoutSet) -> Unit,
    onDelete: () -> Unit
) {
    val unit = LocalUnit.current
    var weight by remember { mutableStateOf(editable(unit.fromKg(set.weight))) }
    var reps by remember { mutableStateOf(if (set.reps == 0) "" else set.reps.toString()) }
    var warmup by remember { mutableStateOf(set.warmup) }
    val w = parseDecimal(weight)
    val r = reps.toIntOrNull() ?: if (reps.isBlank() && allowEmptyReps) 0 else null
    val valid = w != null && w >= 0 && r != null && (r > 0 || allowEmptyReps)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardBg,
        title = {
            Text(
                if (number > 0) stringResource(R.string.edit_set, number) else stringResource(R.string.edit_warmup_set),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = weight,
                        onValueChange = { v -> weight = v.filter { it.isDigit() || it == ',' || it == '.' } },
                        label = { Text(stringResource(R.string.weight)) },
                        suffix = { Text(unit.label) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = reps,
                        onValueChange = { v -> reps = v.filter { it.isDigit() } },
                        label = { Text(stringResource(R.string.reps)) },
                        placeholder = { if (allowEmptyReps) Text(stringResource(R.string.failure)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                if (allowEmptyReps) {
                    Text(stringResource(R.string.reps_empty_failure), color = Muted, fontSize = 12.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.warmup_set), color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text(stringResource(R.string.warmup_set_desc), color = Muted, fontSize = 12.sp)
                    }
                    Switch(
                        checked = warmup,
                        onCheckedChange = { warmup = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = Warn, checkedThumbColor = Color.Black)
                    )
                }
                TextButton(onClick = onDelete) {
                    Icon(Icons.Outlined.Delete, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.delete_set), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (valid) onSave(set.copy(weight = unit.toKg(w!!), reps = r!!, warmup = warmup)) },
                enabled = valid,
                colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = Color.Black)
            ) { Text(stringResource(R.string.save), fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
private fun NoteDialog(title: String, initial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardBg,
        icon = { Icon(Icons.Filled.EditNote, null, tint = Cyan) },
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text(stringResource(R.string.note)) },
                placeholder = { Text(stringResource(R.string.note_hint)) },
                minLines = 2,
                maxLines = 5,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onSave(text) },
                colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = Color.Black)
            ) { Text(stringResource(R.string.save), fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
private fun PendingSetRow(
    number: Int,
    warmup: Boolean,
    onToggleWarmup: () -> Unit,
    input: PendingInput,
    unitLabel: String,
    repsHint: String,
    allowEmptyReps: Boolean,
    onChange: (PendingInput) -> Unit,
    onSave: (reps: Int, weightInUnit: Double) -> Unit
) {
    val weight = parseDecimal(input.weight)
    // Tyhjä toistokenttä: uupumus-liikkeissä 0 (= ei laskettu), muuten vihje jos se on luku
    val reps = input.reps.toIntOrNull() ?: when {
        input.reps.isNotBlank() -> null
        allowEmptyReps -> 0
        else -> repsHint.toIntOrNull()
    }
    val valid = weight != null && weight >= 0 && reps != null && (reps > 0 || allowEmptyReps)
    val save = { if (valid) onSave(reps!!, weight!!) }

    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Numeron napautus vaihtaa työsarjan ja lämmittelysarjan välillä
        val toggleDesc = stringResource(R.string.toggle_warmup)
        if (warmup) {
            WarmupBadge(Modifier.clickable(onClickLabel = toggleDesc, onClick = onToggleWarmup))
        } else {
            Box(
                Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(CardBg2)
                    .clickable(onClickLabel = toggleDesc, onClick = onToggleWarmup),
                contentAlignment = Alignment.Center
            ) { Text("$number", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Muted) }
        }
        Spacer(Modifier.width(10.dp))
        OutlinedTextField(
            value = input.weight,
            onValueChange = { v ->
                onChange(input.copy(weight = v.filter { it.isDigit() || it == ',' || it == '.' }, weightTouched = true))
            },
            suffix = { Text(unitLabel, fontSize = 13.sp) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
            modifier = Modifier.weight(1.1f)
        )
        Spacer(Modifier.width(8.dp))
        OutlinedTextField(
            value = input.reps,
            onValueChange = { v -> onChange(input.copy(reps = v.filter { it.isDigit() })) },
            placeholder = { Text(repsHint, color = Muted) },
            suffix = { Text("×", fontSize = 13.sp) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { save() }),
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .then(if (valid) Modifier.background(AccentBrush) else Modifier.background(CardBg2))
                .clickable(enabled = valid, onClick = save),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.Check,
                stringResource(R.string.save_set),
                tint = if (valid) Color.Black else Muted
            )
        }
    }
}

@Composable
private fun AddSetDialog(
    prefill: AddPrefill,
    allNames: List<String>,
    onDismiss: () -> Unit,
    onSave: (name: String, reps: Int, weightInUnit: Double, count: Int) -> Unit
) {
    val unit = LocalUnit.current
    var name by remember { mutableStateOf(prefill.name) }
    var reps by remember { mutableStateOf(prefill.reps) }
    var weight by remember { mutableStateOf(prefill.weight) }
    var count by remember { mutableIntStateOf(prefill.count) }

    val repsInt = reps.toIntOrNull()
    val weightD = parseDecimal(weight)
    val valid = name.isNotBlank() && repsInt != null && repsInt > 0 && weightD != null && weightD >= 0

    val suggestions = remember(name, allNames) {
        val q = name.trim()
        allNames.filter { it.contains(q, ignoreCase = true) && !it.equals(q, ignoreCase = true) }.take(8)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardBg,
        title = {
            Text(
                if (prefill.lockName) prefill.name else stringResource(R.string.add_exercise),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (!prefill.lockName) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(stringResource(R.string.exercise)) },
                        placeholder = { Text(stringResource(R.string.exercise_hint)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (suggestions.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(suggestions) { s ->
                                AssistChip(onClick = { name = s }, label = { Text(s) })
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = weight,
                        onValueChange = { v -> weight = v.filter { it.isDigit() || it == ',' || it == '.' } },
                        label = { Text(stringResource(R.string.weight)) },
                        suffix = { Text(unit.label) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = reps,
                        onValueChange = { v -> reps = v.filter { it.isDigit() } },
                        label = { Text(stringResource(R.string.reps)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.sets), color = Color.White, modifier = Modifier.weight(1f))
                    IconButton(onClick = { if (count > 1) count-- }) {
                        Icon(Icons.Filled.Remove, stringResource(R.string.fewer))
                    }
                    Text("$count", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.White)
                    IconButton(onClick = { if (count < 10) count++ }) {
                        Icon(Icons.Filled.Add, stringResource(R.string.more))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (valid) onSave(name, repsInt!!, weightD!!, count) },
                enabled = valid,
                colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = Color.Black)
            ) { Text(stringResource(R.string.save), fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}
