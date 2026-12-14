package com.example.data

object BravexoConfig {
    const val BASE_URL = "https://bravexo.pl"
    const val CONTACT_EMAIL = "kontakt@bravexo.pl"
    const val CONTACT_PHONE = "+48 508 771 478"
    const val DEFAULT_GBP_MANAGER_EMAIL = "agencjakryspindadok@gmail.com"
}

sealed interface ConnectionStatus {
    data object Checking : ConnectionStatus
    data class Online(
        val panelUrl: String,
        val inquiryUrl: String,
        val discoveredFromSite: Boolean,
    ) : ConnectionStatus

    data class Offline(val reason: String) : ConnectionStatus
}

enum class BudgetTier(val shortLabel: String, val badgeLabel: String) {
    TIER_2500("2 500", "2 500 zł / mc"),
    TIER_4500("4 500", "4 500 zł / mc"),
    TIER_9000("9 000", "9 000 zł / mc"),
    TIER_18000("18 000+", "18 000+ zł / mc"),
}

enum class StartPace(val shortLabel: String, val badgeLabel: String) {
    RELAXED("1–2 mies.", "Spokojny (1–2 mies.)"),
    STANDARD("2–4 tyg.", "Standard (2–4 tyg.)"),
    FAST("7–14 dni", "Szybki (7–14 dni)"),
    EXPRESS("48h", "Ekspres (48h)"),
}

enum class ReachScope(val shortLabel: String, val badgeLabel: String) {
    LOCAL("Lokalnie", "Lokalny"),
    REGION("Region", "Regionalny"),
    POLAND("Polska", "Ogólnopolski"),
    INTERNATIONAL("PL + EN", "Międzynarodowy (PL + EN)"),
}

data class BusinessApplicationDraft(
    val companyName: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val websiteUrl: String = "",
    val googleBusinessUrl: String = "",
    val budget: BudgetTier = BudgetTier.TIER_4500,
    val startPace: StartPace = StartPace.STANDARD,
    val scope: ReachScope = ReachScope.POLAND,
    val industryNotes: String = "",
) {
    val recommendedStack: String
        get() = when {
            budget == BudgetTier.TIER_2500 && scope == ReachScope.LOCAL ->
                "Lokalny Start: AI SEO + Wizytówka Google (GBP) + optymalizacja konwersji"
            budget == BudgetTier.TIER_2500 ->
                "Fundament Wzrostu: AI SEO + GEO (AI Overviews) + audyt szybkości WWW"
            budget == BudgetTier.TIER_4500 && scope == ReachScope.LOCAL ->
                "Dominacja Lokalna: AI SEO + Mapy Google (TOP 3) + kampanie lokalne Ads"
            budget == BudgetTier.TIER_4500 ->
                "Wzrost Omnichannel: AI SEO + GEO + kampanie Google & Meta Ads"
            budget == BudgetTier.TIER_9000 ->
                "Skalowanie PRO: AI SEO + GEO + Performance Google & Meta Ads + CRO"
            else ->
                "Enterprise Growth: Pełny ekosystem AI SEO/GEO + Ads Multi-Channel + Next.js"
        }

    fun isRequiredFilled(): Boolean =
        companyName.isNotBlank() &&
            fullName.isNotBlank() &&
            email.isNotBlank() &&
            phone.isNotBlank() &&
            websiteUrl.isNotBlank()

    fun isEmailValid(): Boolean =
        email.trim().contains("@") && email.trim().contains(".")
}

enum class TaskCategory(val label: String) {
    SEO("SEO / Pozycje"),
    ADS("Meta / Google Ads"),
    WEBSITE("Strona WWW"),
    GBP("Wizytówka Google"),
    OTHER("Inne"),
}

enum class GbpManagerStatus {
    /** Setup card is shown on bravexo.pl and client has not yet added agencjakryspindadok@gmail.com. */
    REQUIRED,

