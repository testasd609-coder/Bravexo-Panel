package com.example.ui

import android.app.Application
import android.webkit.WebView
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ApplicationSyncResult
import com.example.data.BravexoConfig
import com.example.data.BravexoNetworkDiscovery
import com.example.data.BravexoSessionStore
import com.example.data.BravexoWebSyncController
import com.example.data.BusinessApplicationDraft
import com.example.data.ChartDisplayMode
import com.example.data.ClientPanelSnapshot
import com.example.data.ConnectionStatus
import com.example.data.GbpManagerStatus
import com.example.data.LoginSyncResult
import com.example.data.TaskCategory
import com.example.data.TelemetryMetric
import com.example.data.TelemetryRange
import com.example.ui.i18n.AppLanguage
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PanelTab {
    OVERVIEW,
    SPEED,
    KEYWORDS,
    TASKS,
    SETTINGS,
}

data class BravexoUiState(
    val themeMode: AppThemeMode = AppThemeMode.BRAVEXO_DARK,
    val language: AppLanguage = AppLanguage.PL,
    val connectionStatus: ConnectionStatus = ConnectionStatus.Checking,
    val loginIdentifier: String = "",
    val loginPassword: String = "",
    val rememberSession: Boolean = true,
    val loginSyncResult: LoginSyncResult = LoginSyncResult.Idle,
    val isAuthenticated: Boolean = false,
    val showInteractiveWebModal: Boolean = false,
    val interactiveWebTitle: String = "bravexo.pl",
    val interactiveWebUrl: String = BravexoConfig.BASE_URL,
    val webLoadProgress: Int = 100,
    val currentWebUrl: String = BravexoConfig.BASE_URL,
    val snapshot: ClientPanelSnapshot = ClientPanelSnapshot(),
    val activeTab: PanelTab = PanelTab.OVERVIEW,
    val selectedTelemetryRange: TelemetryRange = TelemetryRange.DAYS_30,
    val selectedChartMode: ChartDisplayMode = ChartDisplayMode.HYBRID,
    val selectedTelemetryMetric: TelemetryMetric = TelemetryMetric.IMPRESSIONS,
    val applicationDraft: BusinessApplicationDraft = BusinessApplicationDraft(),
    val applicationStepVerify: Boolean = false,
    val applicationValidationError: String? = null,
    val applicationSyncResult: ApplicationSyncResult = ApplicationSyncResult.Idle,
    val selectedTaskCategory: TaskCategory = TaskCategory.SEO,
    val taskMessage: String = "",
    val gbpBusinessInput: String = "",
    val gbpLinkInput: String = "",
    val welcomeBannerDismissed: Boolean = false,
    val feedbackMessage: String? = null,
)

class BravexoViewModel(application: Application) : AndroidViewModel(application) {

    private val sessionStore = BravexoSessionStore(application)
    private val discovery = BravexoNetworkDiscovery()

    private val _uiState = MutableStateFlow(BravexoUiState())
    val uiState: StateFlow<BravexoUiState> = _uiState.asStateFlow()

    private val syncController = BravexoWebSyncController(
        context = application,
        onLoginStateChanged = ::handleLoginStateChanged,
        onSnapshotUpdated = ::handleSnapshotUpdated,
        onApplicationResult = ::handleApplicationResult,
        onActionFeedback = { msg ->
            _uiState.update { it.copy(feedbackMessage = msg) }
        },
        onPageProgressChanged = { progress, url ->
            _uiState.update {
                it.copy(
                    webLoadProgress = progress,
                    currentWebUrl = if (url.isNotBlank()) url else it.currentWebUrl,
                )
            }
        },
    )

    val sharedWebView: WebView
        get() = syncController.webView

    init {
        initializeConnectionAndSession()
    }

