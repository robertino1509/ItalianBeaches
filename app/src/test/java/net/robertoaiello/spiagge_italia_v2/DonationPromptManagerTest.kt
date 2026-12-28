package net.robertoaiello.spiagge_italia_v2

import net.robertoaiello.spiagge_italia_v2.data.local.DonationPromptManager
import net.robertoaiello.spiagge_italia_v2.data.local.DonationPromptState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DonationPromptManagerTest {

    @Test
    fun `shows on 5th open and not before`() {
        var state = DonationPromptState()
        repeat(4) {
            val (next, shouldShow) = DonationPromptManager.onAppOpen(state)
            state = next
            assertFalse(shouldShow)
        }
        val (fifth, shouldShowOnFifth) = DonationPromptManager.onAppOpen(state)
        assertTrue(shouldShowOnFifth)
        assertTrue(fifth.openCount == 5)
    }

    @Test
    fun `snoozing later delays next prompt by 15 opens`() {
        var state = DonationPromptState(openCount = 5)
        state = DonationPromptManager.onSnooze(state)

        // Opens 6..19 should not show
        repeat(14) {
            val (next, shouldShow) = DonationPromptManager.onAppOpen(state)
            state = next
            assertFalse(shouldShow)
        }
        // Open 20 should show
        val (open20, shouldShowOn20) = DonationPromptManager.onAppOpen(state)
        assertTrue(shouldShowOn20)
        assertTrue(open20.openCount == 20)
    }

    @Test
    fun `never shows again after dismiss forever or donation`() {
        var dismissed = DonationPromptManager.onDismissForever(DonationPromptState(openCount = 5))
        repeat(30) {
            val (next, shouldShow) = DonationPromptManager.onAppOpen(dismissed)
            dismissed = next
            assertFalse(shouldShow)
        }

        var donated = DonationPromptManager.onDonated(DonationPromptState(openCount = 5))
        repeat(30) {
            val (next, shouldShow) = DonationPromptManager.onAppOpen(donated)
            donated = next
            assertFalse(shouldShow)
        }
    }
}
