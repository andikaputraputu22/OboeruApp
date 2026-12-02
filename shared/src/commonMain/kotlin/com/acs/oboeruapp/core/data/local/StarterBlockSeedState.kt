package com.acs.oboeruapp.core.data.local

import kotlin.concurrent.Volatile

/**
 * Shared flag tracking whether starter deck blocks have been checked/seeded
 * for the current local user session. Reset on logout or account switch so
 * a newly authenticated user receives starter blocks if they have none.
 */
class StarterBlockSeedState {
    @Volatile
    var isChecked: Boolean = false

    fun markChecked() {
        isChecked = true
    }

    fun reset() {
        isChecked = false
    }
}
