@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.speedskateleague.android.ui.myskaters

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.speedskateleague.android.network.ChildDto
import com.speedskateleague.android.network.ChildEditRequest
import com.speedskateleague.android.network.PreferredEventsDto
import com.speedskateleague.android.ui.coach.coachFieldColors
import com.speedskateleague.android.ui.theme.SslBackground
import com.speedskateleague.android.ui.theme.SslColors
import com.speedskateleague.android.ui.theme.SslPrimaryButton
import com.speedskateleague.android.ui.theme.SslRadius
import com.speedskateleague.android.ui.theme.SslSecondaryButton
import com.speedskateleague.android.ui.theme.SslSpacing
import com.speedskateleague.android.ui.theme.SslType
import com.speedskateleague.android.ui.theme.sslGlassCard

/** Add (child == null) or edit target for the form. */
private data class EditTarget(val child: ChildDto?)

@Composable
fun MySkatersScreen() {
    val viewModel: MySkatersViewModel = viewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<EditTarget?>(null) }

    SslBackground(modifier = Modifier.fillMaxSize()) {
        if (editing != null) {
            // Let the system back button return to the list instead of leaving the screen.
            BackHandler { editing = null }
            val target = editing!!
            ChildEditor(
                existing = target.child,
                isSaving = state.isSaving,
                errorMessage = state.message,
                onCancel = { viewModel.clearMessage(); editing = null },
                onSave = { request ->
                    viewModel.save(target.child?.id, request) { ok -> if (ok) editing = null }
                },
                onDelete = target.child?.let { child ->
                    { viewModel.delete(child.id) { ok -> if (ok) editing = null } }
                },
            )
        } else {
            ChildrenList(
                state = state,
                onAdd = { viewModel.clearMessage(); editing = EditTarget(null) },
                onEdit = { viewModel.clearMessage(); editing = EditTarget(it) },
                onRetry = viewModel::load,
            )
        }
    }
}

// ── List ─────────────────────────────────────────────────────────────────────

@Composable
private fun ChildrenList(
    state: MySkatersUiState,
    onAdd: () -> Unit,
    onEdit: (ChildDto) -> Unit,
    onRetry: () -> Unit,
) {
    when {
        state.isLoading && !state.hasLoadedOnce -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = SslColors.Blue)
            }
        }
        else -> {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(SslSpacing.md),
                verticalArrangement = Arrangement.spacedBy(SslSpacing.sm),
            ) {
                item {
                    Text(
                        "Skaters you manage. Add each of your children to register them for meets.",
                        style = SslType.caption,
                        color = SslColors.TextSecondary,
                    )
                }
                item {
                    SslPrimaryButton(text = "Add a Skater", onClick = onAdd)
                    Spacer(Modifier.height(SslSpacing.xs))
                }

                if (state.children.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth().sslGlassCard().padding(SslSpacing.lg),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                state.message ?: "No skaters yet.",
                                style = SslType.body,
                                color = SslColors.TextSecondary,
                                textAlign = TextAlign.Center,
                            )
                            if (state.message != null) {
                                Spacer(Modifier.height(SslSpacing.sm))
                                SslSecondaryButton(text = "Retry", onClick = onRetry)
                            }
                        }
                    }
                } else {
                    items(state.children.size) { index ->
                        ChildCard(child = state.children[index], onClick = { onEdit(state.children[index]) })
                    }
                }
            }
        }
    }
}

@Composable
private fun ChildCard(child: ChildDto, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .sslGlassCard()
            .clickable { onClick() }
            .padding(SslSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SslSpacing.md),
    ) {
        Box(
            modifier = Modifier.size(46.dp).clip(CircleShape).background(SslColors.GlassFill),
            contentAlignment = Alignment.Center,
        ) {
            Text(child.initials, style = SslType.body, color = SslColors.Blue)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(child.displayName, style = SslType.headline)
            Text(child.sslIdDisplay, style = SslType.caption, color = SslColors.TextTertiary)
            val meta = listOfNotNull(
                child.team?.takeUnless { it.isBlank() },
                child.ageGroup?.takeUnless { it.isBlank() },
            ).joinToString(" · ")
            if (meta.isNotEmpty()) {
                Text(meta, style = SslType.caption, color = SslColors.TextSecondary)
            }
        }
        child.duesStatus?.takeUnless { it.isBlank() }?.let { dues ->
            DuesBadge(dues)
        }
    }
}

@Composable
private fun DuesBadge(status: String) {
    val paid = status.equals("paid", ignoreCase = true)
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(SslRadius.sm))
            .background((if (paid) SslColors.Blue else SslColors.Orange).copy(alpha = 0.18f))
            .padding(horizontal = SslSpacing.sm, vertical = 4.dp),
    ) {
        Text(
            status.replaceFirstChar { it.uppercase() },
            style = SslType.label,
            color = if (paid) SslColors.Blue else SslColors.Orange,
        )
    }
}

// ── Editor ───────────────────────────────────────────────────────────────────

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

