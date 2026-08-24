@file:OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)

package com.speedskateleague.android.network

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Preferred-event flags. Keys are camelCase on the wire (matches iOS
 * PreferredEvents.apiDictionary and the server's stored object). Marked
 * EncodeDefault.ALWAYS so a request always sends all eight keys — an empty
 * `{}` (which is what plain default-omission would produce for an all-false
 * set) is not the same signal to the backend as an explicit all-false object.
 */
@Serializable
data class PreferredEventsDto(
    @EncodeDefault(EncodeDefault.Mode.ALWAYS) val challengeUp: Boolean = false,
    @EncodeDefault(EncodeDefault.Mode.ALWAYS) val novice: Boolean = false,
    @EncodeDefault(EncodeDefault.Mode.ALWAYS) val elite: Boolean = false,
    @EncodeDefault(EncodeDefault.Mode.ALWAYS) val open: Boolean = false,
    @EncodeDefault(EncodeDefault.Mode.ALWAYS) val quad: Boolean = false,
    @EncodeDefault(EncodeDefault.Mode.ALWAYS) val relays: Boolean = false,
    @EncodeDefault(EncodeDefault.Mode.ALWAYS) val diaperDash: Boolean = false,
    @EncodeDefault(EncodeDefault.Mode.ALWAYS) val skateability: Boolean = false,
)

/**
 * One registered child, from GET /api/my-children. Mirrors SSLChild / SSLChildDTO
 * in MySkaters.swift (iOS). `helmet_number` may arrive as a string or a number.
 */
@Serializable
data class ChildDto(
    @Serializable(with = FlexibleIdSerializer::class) val id: String,
    @SerialName("ssl_skater_id") val sslSkaterId: String? = null,
    @SerialName("full_name") val fullName: String? = null,
    val team: String? = null,
    val gender: String? = null,
    val birthdate: String? = null,
    @Serializable(with = FlexibleIdSerializer::class) @SerialName("helmet_number") val helmetNumber: String? = null,
    @SerialName("dues_status") val duesStatus: String? = null,
    val sponsor: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("profile_photo_url") val profilePhotoUrl: String? = null,
    @SerialName("team_status") val teamStatus: String? = null,
    @SerialName("age_group") val ageGroup: String? = null,
    @SerialName("preferred_events") val preferredEvents: PreferredEventsDto? = null,
) {
    val displayName: String get() = fullName?.trim().takeUnless { it.isNullOrEmpty() } ?: "Skater"

    val initials: String
        get() {
            val letters = displayName.split(" ").mapNotNull { it.firstOrNull() }.take(2)
            return letters.joinToString("").uppercase().ifEmpty { "SS" }
        }

    val sslIdDisplay: String get() = sslSkaterId?.trim().takeUnless { it.isNullOrEmpty() } ?: "SSL ID pending"

    /** avatar_url, falling back to profile_photo_url, or null. */
    val avatar: String? get() = avatarUrl?.takeUnless { it.isBlank() } ?: profilePhotoUrl?.takeUnless { it.isBlank() }
}

/**
 * Body for POST /api/children/add and PUT /api/children/{id}. Mirrors
 * SkaterEditFields.apiBody for a child (no role/league-request fields — children
 * don't request roles).
 *
 * For ADD, leave [team] null so the backend defaults it to the parent's team.
 * For UPDATE, round-trip the child's existing team (PUT is a full overwrite, so
 * omitting it would blank the team). [birthdate] is omitted when null. This
 * relies on the client Json using the default encodeDefaults=false so null
 * fields drop out of the request — same contract iOS's apiBody expresses by
 * only inserting keys it wants to send.
 */
@Serializable
data class ChildEditRequest(
    @SerialName("full_name") val fullName: String,
    @SerialName("helmet_number") val helmetNumber: String,
    val gender: String,
    val sponsor: String,
    val birthdate: String? = null,
    val team: String? = null,
    @SerialName("preferred_events") val preferredEvents: PreferredEventsDto,
)