    private fun initializeConnectionAndSession() {
        viewModelScope.launch {
            val prefs = sessionStore.sessionPrefs.first()
            _uiState.update {
                it.copy(
                    themeMode = prefs.themeMode,
                    language = prefs.language,
                    loginIdentifier = prefs.savedIdentifier,
                    rememberSession = prefs.rememberSession,
                    connectionStatus = ConnectionStatus.Checking,
                )
            }

            val status = discovery.discoverLiveEndpoints()
            _uiState.update { it.copy(connectionStatus = status) }

            val panelUrl = when (status) {
                is ConnectionStatus.Online -> status.panelUrl
                else -> prefs.lastPanelUrl
            }

            if (prefs.wasLoggedIn && syncController.hasBravexoCookies() && status is ConnectionStatus.Online) {
                syncController.checkExistingSession(panelUrl)
            }
        }
    }

    fun onAppForegrounded() {
        if (_uiState.value.isAuthenticated) {
            syncController.startContinuousSync()
            syncController.syncOnResume()
        }
    }

    fun onAppBackgrounded() {
        syncController.stopContinuousSync()
    }

    fun selectThemeMode(mode: AppThemeMode) {
        _uiState.update { it.copy(themeMode = mode) }
        viewModelScope.launch {
            sessionStore.saveThemeMode(mode)
        }
    }

    fun toggleDarkLightTheme() {
        val current = _uiState.value.themeMode
        val next = if (current.isDark) AppThemeMode.BRAVEXO_LIGHT else AppThemeMode.BRAVEXO_DARK
        selectThemeMode(next)
    }

    fun selectLanguage(language: AppLanguage) {
        _uiState.update { it.copy(language = language) }
        viewModelScope.launch {
            sessionStore.saveLanguage(language)
        }
    }

    fun recheckConnection() {
        viewModelScope.launch {
            _uiState.update { it.copy(connectionStatus = ConnectionStatus.Checking) }
            val status = discovery.discoverLiveEndpoints()
            _uiState.update { it.copy(connectionStatus = status) }
        }
    }

    fun onLoginIdentifierChanged(value: String) {
        _uiState.update {
            it.copy(
                loginIdentifier = value,
                loginSyncResult = if (it.loginSyncResult is LoginSyncResult.Failed) LoginSyncResult.Idle else it.loginSyncResult,
            )
        }
    }

    fun onLoginPasswordChanged(value: String) {
        _uiState.update {
            it.copy(
                loginPassword = value,
                loginSyncResult = if (it.loginSyncResult is LoginSyncResult.Failed) LoginSyncResult.Idle else it.loginSyncResult,
            )
        }
    }

    fun onRememberSessionChanged(checked: Boolean) {
        _uiState.update { it.copy(rememberSession = checked) }
    }

    fun submitLogin() {
        val state = _uiState.value
        val isEn = state.language == AppLanguage.EN
        if (state.loginIdentifier.isBlank() || state.loginPassword.isBlank()) {
            _uiState.update {
                it.copy(
                    loginSyncResult = LoginSyncResult.Failed(
                        message = if (isEn) {
                            "Please enter your username/email and password."
                        } else {
                            "Podaj login lub firmowy e-mail oraz hasło."
                        },
                        allowInteractiveFallback = false,
                    )
                )
            }
            return
        }

        val panelUrl = currentPanelUrl()
        syncController.loginWithCredentials(
            panelUrl = panelUrl,
            identifier = state.loginIdentifier,
            password = state.loginPassword,
        )
    }

    fun openInteractiveWebLogin() {
        val url = currentPanelUrl()
        syncController.openInteractivePage(url)
        _uiState.update {
            it.copy(
                showInteractiveWebModal = true,
                interactiveWebTitle = if (it.language == AppLanguage.EN) "Sign in · bravexo.pl" else "Logowanie · bravexo.pl",
                interactiveWebUrl = url,
            )
        }
    }

    fun closeInteractiveWebModal() {
        _uiState.update { it.copy(showInteractiveWebModal = false) }
    }

    fun updateApplicationDraft(transform: (BusinessApplicationDraft) -> BusinessApplicationDraft) {
        _uiState.update {
            it.copy(
                applicationDraft = transform(it.applicationDraft),
                applicationValidationError = null,
            )
        }
    }

