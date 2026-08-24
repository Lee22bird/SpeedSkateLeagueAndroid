package com.speedskateleague.android.ui.profile

import androidx.activity.compose.BackHandler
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.speedskateleague.android.network.EditableProfileDto
import com.speedskateleague.android.network.MeProfile
import com.speedskateleague.android.network.PreferredEventsDto
import com.speedskateleague.android.network.ProfileUpdateRequest
import com.speedskateleague.android.ui.common.GenderSelector
import com.speedskateleague.android.ui.common.LEAGUE_REQUEST_OPTIONS
import com.speedskateleague.android.ui.common.OptionPicker
import com.speedskateleague.android.ui.common.PreferredEventsEditor
import com.speedskateleague.android.ui.common.ROLE_REQUEST_OPTIONS
import com.speedskateleague.android.ui.common.SkaterTextField
import com.speedskateleague.android.ui.theme.SslBackground
import com.speedskateleague.android.ui.theme.SslColors
import com.speedskateleague.android.ui.theme.SslPrimaryButton
import com.speedskateleague.android.ui.theme.SslSecondaryButton
import com.speedskateleague.android.ui.theme.SslSpacing
import com.speedskateleague.android.ui.theme.SslType
import com.speedskateleague.android.ui.theme.sslGlassCard

/** Android equivalent of ProfileCard.swift's hero card + identity grid, plus the
 *  native own-profile editor (EditProfileView). */
@Composable
fun ProfileScreen(viewModel: ProfileViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf(false) }

    fun exitEditor() { editing = false; viewModel.clearEditState() }

    SslBackground(modifier = Modifier.fillMaxSize()) {
        when {
            editing -> {
                BackHandler { exitEditor() }
                val editable = state.editable
                when {
                    editable != null -> ProfileEditor(
                        editable = editable,
                        isSaving = state.isSavingProfile,
                        errorMessage = state.editError,
                        onCancel = { exitEditor() },
                        onSave = { req -> viewModel.saveProfile(req) { ok -> if (ok) exitEditor() } },
                    )
                    state.editError != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(state.editError!!, style = SslType.body, color = SslColors.Urgent)
                            Spacer(Modifier.height(SslSpacing.sm))
                            SslSecondaryButton(text = "Back", onClick = { exitEditor() })
                        }
                    }
                    else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = SslColors.Blue)
                    }
                }
            }
            state.isLoading && state.profile == null -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = SslColors.Blue)
                }
            }
            state.profile == null -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(state.errorMessage ?: "Unable to load profile.", style = SslType.body)
                }
            }
            else -> ProfileContent(
                profile = state.profile!!,
                onEdit = { editing = true; viewModel.loadEditable() },
            )
        }
    }
}

@Composable
private fun ProfileContent(profile: MeProfile, onEdit: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(SslSpacing.md),
        verticalArrangement = Arrangement.spacedBy(SslSpacing.md),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .sslGlassCard()
                .padding(SslSpacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(CircleShape),
            ) {
                if (!profile.avatarUrl.isNullOrBlank()) {
                    AsyncImage(model = profile.avatarUrl, contentDescription = profile.fullName, modifier = Modifier.fillMaxSize())
                } else {
                    Box(modifier = Modifier.fillMaxSize().clip(CircleShape)) {
                        Text(
                            profile.fullName?.split(" ")?.mapNotNull { it.firstOrNull() }?.take(2)?.joinToString("") ?: "?",
                            style = SslType.title,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.size(SslSpacing.sm))
            Text(profile.fullName ?: "Unknown Skater", style = SslType.title)
            profile.sslSkaterId?.let { Text("SSL ID: $it", style = SslType.caption) }
            if (profile.roles.isNotEmpty()) {
                Spacer(modifier = Modifier.size(SslSpacing.xs))
                Text(profile.roles.joinToString(" · ") { it.uppercase() }, style = SslType.label, color = SslColors.Blue)
            }
        }

        IdentityGrid(profile)
        QuickStats(profile)
        SslPrimaryButton(text = "Edit Profile", onClick = onEdit)
    }
}

@Composable
private fun IdentityGrid(profile: MeProfile) {
    Column(
        modifier = Modifier.fillMaxWidth().sslGlassCard().padding(SslSpacing.md),
        verticalArrangement = Arrangement.spacedBy(SslSpacing.sm),
    ) {
        Text("IDENTITY", style = SslType.label)
        IdentityRow("Team", profile.team ?: "—")
        IdentityRow("League", profile.league ?: "—")
        IdentityRow("Helmet Number", profile.helmetNumber ?: "—")
        IdentityRow("Sponsor", profile.sponsor ?: "—")
    }
}

@Composable
private fun IdentityRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = SslType.caption)
        Text(value, style = SslType.body)
    }
}

