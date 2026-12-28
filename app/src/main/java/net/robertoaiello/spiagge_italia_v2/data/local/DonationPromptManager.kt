package net.robertoaiello.spiagge_italia_v2.data.local

import android.content.Context

data class DonationPromptState(
    val openCount: Int = 0,
    val nextPromptAt: Int = DonationPromptManager.INITIAL_PROMPT_OPEN_COUNT,
    val donated: Boolean = false,
    val dismissedForever: Boolean = false,
)

object DonationPromptManager {

    const val INITIAL_PROMPT_OPEN_COUNT = 5
    const val SNOOZE_OPEN_COUNT = 15

    private const val PREFS_NAME = "spiagge_italia_prefs"
    private const val KEY_OPEN_COUNT = "donation_open_count"
    private const val KEY_NEXT_PROMPT_AT = "donation_next_prompt_at"
    private const val KEY_DONATED = "donation_donated"
    private const val KEY_DISMISSED_FOREVER = "donation_dismissed_forever"

    fun onAppOpen(state: DonationPromptState): Pair<DonationPromptState, Boolean> {
        val nextCount = state.openCount + 1
        val updated = state.copy(openCount = nextCount)
        val shouldShow = !updated.donated &&
            !updated.dismissedForever &&
            nextCount >= updated.nextPromptAt
        return updated to shouldShow
    }

    fun onSnooze(state: DonationPromptState): DonationPromptState =
        state.copy(nextPromptAt = state.openCount + SNOOZE_OPEN_COUNT)

    fun onDismissForever(state: DonationPromptState): DonationPromptState =
        state.copy(dismissedForever = true)

    fun onDonated(state: DonationPromptState): DonationPromptState =
        state.copy(donated = true)

    fun recordAppOpenAndShouldShow(context: Context): Boolean {
        val state = readState(context)
        val (updated, shouldShow) = onAppOpen(state)
        writeState(context, updated)
        return shouldShow
    }

    fun markSnoozed(context: Context) {
        val updated = onSnooze(readState(context))
        writeState(context, updated)
    }

    fun markDismissedForever(context: Context) {
        val updated = onDismissForever(readState(context))
        writeState(context, updated)
    }

    fun markDonated(context: Context) {
        val updated = onDonated(readState(context))
        writeState(context, updated)
    }

    private fun readState(context: Context): DonationPromptState {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return DonationPromptState(
            openCount = prefs.getInt(KEY_OPEN_COUNT, 0),
            nextPromptAt = prefs.getInt(KEY_NEXT_PROMPT_AT, INITIAL_PROMPT_OPEN_COUNT),
            donated = prefs.getBoolean(KEY_DONATED, false),
            dismissedForever = prefs.getBoolean(KEY_DISMISSED_FOREVER, false),
        )
    }

    private fun writeState(context: Context, state: DonationPromptState) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_OPEN_COUNT, state.openCount)
            .putInt(KEY_NEXT_PROMPT_AT, state.nextPromptAt)
            .putBoolean(KEY_DONATED, state.donated)
            .putBoolean(KEY_DISMISSED_FOREVER, state.dismissedForever)
            .apply()
    }
}
