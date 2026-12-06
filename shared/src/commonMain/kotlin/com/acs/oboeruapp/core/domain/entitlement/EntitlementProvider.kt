package com.acs.oboeruapp.core.domain.entitlement

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Abstraction for subscription / pro content access gating.
 * Swap the Koin binding when RevenueCat, Google Play Billing, or Apple StoreKit is integrated.
 */
interface EntitlementProvider {
    val isPro: StateFlow<Boolean>

    fun canAccessUnit(isFree: Boolean): Boolean = isFree || isPro.value
}

/**
 * Default MVP 2 provider keeping all curriculum units unlocked during development & open beta
 * while preserving `is_free` metadata and locked UI states for future subscription launch.
 */
class OpenBetaEntitlementProvider : EntitlementProvider {
    private val _isPro = MutableStateFlow(true)
    override val isPro: StateFlow<Boolean> = _isPro.asStateFlow()
}