@Composable
private fun QuickStats(profile: MeProfile) {
    Row(
        modifier = Modifier.fillMaxWidth().sslGlassCard().padding(SslSpacing.md),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        QuickStat("Race Results", profile.stats.raceResults)
        QuickStat("Time Trials", profile.stats.timeTrialResults)
        QuickStat("Official", profile.stats.officialAssignments)
    }
}

@Composable
private fun QuickStat(label: String, value: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$value", style = SslType.title)
        Text(label, style = SslType.caption)
    }
}

// ── Editor ───────────────────────────────────────────────────────────────────

@Composable
private fun ProfileEditor(
    editable: EditableProfileDto,
    isSaving: Boolean,
    errorMessage: String?,
    onCancel: () -> Unit,
    onSave: (ProfileUpdateRequest) -> Unit,
) {
    var fullName by remember { mutableStateOf(editable.fullName ?: "") }
    var helmet by remember { mutableStateOf(editable.helmetNumber ?: "") }
    var gender by remember { mutableStateOf(editable.gender ?: "") }
    var sponsor by remember { mutableStateOf(editable.sponsor ?: "") }
    var birthdate by remember { mutableStateOf(editable.birthdate ?: "") }
    var events by remember { mutableStateOf(editable.preferredEvents ?: PreferredEventsDto()) }

    // Prefill the request pickers with any standing pending request so the user
    // sees (and can cancel) it. Sending "" cancels; omitting leaves it unchanged.
    val loadedPendingLeague = editable.pendingLeague ?: ""
    val loadedPendingRole = editable.pendingRole ?: ""
    var requestedLeague by remember { mutableStateOf(loadedPendingLeague) }
    var requestedRole by remember { mutableStateOf(loadedPendingRole) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(SslSpacing.md),
        verticalArrangement = Arrangement.spacedBy(SslSpacing.sm),
    ) {
        item { Text("EDIT PROFILE", style = SslType.label) }
        editable.team?.takeUnless { it.isBlank() }?.let {
            item { Text("Team: $it", style = SslType.caption, color = SslColors.TextTertiary) }
        }

        item { SkaterTextField("Full Name", fullName) { fullName = it } }
        item { SkaterTextField("Helmet Number", helmet, keyboard = KeyboardType.Number) { helmet = it } }
        item { GenderSelector(gender) { gender = it } }
        item { SkaterTextField("Sponsor", sponsor) { sponsor = it } }
        item { SkaterTextField("Birthdate (YYYY-MM-DD)", birthdate) { birthdate = it } }
        item { PreferredEventsEditor(events) { events = it } }
        item { OptionPicker("REQUEST LEAGUE CHANGE", LEAGUE_REQUEST_OPTIONS, requestedLeague) { requestedLeague = it } }
        item { OptionPicker("REQUEST ROLE CHANGE", ROLE_REQUEST_OPTIONS, requestedRole) { requestedRole = it } }

        if (errorMessage != null) {
            item { Text(errorMessage, style = SslType.caption, color = SslColors.Urgent) }
        }

        item {
            Spacer(Modifier.height(SslSpacing.sm))
            Row(horizontalArrangement = Arrangement.spacedBy(SslSpacing.sm)) {
                SslSecondaryButton(text = "Cancel", modifier = Modifier.weight(1f), onClick = onCancel)
                SslPrimaryButton(
                    text = "Save",
                    modifier = Modifier.weight(1f),
                    loading = isSaving,
                    onClick = {
                        onSave(
                            ProfileUpdateRequest(
                                fullName = fullName.trim(),
                                helmetNumber = helmet.trim(),
                                gender = gender,
                                sponsor = sponsor.trim(),
                                birthdate = birthdate.trim().ifBlank { null },
                                // Send pending_* only when there's a request or a standing one to
                                // preserve/cancel; "" cancels, matching iOS's apiBody logic.
                                pendingLeague = if (requestedLeague.isNotEmpty() || loadedPendingLeague.isNotEmpty()) requestedLeague else null,
                                pendingRole = if (requestedRole.isNotEmpty() || loadedPendingRole.isNotEmpty()) requestedRole else null,
                                preferredEvents = events,
                            ),
                        )
                    },
                )
            }
        }
    }
}
