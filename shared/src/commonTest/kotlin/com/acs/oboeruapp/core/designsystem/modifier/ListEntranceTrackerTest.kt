package com.acs.oboeruapp.core.designsystem.modifier

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ListEntranceTrackerTest {

    @Test
    fun claimsAnimationOncePerItemUpToMaxIndex() {
        val tracker = ListEntranceTracker()

        assertTrue(tracker.claimAnimation(itemKey = "item_0", index = 0, maxAnimatedIndex = 6))
        assertFalse(tracker.claimAnimation(itemKey = "item_0", index = 0, maxAnimatedIndex = 6))
        assertTrue(tracker.claimAnimation(itemKey = "item_5", index = 5, maxAnimatedIndex = 6))
        assertFalse(tracker.claimAnimation(itemKey = "item_6", index = 6, maxAnimatedIndex = 6))
        assertFalse(tracker.claimAnimation(itemKey = "item_neg", index = -1, maxAnimatedIndex = 6))
    }

    @Test
    fun zeroOrNegativeCapNeverAnimates() {
        val tracker = ListEntranceTracker()
        assertFalse(tracker.claimAnimation(itemKey = "a", index = 0, maxAnimatedIndex = 0))
        assertFalse(tracker.claimAnimation(itemKey = "b", index = 0, maxAnimatedIndex = -3))
    }
}
