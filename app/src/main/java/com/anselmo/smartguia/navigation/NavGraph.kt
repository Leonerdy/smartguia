package com.anselmo.smartguia.navigation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navigation
import com.anselmo.smartguia.auth.ui.ForgotPasswordScreen
import com.anselmo.smartguia.auth.ui.LoginScreen
import com.anselmo.smartguia.auth.ui.RegisterScreen
import com.anselmo.smartguia.feature.onboarding.ui.OnboardingScreen
import com.anselmo.smartguia.auth.ui.ProfileScreen
import com.anselmo.smartguia.feature.ai.ui.AIInsightsScreen
import com.anselmo.smartguia.feature.ai.ui.ChatScreen
import com.anselmo.smartguia.feature.health.ui.BmiDetailScreen
import com.anselmo.smartguia.feature.health.ui.GoalsScreen
import com.anselmo.smartguia.feature.health.ui.HealthDashboardScreen
import com.anselmo.smartguia.feature.health.ui.CaloriesHistoryScreen
import com.anselmo.smartguia.feature.health.ui.HeartRateHistoryScreen
import com.anselmo.smartguia.feature.health.ui.MacroDetailScreen
import com.anselmo.smartguia.feature.health.ui.SleepHistoryScreen
import com.anselmo.smartguia.feature.health.ui.StepsHistoryScreen
import com.anselmo.smartguia.feature.health.ui.WeightHistoryScreen
import com.anselmo.smartguia.feature.camera.ui.FoodPhotoScreen
import com.anselmo.smartguia.feature.paywall.ui.PaywallScreen

@Composable
fun SmartGuiaNavGraph(
    navController: NavHostController,
    startDestination: AppRoute,
    onRequestHealthPermissions: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
) {
    NavHost(navController = navController, startDestination = startDestination) {

        // Unauthenticated zone — no bottom bar
        composable<AppRoute.Login> {
            LoginScreen(
                onNavigateToHealth = {
                    navController.navigate(AppRoute.Onboarding) {
                        popUpTo<AppRoute.Login> { inclusive = true }
                    }
                },
                onNavigateToRegister = {
                    navController.navigate(AppRoute.Register)
                },
                onNavigateToForgotPassword = {
                    navController.navigate(AppRoute.ForgotPassword)
                },
            )
        }

        composable<AppRoute.Register> {
            RegisterScreen(
                onNavigateToHealth = {
                    navController.navigate(AppRoute.Onboarding) {
                        popUpTo<AppRoute.Login> { inclusive = true }
                    }
                },
                onNavigateBack = { navController.navigateUp() },
            )
        }

        composable<AppRoute.ForgotPassword> {
            ForgotPasswordScreen(
                onNavigateBack = { navController.navigateUp() },
            )
        }

        // First-run zone — no bottom bar (runs once after authentication)
        composable<AppRoute.Onboarding> {
            OnboardingScreen(
                onOnboardingComplete = {
                    navController.navigate(AppRoute.MainGraph) {
                        popUpTo<AppRoute.Onboarding> { inclusive = true }
                    }
                }
            )
        }

        // Authenticated zone — nested graph, bottom bar visible
        navigation<AppRoute.MainGraph>(startDestination = AppRoute.Health) {

            composable<AppRoute.Health> {
                HealthDashboardScreen(
                    onRequestPermissions = onRequestHealthPermissions,
                    onNavigateToAI = {
                        navController.navigate(AppRoute.Insights) {
                            popUpTo(AppRoute.MainGraph::class) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onNavigateToWeightHistory = {
                        navController.navigate(AppRoute.WeightHistory)
                    },
                    onNavigateToStepsHistory = {
                        navController.navigate(AppRoute.StepsHistory)
                    },
                    onNavigateToCaloriesHistory = {
                        navController.navigate(AppRoute.CaloriesHistory)
                    },
                    onNavigateToHeartRateHistory = {
                        navController.navigate(AppRoute.HeartRateHistory)
                    },
                    onNavigateToGoals = {
                        navController.navigate(AppRoute.Goals)
                    },
                    onNavigateToBmiDetail = {
                        navController.navigate(AppRoute.BmiDetail)
                    },
                    onNavigateToSleepHistory = {
                        navController.navigate(AppRoute.SleepHistory)
                    },
                    onNavigateToMacroDetail = {
                        navController.navigate(AppRoute.MacroDetail)
                    },
                    onNavigateToFoodPhoto = {
                        navController.navigate(AppRoute.FoodPhoto)
                    },
                    contentPadding = contentPadding,
                )
            }

            composable<AppRoute.WeightHistory> {
                WeightHistoryScreen(
                    onNavigateBack = { navController.navigateUp() },
                )
            }

            composable<AppRoute.StepsHistory> {
                StepsHistoryScreen(
                    onNavigateBack = { navController.navigateUp() },
                )
            }

            composable<AppRoute.CaloriesHistory> {
                CaloriesHistoryScreen(
                    onNavigateBack = { navController.navigateUp() },
                )
            }

            composable<AppRoute.HeartRateHistory> {
                HeartRateHistoryScreen(
                    onNavigateBack = { navController.navigateUp() },
                )
            }

            composable<AppRoute.BmiDetail> {
                BmiDetailScreen(
                    onNavigateBack = { navController.navigateUp() },
                )
            }

            composable<AppRoute.SleepHistory> {
                SleepHistoryScreen(
                    onNavigateBack = { navController.navigateUp() },
                )
            }

            composable<AppRoute.MacroDetail> {
                MacroDetailScreen(
                    onNavigateBack = { navController.navigateUp() },
                    onNavigateToPaywall = { trigger ->
                        navController.navigate(AppRoute.Paywall(trigger.name))
                    },
                )
            }

            composable<AppRoute.Paywall> {
                PaywallScreen(
                    onNavigateBack = { navController.navigateUp() },
                    onPurchaseSuccess = { navController.navigateUp() },
                )
            }

            composable<AppRoute.FoodPhoto> {
                FoodPhotoScreen(
                    onNavigateBack = { navController.navigateUp() },
                    onNavigateToPaywall = { trigger ->
                        navController.navigate(AppRoute.Paywall(trigger.name))
                    },
                )
            }

            composable<AppRoute.Goals> {
                GoalsScreen(
                    onNavigateBack = { navController.navigateUp() },
                )
            }

            composable<AppRoute.Chat> {
                ChatScreen(
                    contentPadding = contentPadding,
                    onNavigateToPaywall = { trigger ->
                        navController.navigate(AppRoute.Paywall(trigger.name))
                    },
                )
            }

            composable<AppRoute.Insights> {
                AIInsightsScreen(contentPadding = contentPadding)
            }

            composable<AppRoute.Profile> {
                ProfileScreen(
                    onSignedOut = {
                        navController.navigate(AppRoute.Login) {
                            popUpTo<AppRoute.MainGraph> { inclusive = true }
                        }
                    }
                )
            }
        }
    }
}