    fun proceedToApplicationVerification() {
        val state = _uiState.value
        val draft = state.applicationDraft
        val isEn = state.language == AppLanguage.EN
        when {
            !draft.isRequiredFilled() -> {
                _uiState.update {
                    it.copy(
                        applicationValidationError = if (isEn) {
                            "Please fill in all required fields marked with (*)."
                        } else {
                            "Uzupełnij wszystkie wymagane pola oznaczone gwiazdką (*)."
                        }
                    )
                }
            }
            !draft.isEmailValid() -> {
                _uiState.update {
                    it.copy(
                        applicationValidationError = if (isEn) {
                            "Please enter a valid business email address."
                        } else {
                            "Podaj poprawny firmowy adres e-mail."
                        }
                    )
                }
            }
            else -> {
                _uiState.update {
                    it.copy(
                        applicationValidationError = null,
                        applicationStepVerify = true,
                        applicationSyncResult = ApplicationSyncResult.Idle,
                    )
                }
            }
        }
    }

    fun backToEditApplication() {
        _uiState.update {
            it.copy(
                applicationStepVerify = false,
                applicationSyncResult = ApplicationSyncResult.Idle,
            )
        }
    }

    fun submitApplicationToBravexo() {
        val draft = _uiState.value.applicationDraft
        val inquiryUrl = currentInquiryUrl()
        syncController.submitBusinessApplication(inquiryUrl, draft)
    }

    fun openApplicationOnWeb(url: String? = null) {
        val target = url ?: currentInquiryUrl()
        syncController.openInteractivePage(target)
        _uiState.update {
            it.copy(
                showInteractiveWebModal = true,
                interactiveWebTitle = if (it.language == AppLanguage.EN) "Business Inquiry · bravexo.pl" else "Zapytanie biznesowe · bravexo.pl",
                interactiveWebUrl = target,
            )
        }
    }

    fun resetApplicationState() {
        _uiState.update {
            it.copy(
                applicationStepVerify = false,
                applicationValidationError = null,
                applicationSyncResult = ApplicationSyncResult.Idle,
            )
        }
    }

    fun selectPanelTab(tab: PanelTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun selectTelemetryRange(range: TelemetryRange) {
        _uiState.update { it.copy(selectedTelemetryRange = range) }
        syncController.selectTelemetryRange(range)
    }

    fun selectChartMode(mode: ChartDisplayMode) {
        _uiState.update { it.copy(selectedChartMode = mode) }
    }

    fun selectTelemetryMetric(metric: TelemetryMetric) {
        _uiState.update { it.copy(selectedTelemetryMetric = metric) }
    }

    fun refreshPanelData() {
        syncController.refreshLivePanel()
        val isEn = _uiState.value.language == AppLanguage.EN
        _uiState.update {
            it.copy(
                feedbackMessage = if (isEn) "Syncing live data from bravexo.pl…" else "Synchronizowanie danych z bravexo.pl…"
            )
        }
    }

    fun switchProject(projectName: String) {
        _uiState.update {
            it.copy(
                gbpBusinessInput = "",
                gbpLinkInput = "",
                welcomeBannerDismissed = false,
            )
        }
        syncController.switchProject(projectName)
    }

    fun dismissWelcomeBanner() {
        _uiState.update { it.copy(welcomeBannerDismissed = true) }
        syncController.dismissWelcomeBannerOnWeb()
    }

    fun onGbpBusinessInputChanged(value: String) {
        _uiState.update { it.copy(gbpBusinessInput = value) }
    }

    fun onGbpLinkInputChanged(value: String) {
        _uiState.update { it.copy(gbpLinkInput = value) }
    }

    fun confirmGbpManagerRole() {
        val state = _uiState.value
        val bizName = state.gbpBusinessInput.ifBlank { state.snapshot.projectName }
        syncController.confirmGbpManagerRole(bizName, state.gbpLinkInput)
        _uiState.update {
            it.copy(
                snapshot = it.snapshot.copy(gbpStatus = GbpManagerStatus.PENDING_VERIFICATION)
            )
        }
    }

    fun onTaskCategorySelected(category: TaskCategory) {
        _uiState.update { it.copy(selectedTaskCategory = category) }
    }

    fun onTaskMessageChanged(value: String) {
        _uiState.update { it.copy(taskMessage = value) }
    }

    fun submitClientTask() {
        val state = _uiState.value
        val msg = state.taskMessage.trim()
        if (msg.isEmpty()) {
            val isEn = state.language == AppLanguage.EN
            _uiState.update {
                it.copy(
                    feedbackMessage = if (isEn) {
                        "Please enter your task details before sending."
                    } else {
                        "Wpisz treść zadania przed wysłaniem."
                    }
                )
            }
            return
        }
        syncController.submitClientTask(state.selectedTaskCategory, msg)
        _uiState.update { it.copy(taskMessage = "") }
    }

    fun logout() {
        val panelUrl = currentPanelUrl()
        val isEn = _uiState.value.language == AppLanguage.EN
        syncController.logout(panelUrl)
        viewModelScope.launch {
            sessionStore.clearSession()
        }
        _uiState.update {
            it.copy(
                isAuthenticated = false,
                loginPassword = "",
                loginSyncResult = LoginSyncResult.Idle,
                showInteractiveWebModal = false,
                snapshot = ClientPanelSnapshot(),
                activeTab = PanelTab.OVERVIEW,
                gbpBusinessInput = "",
                gbpLinkInput = "",
                welcomeBannerDismissed = false,
                feedbackMessage = if (isEn) {
                    "Signed out of Bravexo Client Panel."
                } else {
                    "Wylogowano z Panelu Klienta Bravexo."
                },
            )
        }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(feedbackMessage = null) }
    }

