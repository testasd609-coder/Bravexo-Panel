package com.example.ui

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.BravexoInteractiveWebOverlay
import com.example.ui.i18n.LocalBravexoStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.screens.ApplicationScreen
import com.example.ui.screens.ClientPanelScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.theme.BravexoColors
import com.example.ui.theme.BravexoTheme

const val ROUTE_LOGIN = "login"
const val ROUTE_APPLICATION = "application"
const val ROUTE_PANEL = "client_panel"

@Composable
fun BravexoApp(
    viewModel: BravexoViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Keep continuous synchronization active in foreground and refresh immediately on resume
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.onAppForegrounded()
                Lifecycle.Event.ON_PAUSE -> viewModel.onAppBackgrounded()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Dynamically adjust system bar icon brightness for Light vs Dark themes
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        val insetsController = WindowCompat.getInsetsController(window, view)
        val useLightBars = !uiState.themeMode.isDark
        insetsController.isAppearanceLightStatusBars = useLightBars
        insetsController.isAppearanceLightNavigationBars = useLightBars
    }

    BravexoTheme(themeMode = uiState.themeMode) {
        CompositionLocalProvider(
            LocalBravexoStrings provides stringsFor(uiState.language),
        ) {
            BravexoAppContent(
                uiState = uiState,
                viewModel = viewModel,
            )
        }
    }
}

@Composable
private fun BravexoAppContent(
    uiState: BravexoUiState,
    viewModel: BravexoViewModel,
) {
    val palette = BravexoColors.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.isAuthenticated) {
        val currentRoute = navController.currentDestination?.route
        if (uiState.isAuthenticated && currentRoute != ROUTE_PANEL) {
            navController.navigate(ROUTE_PANEL) {
                popUpTo(ROUTE_LOGIN) { inclusive = true }
                launchSingleTop = true
            }
        } else if (!uiState.isAuthenticated && currentRoute == ROUTE_PANEL) {
            navController.navigate(ROUTE_LOGIN) {
                popUpTo(ROUTE_PANEL) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(uiState.feedbackMessage) {
        val msg = uiState.feedbackMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = ROUTE_LOGIN,
            modifier = Modifier.fillMaxSize(),
        ) {
            composable(ROUTE_LOGIN) {
                LoginScreen(
                    uiState = uiState,
                    onIdentifierChanged = viewModel::onLoginIdentifierChanged,
                    onPasswordChanged = viewModel::onLoginPasswordChanged,
                    onRememberChanged = viewModel::onRememberSessionChanged,
                    onSubmitLogin = viewModel::submitLogin,
                    onOpenApplication = {
                        viewModel.resetApplicationState()
                        navController.navigate(ROUTE_APPLICATION)
                    },
                    onOpenInteractiveWebLogin = viewModel::openInteractiveWebLogin,
                    onRetryConnection = viewModel::recheckConnection,
                    onToggleTheme = viewModel::toggleDarkLightTheme,
                    onSelectLanguage = viewModel::selectLanguage,
                )
            }

            composable(ROUTE_APPLICATION) {
                ApplicationScreen(
                    uiState = uiState,
                    onUpdateDraft = viewModel::updateApplicationDraft,
                    onProceedToVerify = viewModel::proceedToApplicationVerification,
                    onBackToEdit = viewModel::backToEditApplication,
                    onSubmitToBravexo = viewModel::submitApplicationToBravexo,
                    onOpenFormOnWeb = { viewModel.openApplicationOnWeb() },
                    onBackToLogin = {
                        viewModel.resetApplicationState()
                        navController.popBackStack(ROUTE_LOGIN, inclusive = false)
                    },
                )
            }

            composable(ROUTE_PANEL) {
                ClientPanelScreen(
                    uiState = uiState,
                    onSelectTab = viewModel::selectPanelTab,
                    onRefresh = viewModel::refreshPanelData,
                    onSwitchProject = viewModel::switchProject,
                    onDismissWelcome = viewModel::dismissWelcomeBanner,
                    onSelectTelemetryRange = viewModel::selectTelemetryRange,
                    onSelectChartMode = viewModel::selectChartMode,
                    onSelectTelemetryMetric = viewModel::selectTelemetryMetric,
                    onGbpBusinessChanged = viewModel::onGbpBusinessInputChanged,
                    onGbpLinkChanged = viewModel::onGbpLinkInputChanged,
                    onConfirmGbpRole = viewModel::confirmGbpManagerRole,
                    onSelectTaskCategory = viewModel::onTaskCategorySelected,
                    onTaskMessageChanged = viewModel::onTaskMessageChanged,
                    onSubmitTask = viewModel::submitClientTask,
                    onSelectLanguage = viewModel::selectLanguage,
                    onSelectTheme = viewModel::selectThemeMode,
                    onToggleDarkLight = viewModel::toggleDarkLightTheme,
                    onLogout = viewModel::logout,
                )
            }
        }

        AnimatedVisibility(
            visible = uiState.showInteractiveWebModal,
            enter = fadeIn() + slideInVertically { it / 6 },
            exit = fadeOut() + slideOutVertically { it / 6 },
        ) {
            BravexoInteractiveWebOverlay(
                title = uiState.interactiveWebTitle,
                currentUrl = uiState.currentWebUrl,
                loadProgress = uiState.webLoadProgress,
                webView = viewModel.sharedWebView,
                onReload = { viewModel.sharedWebView.reload() },
                onClose = viewModel::closeInteractiveWebModal,
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) { data ->
            Snackbar(
                snackbarData = data,
                shape = RoundedCornerShape(14.dp),
                containerColor = palette.cardElevated,
                contentColor = palette.textPrimary,
                actionColor = palette.primary,
            )
        }
    }
}
