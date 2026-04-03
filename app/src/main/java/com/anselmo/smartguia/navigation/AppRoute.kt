package com.anselmo.smartguia.navigation

import kotlinx.serialization.Serializable

/**
 * Type-safe navigation routes for the entire app.
 * @Serializable enables compile-time route validation — typos become compile errors.
 *
 * [Login] is the unauthenticated zone (no bottom bar).
 * [MainGraph] is the authenticated nested graph entry point (bottom bar visible).
 * Tab destinations ([Health], [Chat], [Insights], [Profile]) are children of [MainGraph].
 */
@Serializable
sealed class AppRoute {
    @Serializable data object Login           : AppRoute()
    @Serializable data object Register       : AppRoute()
    @Serializable data object ForgotPassword : AppRoute()
    @Serializable data object Onboarding     : AppRoute()
    @Serializable data object MainGraph     : AppRoute()
    @Serializable data object Health        : AppRoute()
    @Serializable data object Chat          : AppRoute()
    @Serializable data object Insights      : AppRoute()
    @Serializable data object Profile       : AppRoute()
    @Serializable data object WeightHistory : AppRoute()
    @Serializable data object StepsHistory      : AppRoute()
    @Serializable data object CaloriesHistory   : AppRoute()
    @Serializable data object HeartRateHistory  : AppRoute()
    @Serializable data object Goals             : AppRoute()
    @Serializable data object BmiDetail         : AppRoute()
    @Serializable data object SleepHistory      : AppRoute()
    @Serializable data object MacroDetail       : AppRoute()
    @Serializable data class  Paywall(val trigger: String) : AppRoute()
    @Serializable data object FoodPhoto : AppRoute()
}