    /** Client clicked "Nadałem rolę Menedżera" and Bravexo is verifying access. */
    PENDING_VERIFICATION,

    /** Manager role is already active/verified or onboarding card is hidden on bravexo.pl. */
    GRANTED,
}

enum class TelemetryRange(val label: String, val days: Int) {
    DAYS_7("7D", 7),
    DAYS_14("14D", 14),
    DAYS_30("30D", 30),
}

enum class ChartDisplayMode {
    HYBRID,
    COMPARISON,
    BARS,
    TREND_7D,
}

enum class TelemetryMetric {
    IMPRESSIONS,
    CLICKS,
    CTR,
    POSITION,
    LEADS,
}

data class TelemetryPoint(
    val label: String,
    val impressions: Float = 0f,
    val clicks: Float = 0f,
    val ctr: Float = 0f,
    val avgPosition: Float = 0f,
    val leads: Float = 0f,
) {
    fun valueFor(metric: TelemetryMetric): Float = when (metric) {
        TelemetryMetric.IMPRESSIONS -> impressions
        TelemetryMetric.CLICKS -> clicks
        TelemetryMetric.CTR -> ctr
        TelemetryMetric.POSITION -> avgPosition
        TelemetryMetric.LEADS -> leads
    }
}

data class KeywordMetric(
    val phrase: String,
    val position: String,
    val volume: String,
)

data class ClientPanelSnapshot(
    val projectName: String = "",
    val projectDomain: String = "",
    val loggedInAs: String = "",
    val availableProjects: List<String> = emptyList(),
    val visibility30d: String = "0",
    val googleClicks30d: String = "0",
    val ctrPercent: String = "0%",
    val leadsPhones30d: String = "0",
    val avgPosition: String = "Brak",
    val telemetryStatusLabel: String = "",
    val telemetryAwaitingGsc: Boolean = false,
    val telemetryPoints: List<TelemetryPoint> = emptyList(),
    val siteSpeedScore: String = "—",
    val lcp: String = "Brak",
    val inp: String = "Brak",
    val cls: String = "Brak",
    val mapsNapScore: String = "—",
    val onSiteSeoScore: String = "—",
    val top3Count: Int = 0,
    val top4To10Count: Int = 0,
    val top11To20Count: Int = 0,
    val pos21PlusCount: Int = 0,
    val keywords: List<KeywordMetric> = emptyList(),
    val scheduledPosts: List<String> = emptyList(),
    val seoPriorities: List<String> = emptyList(),
    val monthlyReports: List<String> = emptyList(),
    val recentTasks: List<String> = emptyList(),
    val gbpManagerEmail: String = BravexoConfig.DEFAULT_GBP_MANAGER_EMAIL,
    val gbpBusinessName: String = "",
    val gbpShareLink: String = "",
    val gbpStatus: GbpManagerStatus = GbpManagerStatus.GRANTED,
    val gbpStatusNote: String = "",
    val welcomeBannerVisible: Boolean = false,
    val lastSyncedAt: String = "",
    val activeUrl: String = "",
    val isLiveSynced: Boolean = false,
) {
    val gbpRoleGranted: Boolean
        get() = gbpStatus == GbpManagerStatus.GRANTED
}

sealed interface LoginSyncResult {
    data object Idle : LoginSyncResult
    data object Authenticating : LoginSyncResult
    data class Authenticated(val snapshot: ClientPanelSnapshot) : LoginSyncResult
    data class Failed(val message: String, val allowInteractiveFallback: Boolean = true) : LoginSyncResult
}

sealed interface ApplicationSyncResult {
    data object Idle : ApplicationSyncResult
    data object Submitting : ApplicationSyncResult
    data class Submitted(val confirmationMessage: String) : ApplicationSyncResult
    data class NeedsWebVerification(val url: String, val message: String) : ApplicationSyncResult
    data class Failed(val message: String) : ApplicationSyncResult
}