@Composable
private fun ChildEditor(
    existing: ChildDto?,
    isSaving: Boolean,
    errorMessage: String?,
    onCancel: () -> Unit,
    onSave: (ChildEditRequest) -> Unit,
    onDelete: (() -> Unit)?,
) {
    val key = existing?.id ?: "new"
    var fullName by remember(key) { mutableStateOf(existing?.fullName ?: "") }
    var helmet by remember(key) { mutableStateOf(existing?.helmetNumber ?: "") }
    var gender by remember(key) { mutableStateOf(existing?.gender ?: "") }
    var sponsor by remember(key) { mutableStateOf(existing?.sponsor ?: "") }
    var birthdate by remember(key) { mutableStateOf(existing?.birthdate ?: "") }
    var events by remember(key) { mutableStateOf(existing?.preferredEvents ?: PreferredEventsDto()) }
    var confirmDelete by remember(key) { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(SslSpacing.md),
        verticalArrangement = Arrangement.spacedBy(SslSpacing.sm),
    ) {
        item {
            Text(if (existing == null) "ADD A SKATER" else "EDIT SKATER", style = SslType.label)
            existing?.sslIdDisplay?.let { Text(it, style = SslType.caption, color = SslColors.TextTertiary) }
        }

        item { Field("Full Name", fullName) { fullName = it } }
        item { Field("Helmet Number", helmet, keyboard = KeyboardType.Number) { helmet = it } }
        item { GenderSelector(gender) { gender = it } }
        item { Field("Sponsor", sponsor) { sponsor = it } }
        item { Field("Birthdate (YYYY-MM-DD)", birthdate) { birthdate = it } }

        item {
            Text("PREFERRED EVENTS", style = SslType.label, modifier = Modifier.padding(top = SslSpacing.sm))
        }
        // Two toggle chips per row.
        items(EVENT_TOGGLES.chunked(2).size) { rowIndex ->
            val pair = EVENT_TOGGLES.chunked(2)[rowIndex]
            Row(horizontalArrangement = Arrangement.spacedBy(SslSpacing.sm)) {
                pair.forEach { toggle ->
                    ToggleChip(
                        label = toggle.label,
                        selected = toggle.get(events),
                        modifier = Modifier.weight(1f),
                    ) { events = toggle.set(events, !toggle.get(events)) }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        if (errorMessage != null) {
            item {
                Text(errorMessage, style = SslType.caption, color = SslColors.Urgent, modifier = Modifier.padding(top = SslSpacing.xs))
            }
        }

        item {
            Spacer(Modifier.height(SslSpacing.sm))
            Row(horizontalArrangement = Arrangement.spacedBy(SslSpacing.sm)) {
                SslSecondaryButton(text = "Cancel", modifier = Modifier.weight(1f), onClick = onCancel)
                SslPrimaryButton(
                    text = if (existing == null) "Add" else "Save",
                    modifier = Modifier.weight(1f),
                    loading = isSaving,
                    onClick = {
                        onSave(
                            ChildEditRequest(
                                fullName = fullName.trim(),
                                helmetNumber = helmet.trim(),
                                gender = gender,
                                sponsor = sponsor.trim(),
                                birthdate = birthdate.trim().ifBlank { null },
                                // ADD: null so the backend defaults to the parent's team.
                                // EDIT: round-trip existing team (PUT is a full overwrite).
                                team = if (existing == null) null else (existing.team ?: ""),
                                preferredEvents = events,
                            ),
                        )
                    },
                )
            }
        }

        if (onDelete != null) {
            item {
                Spacer(Modifier.height(SslSpacing.xs))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(SslRadius.md))
                        .background(SslColors.Urgent.copy(alpha = 0.14f))
                        .clickable(enabled = !isSaving) { confirmDelete = true }
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Remove Skater", style = SslType.body, color = SslColors.Urgent)
                }
            }
        }
    }

    if (confirmDelete && onDelete != null) {
        AlertDialog(
            containerColor = SslColors.Panel,
            onDismissRequest = { confirmDelete = false },
            title = { Text("Remove skater?", color = SslColors.TextPrimary) },
            text = {
                Text(
                    "This removes ${existing?.displayName ?: "this skater"} from your account. You can add them again later.",
                    color = SslColors.TextSecondary,
                )
            },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete() }) {
                    Text("Remove", color = SslColors.Urgent)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("Cancel", color = SslColors.TextSecondary)
                }
            },
        )
    }
}

@Composable
private fun Field(
    label: String,
    value: String,
    keyboard: KeyboardType = KeyboardType.Text,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = keyboard),
        modifier = Modifier.fillMaxWidth(),
        colors = coachFieldColors(),
    )
}

@Composable
private fun GenderSelector(selected: String, onSelect: (String) -> Unit) {
    Column {
        Text("GENDER", style = SslType.label)
        Spacer(Modifier.height(SslSpacing.xs))
        Row(horizontalArrangement = Arrangement.spacedBy(SslSpacing.sm)) {
            listOf("Male", "Female").forEach { option ->
                ToggleChip(
                    label = option,
                    selected = selected.equals(option, ignoreCase = true),
                    modifier = Modifier.weight(1f),
                ) {
                    // Tap again to clear (matches iOS's "" unset state).
                    onSelect(if (selected.equals(option, ignoreCase = true)) "" else option)
                }
            }
        }
    }
}

@Composable
private fun ToggleChip(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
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
