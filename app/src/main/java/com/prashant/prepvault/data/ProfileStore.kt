package com.prashant.prepvault.data

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The profile in SharedPreferences. Null until the welcome screen has been completed. */
class ProfileStore(context: Context) {
    private val prefs = context.getSharedPreferences("profile", Context.MODE_PRIVATE)
    private val _profile = MutableStateFlow(read())
    val profile: StateFlow<Profile?> = _profile.asStateFlow()

    val current: Profile? get() = _profile.value

    fun save(profile: Profile) {
        prefs.edit {
            putString(KEY_NAME, profile.name)
            putString(KEY_ORGANISATION, profile.organisation)
            putString(KEY_ROLE, profile.targetRole)
            putLong(KEY_GOAL, profile.goalDate ?: 0L)
        }
        _profile.value = profile
    }

    private fun read(): Profile? {
        val name = prefs.getString(KEY_NAME, null) ?: return null
        return Profile(
            name = name,
            organisation = prefs.getString(KEY_ORGANISATION, "").orEmpty(),
            targetRole = prefs.getString(KEY_ROLE, "").orEmpty(),
            goalDate = prefs.getLong(KEY_GOAL, 0L).takeIf { it > 0 },
        )
    }

    private companion object {
        const val KEY_NAME = "name"
        const val KEY_ORGANISATION = "organisation"
        const val KEY_ROLE = "target_role"
        const val KEY_GOAL = "goal_date"
    }
}