    private fun handleLoginStateChanged(result: LoginSyncResult) {
        when (result) {
            is LoginSyncResult.Authenticated -> {
                val state = _uiState.value
                viewModelScope.launch {
                    sessionStore.saveAuthenticatedSession(
                        identifier = state.loginIdentifier.ifBlank { result.snapshot.loggedInAs },
                        rememberSession = state.rememberSession,
                        panelUrl = result.snapshot.activeUrl.ifBlank { currentPanelUrl() },
                    )
                }
                _uiState.update {
                    it.copy(
                        loginSyncResult = result,
                        isAuthenticated = true,
                        showInteractiveWebModal = false,
                        loginPassword = "",
                        snapshot = result.snapshot,
                        gbpBusinessInput = it.gbpBusinessInput.ifBlank {
                            result.snapshot.gbpBusinessName.ifBlank { result.snapshot.projectName }
                        },
                        gbpLinkInput = it.gbpLinkInput.ifBlank { result.snapshot.gbpShareLink },
                    )
                }
            }
            else -> {
                _uiState.update { it.copy(loginSyncResult = result) }
            }
        }
    }

    private fun handleSnapshotUpdated(snapshot: ClientPanelSnapshot) {
        _uiState.update {
            it.copy(
                snapshot = snapshot,
                gbpBusinessInput = it.gbpBusinessInput.ifBlank {
                    snapshot.gbpBusinessName.ifBlank { snapshot.projectName }
                },
                gbpLinkInput = it.gbpLinkInput.ifBlank { snapshot.gbpShareLink },
            )
        }
    }

    private fun handleApplicationResult(result: ApplicationSyncResult) {
        _uiState.update { state ->
            when (result) {
                is ApplicationSyncResult.NeedsWebVerification -> state.copy(
                    applicationSyncResult = result,
                    showInteractiveWebModal = true,
                    interactiveWebTitle = if (state.language == AppLanguage.EN) {
                        "Confirm inquiry · bravexo.pl"
                    } else {
                        "Potwierdź wniosek · bravexo.pl"
                    },
                    interactiveWebUrl = result.url,
                )
                else -> state.copy(applicationSyncResult = result)
            }
        }
    }

    private fun currentPanelUrl(): String =
        when (val conn = _uiState.value.connectionStatus) {
            is ConnectionStatus.Online -> conn.panelUrl
            else -> "${BravexoConfig.BASE_URL}/panel-klienta"
        }

    private fun currentInquiryUrl(): String =
        when (val conn = _uiState.value.connectionStatus) {
            is ConnectionStatus.Online -> conn.inquiryUrl
            else -> "${BravexoConfig.BASE_URL}/panel-klienta"
        }

    override fun onCleared() {
        super.onCleared()
        syncController.destroy()
    }
}
