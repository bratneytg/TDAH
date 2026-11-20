package app.chispa.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.chispa.AlarmScheduler
import app.chispa.Idea
import app.chispa.IdeaEngine
import app.chispa.IdeaStore
import app.chispa.Kind
import app.chispa.Notifier
import app.chispa.Schedule
import app.chispa.Slot
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ES: Locale = Locale.forLanguageTag("es-ES")
private val LONG_DAY: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", ES)

private fun String.cap(): String = replaceFirstChar { it.uppercase() }

private fun formatRemaining(minutes: Long): String {
    if (minutes < 1) return "menos de 1 min"
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h == 0L -> "$m min"
        m == 0L -> "$h h"
        else -> "$h h $m min"
    }
}

// ---------------------------------------------------------------------------------------------
// Raíz con barra inferior
// ---------------------------------------------------------------------------------------------

@Composable
fun ChispaRoot(
    store: IdeaStore,
    focusIdeaId: String?,
    resumeTick: Int,
    onRequestNotifications: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
) {
    val ideas by store.ideas.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(focusIdeaId) { if (focusIdeaId != null) tab = 0 }

    val savedCount = ideas.count { it.saved }
    val toggleSaved: (Idea) -> Unit = { idea -> store.setSaved(idea.id, !idea.saved) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                NavigationBarItem(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    icon = { Icon(Icons.Outlined.Lightbulb, contentDescription = null) },
                    label = { Text("Hoy") },
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    icon = {
                        BadgedBox(badge = { if (savedCount > 0) Badge { Text(savedCount.toString()) } }) {
                            Icon(Icons.Outlined.Bookmarks, contentDescription = null)
                        }
                    },
                    label = { Text("Guardadas") },
                )
                NavigationBarItem(
                    selected = tab == 2,
                    onClick = { tab = 2 },
                    icon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                    label = { Text("Ajustes") },
                )
            }
        },
    ) { padding ->
        when (tab) {
            0 -> TodayScreen(ideas, focusIdeaId, toggleSaved, padding)
            1 -> SavedScreen(ideas, toggleSaved, padding)
            else -> SettingsScreen(
                resumeTick = resumeTick,
                onRequestNotifications = onRequestNotifications,
                onOpenNotificationSettings = onOpenNotificationSettings,
                onOpenExactAlarmSettings = onOpenExactAlarmSettings,
                onOpenBatterySettings = onOpenBatterySettings,
                padding = padding,
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Pantalla «Hoy»
// ---------------------------------------------------------------------------------------------

@Composable
private fun TodayScreen(
    ideas: List<Idea>,
    focusIdeaId: String?,
    onToggleSaved: (Idea) -> Unit,
    padding: PaddingValues,
) {
    val context = LocalContext.current
    val now by produceState(initialValue = ZonedDateTime.now()) {
        while (true) {
            delay(30_000)
            value = ZonedDateTime.now()
        }
    }
    // Si algún hueco ya ha pasado y su idea no existe (alarma retrasada), la crea.
    LaunchedEffect(now) { IdeaEngine.catchUp(context, notify = false) }

    var expandedId by rememberSaveable(focusIdeaId) { mutableStateOf<String?>(focusIdeaId) }
    val toggle: (Idea) -> Unit = { idea -> expandedId = if (expandedId == idea.id) null else idea.id }

    val today = now.toLocalDate()
    val todayKey = Schedule.dayKey(today)
    val todayBySlot = ideas.filter { it.dayKey == todayKey }.associateBy { it.slot }
    val past = ideas
        .filter { it.dayKey != todayKey }
        .sortedWith(compareByDescending<Idea> { it.dayKey }.thenByDescending { it.slot })
        .take(24)
        .groupBy { it.dayKey }

    val nextSlot = Schedule.slots.firstOrNull { Schedule.triggerAt(it, today, now.zone).isAfter(now) }
    val tomorrow = nextSlot == null
    val upcoming = nextSlot ?: Schedule.slots.first()
    val upcomingAt = Schedule.triggerAt(upcoming, if (tomorrow) today.plusDays(1) else today, now.zone)
    val minutes = Duration.between(now, upcomingAt).toMinutes()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = padding.calculateTopPadding() + 8.dp,
            bottom = padding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            Header("Chispa", today.format(LONG_DAY).cap())
        }
        item(key = "next") {
            NextUpCard(
                title = if (tomorrow) "Mañana a las ${upcoming.label}" else "A las ${upcoming.label}",
                subtitle = "Próxima idea · en ${formatRemaining(minutes)}",
            )
        }
        items(Schedule.slots, key = { it.index }) { slot ->
            val idea = todayBySlot[slot.index]
            if (idea != null) {
                IdeaCard(
                    idea = idea,
                    expanded = expandedId == idea.id,
                    onToggle = { toggle(idea) },
                    onToggleSaved = { onToggleSaved(idea) },
                )
            } else {
                LockedCard(slot)
            }
        }
        if (past.isNotEmpty()) {
            item(key = "past-title") {
                Text(
                    "Días anteriores",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
            for ((day, list) in past) {
                item(key = "day-$day") {
                    Text(
                        dayLabel(day, today),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(list, key = { it.id }) { idea ->
                    IdeaCard(
                        idea = idea,
                        expanded = expandedId == idea.id,
                        onToggle = { toggle(idea) },
                        onToggleSaved = { onToggleSaved(idea) },
                    )
                }
            }
        }
    }
}

private fun dayLabel(dayKey: String, today: java.time.LocalDate): String {
    val date = runCatching { java.time.LocalDate.parse(dayKey) }.getOrNull() ?: return dayKey
    return if (date == today.minusDays(1)) "Ayer" else date.format(LONG_DAY).cap()
}

// ---------------------------------------------------------------------------------------------
// Pantalla «Guardadas»
// ---------------------------------------------------------------------------------------------

@Composable
private fun SavedScreen(
    ideas: List<Idea>,
    onToggleSaved: (Idea) -> Unit,
    padding: PaddingValues,
) {
    val saved = ideas.filter { it.saved }.sortedByDescending { it.savedAt }
    var expandedId by rememberSaveable { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = padding.calculateTopPadding() + 8.dp,
            bottom = padding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            Header(
                "Guardadas",
                if (saved.isEmpty()) "Aquí irán las ideas que te gusten" else "${saved.size} idea(s) para desarrollar",
            )
        }
        if (saved.isEmpty()) {
            item(key = "empty") { EmptySaved() }
        } else {
            items(saved, key = { it.id }) { idea ->
                IdeaCard(
                    idea = idea,
                    expanded = expandedId == idea.id,
                    onToggle = { expandedId = if (expandedId == idea.id) null else idea.id },
                    onToggleSaved = { onToggleSaved(idea) },
                )
            }
        }
    }
}

@Composable
private fun EmptySaved() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            Icons.Outlined.BookmarkBorder,
            contentDescription = null,
            modifier = Modifier.size(56.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(
            "Todavía no has guardado ninguna",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            "Cuando una idea te guste, pulsa «Guardar» y la tendrás aquí para volver a ella con calma.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Pantalla «Ajustes»
// ---------------------------------------------------------------------------------------------

@Composable
private fun SettingsScreen(
    resumeTick: Int,
    onRequestNotifications: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    padding: PaddingValues,
) {
    val context = LocalContext.current
    val notifOk = remember(resumeTick) { Notifier.canNotify(context) }
    val exactOk = remember(resumeTick) { AlarmScheduler.canScheduleExact(context) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = padding.calculateTopPadding() + 8.dp,
                bottom = padding.calculateBottomPadding() + 24.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Header("Ajustes", "Para que las ideas lleguen a su hora")

        SettingCard(
            ok = notifOk,
            title = "Notificaciones",
            text = if (notifOk) {
                "Activadas. Te aviso con cada idea nueva."
            } else {
                "Desactivadas. Sin ellas no podré avisarte cuando haya una idea nueva."
            },
        ) {
            if (!notifOk) {
                Button(onClick = onRequestNotifications) { Text("Activar notificaciones") }
                TextButton(onClick = onOpenNotificationSettings) { Text("Abrir ajustes del sistema") }
            }
        }

        SettingCard(
            ok = exactOk,
            title = "Alarmas exactas",
            text = if (exactOk) {
                "Permitidas. Las ideas llegan justo a su hora."
            } else {
                "No permitidas. Las ideas pueden retrasarse unos minutos."
            },
        ) {
            if (!exactOk) {
                Button(onClick = onOpenExactAlarmSettings) { Text("Permitir alarmas exactas") }
            }
        }

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Horario de ideas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Schedule.slots.forEach { slot ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            slot.label,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.width(64.dp),
                        )
                        Text(
                            if (slot.kind == Kind.DIGITAL) "Idea de app o servicio web" else "Idea de naturaleza diversa",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Batería", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    "Algunos móviles (Xiaomi, Huawei, Samsung, Oppo...) duermen las apps para ahorrar batería y retrasan las alarmas. Si notas que las ideas llegan tarde, quita a Chispa de la optimización de batería.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = onOpenBatterySettings) { Text("Abrir ajustes de batería") }
            }
        }

        FilledTonalButton(
            onClick = { if (notifOk) Notifier.showTest(context) else onRequestNotifications() },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Enviar notificación de prueba")
        }
    }
}

@Composable
private fun SettingCard(
    ok: Boolean,
    title: String,
    text: String,
    actions: @Composable ColumnScope.() -> Unit,
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(
                    imageVector = if (ok) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                    contentDescription = null,
                    tint = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                )
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            actions()
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Piezas reutilizables
// ---------------------------------------------------------------------------------------------

@Composable
private fun Header(title: String, subtitle: String) {
    Column(Modifier.padding(top = 8.dp, bottom = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(28.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }
        Text(
            subtitle,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun NextUpCard(title: String, subtitle: String) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                Icons.Outlined.Schedule,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Column {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

@Composable
private fun LockedCard(slot: Slot) {
    val cs = MaterialTheme.colorScheme
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cs.surfaceVariant.copy(alpha = 0.5f)),
        border = BorderStroke(1.dp, cs.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(Icons.Outlined.Lock, contentDescription = null, tint = cs.onSurfaceVariant)
            Column {
                Text(
                    "Llega a las ${slot.label}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = cs.onSurface,
                )
                Text(
                    if (slot.kind == Kind.DIGITAL) "Idea de app o servicio web" else "Idea de naturaleza diversa",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun Pill(text: String, container: Color, content: Color) {
    Surface(color = container, contentColor = content, shape = RoundedCornerShape(50)) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun Detail(label: String, text: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun IdeaCard(
    idea: Idea,
    expanded: Boolean,
    onToggle: () -> Unit,
    onToggleSaved: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val slotLabel = Schedule.slots.getOrNull(idea.slot)?.label ?: ""

    Card(
        onClick = onToggle,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cs.surface),
        border = BorderStroke(1.dp, cs.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .padding(18.dp)
                .animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill(slotLabel, cs.surfaceVariant, cs.onSurfaceVariant)
                if (idea.kind == Kind.DIGITAL) {
                    Pill("App / Web", cs.primaryContainer, cs.onPrimaryContainer)
                } else {
                    Pill("Idea diversa", cs.tertiaryContainer, cs.onTertiaryContainer)
                }
            }

            Text(
                idea.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = cs.onSurface,
            )
            Text(
                idea.format,
                style = MaterialTheme.typography.labelLarge,
                color = cs.primary,
            )
            Text(idea.pitch, style = MaterialTheme.typography.bodyLarge, color = cs.onSurface)

            if (expanded) {
                HorizontalDivider(color = cs.outlineVariant)
                Detail("El problema real", idea.problem)
                Detail("Cómo gana dinero", idea.money)
                Detail("Primer paso esta semana", idea.firstStep)
                Detail("Esfuerzo estimado", idea.effort)
                Detail("Ángulo para diferenciarte", idea.twist)
            }

            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onToggle) {
                    Text(if (expanded) "Ocultar plan" else "Ver plan")
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Box(Modifier.weight(1f))
                SaveButton(saved = idea.saved, onClick = onToggleSaved)
            }
        }
    }
}

@Composable
private fun SaveButton(saved: Boolean, onClick: () -> Unit) {
    if (saved) {
        FilledTonalButton(onClick = onClick) {
            Icon(Icons.Filled.Bookmark, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Guardada")
        }
    } else {
        Button(onClick = onClick) {
            Icon(Icons.Outlined.BookmarkBorder, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Guardar")
        }
    }
}
