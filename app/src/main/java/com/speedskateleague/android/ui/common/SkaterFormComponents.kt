package com.speedskateleague.android.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.speedskateleague.android.network.PreferredEventsDto
import com.speedskateleague.android.ui.coach.coachFieldColors
import com.speedskateleague.android.ui.theme.SslColors
import com.speedskateleague.android.ui.theme.SslRadius
import com.speedskateleague.android.ui.theme.SslSpacing
import com.speedskateleague.android.ui.theme.SslType

/**
 * Shared skater-form building blocks — the Android analog of iOS's SkaterFormView,
 * reused by both the child editor (My Skaters) and the own-profile editor so the
 * two never drift.
 */

@Composable
fun SkaterTextField(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    keyboard: KeyboardType = KeyboardType.Text,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = keyboard),
        modifier = modifier.fillMaxWidth(),
        colors = coachFieldColors(),
    )
}

@Composable
fun ToggleChip(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(SslRadius.sm))
            .background(if (selected) SslColors.Blue else SslColors.GlassFill)
            .clickable { onClick() }
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = SslType.body,
            color = if (selected) SslColors.TextPrimary else SslColors.TextSecondary,
        )
    }
}

/** Division / gender. Tap the selected chip again to clear (iOS's "" unset state). */
@Composable
fun GenderSelector(selected: String, onSelect: (String) -> Unit) {
    Column {
        Text("DIVISION", style = SslType.label)
        Spacer(Modifier.height(SslSpacing.xs))
        Row(horizontalArrangement = Arrangement.spacedBy(SslSpacing.sm)) {
            listOf("Male", "Female").forEach { option ->
                ToggleChip(
                    label = option,
                    selected = selected.equals(option, ignoreCase = true),
                    modifier = Modifier.weight(1f),
                ) {
                    onSelect(if (selected.equals(option, ignoreCase = true)) "" else option)
                }
            }
        }
    }
}

private data class EventToggle(
    val label: String,
    val get: (PreferredEventsDto) -> Boolean,
    val set: (PreferredEventsDto, Boolean) -> PreferredEventsDto,
)

private val EVENT_TOGGLES = listOf(
    EventToggle("Challenge Up", { it.challengeUp }, { e, v -> e.copy(challengeUp = v) }),
    EventToggle("Novice", { it.novice }, { e, v -> e.copy(novice = v) }),
    EventToggle("Elite", { it.elite }, { e, v -> e.copy(elite = v) }),
    EventToggle("Open", { it.open }, { e, v -> e.copy(open = v) }),
    EventToggle("Quad", { it.quad }, { e, v -> e.copy(quad = v) }),
    EventToggle("Relays", { it.relays }, { e, v -> e.copy(relays = v) }),
    EventToggle("Diaper Dash", { it.diaperDash }, { e, v -> e.copy(diaperDash = v) }),
    EventToggle("Skateability", { it.skateability }, { e, v -> e.copy(skateability = v) }),
)

/** The eight preferred-event toggles, two per row. */
@Composable
fun PreferredEventsEditor(events: PreferredEventsDto, onChange: (PreferredEventsDto) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(SslSpacing.sm)) {
        Text("PREFERRED EVENTS", style = SslType.label)
        EVENT_TOGGLES.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(SslSpacing.sm)) {
                pair.forEach { toggle ->
                    ToggleChip(
                        label = toggle.label,
                        selected = toggle.get(events),
                        modifier = Modifier.weight(1f),
                    ) { onChange(toggle.set(events, !toggle.get(events))) }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** A single-select horizontal chip picker (league / role change requests). */
@Composable
fun OptionPicker(
    label: String,
    options: List<Pair<String, String>>,
    selectedId: String,
    onSelect: (String) -> Unit,
) {
    Column {
        Text(label, style = SslType.label)
        Spacer(Modifier.height(SslSpacing.xs))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(SslSpacing.xs)) {
            items(options) { (id, optionLabel) ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(SslRadius.sm))
                        .background(if (id == selectedId) SslColors.Blue else SslColors.GlassFill)
                        .clickable { onSelect(id) }
                        .padding(horizontal = SslSpacing.sm, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        optionLabel,
                        style = SslType.caption,
                        color = if (id == selectedId) SslColors.TextPrimary else SslColors.TextSecondary,
                    )
                }
            }
        }
    }
}

/** League-change request options (mirrors iOS LeagueRequestOptions). */
val LEAGUE_REQUEST_OPTIONS = listOf(
    "" to "No change",
    "MSSL" to "MSSL",
    "Southern Speed League" to "Southern Speed League",
    "All Star Speed League" to "All Star Speed League",
    "MWPS" to "MWPS",
    "Florida Speed League" to "Florida Speed League",
    "GLSL" to "GLSL",
    "South Central Speed Skating" to "South Central Speed Skating",
    "SWPISL" to "SWPISL",
)

/** Role-change request options (mirrors iOS RoleRequestOptions). */
val ROLE_REQUEST_OPTIONS = listOf(
    "" to "No change",
    "coach" to "Coach",
    "league_director" to "League Director",
    "meet_director" to "Meet Director",
    "tabulator" to "Tabulator",
    "referee" to "Referee",
    "announcer" to "Announcer",
)
