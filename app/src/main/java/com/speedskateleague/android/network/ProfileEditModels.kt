package com.speedskateleague.android.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The editable slice of the signed-in user's own profile, decoded from GET /api/me
 * (which returns more than the lean MeProfile models). Mirrors EditableProfileDTO
 * in ProfileEditing.swift (iOS).
 */
@Serializable
data class EditableProfileDto(
    @SerialName("full_name") val fullName: String? = null,
    @Serializable(with = FlexibleIdSerializer::class) @SerialName("helmet_number") val helmetNumber: String? = null,
    val sponsor: String? = null,
    val team: String? = null,
    val league: String? = null,
    val birthdate: String? = null,
    val gender: String? = null,
    @SerialName("pending_role") val pendingRole: String? = null,
    @SerialName("pending_league") val pendingLeague: String? = null,
    @SerialName("preferred_events") val preferredEvents: PreferredEventsDto? = null,
)

/**
 * Body for POST /api/mobile/profile/update. Mirrors SkaterEditFields.apiBody for
 * the OWN profile: it's a partial update server-side (never wipes unsent fields).
 * [birthdate] / [pendingLeague] / [pendingRole] are omitted when null (relies on
 * the client Json's default encodeDefaults=false). Send an explicit "" for
 * pending_* to CANCEL a standing request; omit to leave it unchanged.
 */
@Serializable
data class ProfileUpdateRequest(
    @SerialName("full_name") val fullName: String,
    @SerialName("helmet_number") val helmetNumber: String,
    val gender: String,
    val sponsor: String,
    val birthdate: String? = null,
    @SerialName("pending_league") val pendingLeague: String? = null,
    @SerialName("pending_role") val pendingRole: String? = null,
    @SerialName("preferred_events") val preferredEvents: PreferredEventsDto,
)
