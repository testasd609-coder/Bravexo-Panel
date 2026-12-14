package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.AdsClick
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PhoneInTalk
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BravexoConfig
import com.example.data.ChartDisplayMode
import com.example.data.ClientPanelSnapshot
import com.example.data.GbpManagerStatus
import com.example.data.TaskCategory
import com.example.data.TelemetryMetric
import com.example.data.TelemetryRange
import com.example.ui.BravexoUiState
import com.example.ui.PanelTab
import com.example.ui.components.BravexoAmbientBackground
import com.example.ui.components.BravexoBadgePill
import com.example.ui.components.BravexoGlassCard
import com.example.ui.components.BravexoLiveDot
import com.example.ui.components.BravexoLogoMark
import com.example.ui.components.BravexoPrimaryButton
import com.example.ui.components.BravexoTextField
import com.example.ui.components.GrowthTelemetryChartCard
import com.example.ui.components.KeywordDistributionPanel
import com.example.ui.components.SpeedRadialGaugeTile
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.BravexoColors

@Composable
fun ClientPanelScreen(
    uiState: BravexoUiState,
    onSelectTab: (PanelTab) -> Unit,
    onRefresh: () -> Unit,
    onSwitchProject: (String) -> Unit,
    onDismissWelcome: () -> Unit,
    onSelectTelemetryRange: (TelemetryRange) -> Unit,
    onSelectChartMode: (ChartDisplayMode) -> Unit,
    onSelectTelemetryMetric: (TelemetryMetric) -> Unit,
    onGbpBusinessChanged: (String) -> Unit,
    onGbpLinkChanged: (String) -> Unit,
    onConfirmGbpRole: () -> Unit,
    onSelectTaskCategory: (TaskCategory) -> Unit,
    onTaskMessageChanged: (String) -> Unit,
    onSubmitTask: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectTheme: (AppThemeMode) -> Unit,
    onToggleDarkLight: () -> Unit,
    onLogout: () -> Unit,
) {
    val palette = BravexoColors.current
    val strings = AppStrings.current
    val snapshot = uiState.snapshot

    BravexoAmbientBackground {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                ClientPanelTopBar(
                    snapshot = snapshot,
                    loadProgress = uiState.webLoadProgress,
                    onRefresh = onRefresh,
                    onSwitchProject = onSwitchProject,
                )
            },
            bottomBar = {
                NavigationBar(
                    containerColor = palette.backgroundSecondary.copy(alpha = 0.96f),
                    contentColor = palette.textPrimary,
                    windowInsets = WindowInsets.navigationBars,
                ) {
                    val items = listOf(
                        Triple(PanelTab.OVERVIEW, Icons.Outlined.Dashboard, strings.tabOverview),
                        Triple(PanelTab.SPEED, Icons.Outlined.Speed, strings.tabSpeed),
                        Triple(PanelTab.KEYWORDS, Icons.Outlined.Search, strings.tabKeywords),
                        Triple(PanelTab.TASKS, Icons.Outlined.AutoAwesome, strings.tabTasks),
                        Triple(PanelTab.SETTINGS, Icons.Outlined.Settings, strings.tabSettings),
                    )
                    items.forEach { (tab, icon, label) ->
                        val selected = uiState.activeTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { onSelectTab(tab) },
                            modifier = Modifier.testTag("panel_nav_${tab.name.lowercase()}"),
                            icon = {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                )
                            },
                            label = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = palette.primary,
                                selectedTextColor = palette.primary,
                                indicatorColor = palette.navIndicator,
                                unselectedIconColor = palette.textMuted,
                                unselectedTextColor = palette.textMuted,
                            ),
                        )
                    }
                }
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                when (uiState.activeTab) {
                    PanelTab.OVERVIEW -> OverviewTabContent(
                        uiState = uiState,
                        onDismissWelcome = onDismissWelcome,
                        onSelectTelemetryRange = onSelectTelemetryRange,
                        onSelectChartMode = onSelectChartMode,
                        onSelectTelemetryMetric = onSelectTelemetryMetric,
                        onGbpBusinessChanged = onGbpBusinessChanged,
                        onGbpLinkChanged = onGbpLinkChanged,
                        onConfirmGbpRole = onConfirmGbpRole,
                    )
                    PanelTab.SPEED -> SiteSpeedTabContent(snapshot = snapshot)
                    PanelTab.KEYWORDS -> KeywordsAndReportsTabContent(snapshot = snapshot)
                    PanelTab.TASKS -> TasksTabContent(
                        uiState = uiState,
                        onSelectCategory = onSelectTaskCategory,
                        onMessageChanged = onTaskMessageChanged,
                        onSubmitTask = onSubmitTask,
                    )
                    PanelTab.SETTINGS -> SettingsTabContent(
                        uiState = uiState,
                        onSelectLanguage = onSelectLanguage,
                        onSelectTheme = onSelectTheme,
                        onToggleDarkLight = onToggleDarkLight,
                        onRefresh = onRefresh,
                        onLogout = onLogout,
                    )
                }
            }
        }
    }
}

@Composable
private fun ClientPanelTopBar(
    snapshot: ClientPanelSnapshot,
    loadProgress: Int,
    onRefresh: () -> Unit,
    onSwitchProject: (String) -> Unit,
) {
    val palette = BravexoColors.current
    val strings = AppStrings.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.backgroundSecondary.copy(alpha = 0.95f))
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            BravexoLogoMark(size = 36.dp)

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = snapshot.projectName.ifBlank { strings.panelBadge },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    BravexoLiveDot(color = palette.emerald, size = 7.dp)
                }
                Text(
                    text = buildString {
                        append(snapshot.projectDomain.ifBlank { "bravexo.pl" })
                        if (snapshot.loggedInAs.isNotBlank()) {
                            append(" · ")
                            append(snapshot.loggedInAs)
                        }
                        if (snapshot.lastSyncedAt.isNotBlank()) {
                            append(" · Sync ")
                            append(snapshot.lastSyncedAt)
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            IconButton(
                onClick = onRefresh,
                modifier = Modifier.testTag("panel_refresh_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = strings.syncNow,
                    tint = palette.primary,
                )
            }
        }

        if (snapshot.availableProjects.size > 1) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                snapshot.availableProjects.forEach { proj ->
                    val active = proj.equals(snapshot.projectName, ignoreCase = true)
                    Surface(
                        onClick = { onSwitchProject(proj) },
                        shape = RoundedCornerShape(999.dp),
                        color = if (active) palette.primary else palette.cardElevated,
                        border = BorderStroke(1.dp, if (active) palette.primaryBright else palette.borderSubtle),
                    ) {
                        Text(
                            text = proj,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (active) palette.onCta else palette.textSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }

        if (loadProgress in 1..99) {
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { loadProgress / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
                color = palette.primary,
                trackColor = palette.cardSurface,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OverviewTabContent(
    uiState: BravexoUiState,
    onDismissWelcome: () -> Unit,
    onSelectTelemetryRange: (TelemetryRange) -> Unit,
    onSelectChartMode: (ChartDisplayMode) -> Unit,
    onSelectTelemetryMetric: (TelemetryMetric) -> Unit,
    onGbpBusinessChanged: (String) -> Unit,
    onGbpLinkChanged: (String) -> Unit,
    onConfirmGbpRole: () -> Unit,
) {
    val palette = BravexoColors.current
    val strings = AppStrings.current
    val snapshot = uiState.snapshot

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Project Hero Card + Live Sync & GBP Active Pill
        item {
            BravexoGlassCard(
                borderColor = palette.borderGlow.copy(alpha = 0.6f),
                contentPadding = PaddingValues(18.dp),
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BravexoBadgePill(
                        text = strings.panelBadge,
                        dotColor = palette.emerald,
                    )
                    if (snapshot.gbpStatus == GbpManagerStatus.GRANTED) {
                        BravexoBadgePill(
                            text = strings.gbpActiveBadge,
                            dotColor = palette.emerald,
                            containerColor = palette.emeraldSoft,
                            borderColor = palette.emeraldBorder,
                            textColor = palette.emerald,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = snapshot.projectName.ifBlank { strings.panelBadge },
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.textPrimary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${snapshot.projectDomain.ifBlank { "bravexo.pl" }}  ·  ${strings.panelLiveSyncNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
            }
        }

        // Welcome Banner — shown ONLY if still visible on bravexo.pl and not dismissed
        if (snapshot.welcomeBannerVisible && !uiState.welcomeBannerDismissed) {
            item {
                BravexoGlassCard(
                    borderColor = palette.emeraldBorder,
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BravexoBadgePill(
                            text = strings.panelAccessActive,
                            dotColor = palette.emerald,
                            containerColor = palette.emeraldSoft,
                            borderColor = palette.emeraldBorder,
                            textColor = palette.emerald,
                        )
                        IconButton(
                            onClick = onDismissWelcome,
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = strings.panelWelcomeDismiss,
                                tint = palette.textMuted,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = strings.panelWelcomeTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.panelWelcomeBody,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                    )
                }
            }
        }

        // GBP Manager Onboarding Card — ONLY for new clients who haven't added agencjakryspindadok@gmail.com yet!
        when (snapshot.gbpStatus) {
            GbpManagerStatus.REQUIRED -> {
                item {
                    GbpOnboardingCard(
                        snapshot = snapshot,
                        businessInput = uiState.gbpBusinessInput,
                        linkInput = uiState.gbpLinkInput,
                        onBusinessChanged = onGbpBusinessChanged,
                        onLinkChanged = onGbpLinkChanged,
                        onConfirmRole = onConfirmGbpRole,
                    )
                }
            }

            GbpManagerStatus.PENDING_VERIFICATION -> {
                item {
                    BravexoGlassCard(
                        borderColor = palette.emeraldBorder,
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.emeraldSoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.HourglassTop,
                                    contentDescription = null,
                                    tint = palette.emerald,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.gbpPendingBadge,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.emerald,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = snapshot.gbpStatusNote.ifBlank { strings.gbpPendingBody },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                )
                            }
                        }
                    }
                }
            }

            GbpManagerStatus.GRANTED -> {
                // Already added on bravexo.pl — do not prompt client again!
            }
        }

        // 4 KPI Cards Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    KpiStatCard(
                        title = strings.kpiVisibilityTitle,
                        value = snapshot.visibility30d,
                        subtitle = strings.kpiVisibilitySub,
                        icon = Icons.Outlined.Visibility,
                        accent = palette.primary,
                        modifier = Modifier.weight(1f),
                    )
                    KpiStatCard(
                        title = strings.kpiClicksTitle,
                        value = snapshot.googleClicks30d,
                        subtitle = strings.kpiClicksSub,
                        icon = Icons.Outlined.AdsClick,
                        accent = palette.primaryBright,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    KpiStatCard(
                        title = strings.kpiLeadsTitle,
                        value = snapshot.leadsPhones30d,
                        subtitle = strings.kpiLeadsSub,
                        icon = Icons.Outlined.PhoneInTalk,
                        accent = palette.emerald,
                        modifier = Modifier.weight(1f),
                    )
                    KpiStatCard(
                        title = strings.kpiAvgPosTitle,
                        value = snapshot.avgPosition,
                        subtitle = if (snapshot.avgPosition.equals("Brak", ignoreCase = true)) {
                            strings.kpiAvgPosAwaiting
                        } else {
                            "Google Search Console"
                        },
                        icon = Icons.Outlined.Search,
                        accent = palette.primary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Bravexo 4K Growth Telemetry Interactive Chart Card
        item {
            GrowthTelemetryChartCard(
                snapshot = snapshot,
                selectedRange = uiState.selectedTelemetryRange,
                selectedMode = uiState.selectedChartMode,
                selectedMetric = uiState.selectedTelemetryMetric,
                onSelectRange = onSelectTelemetryRange,
                onSelectMode = onSelectChartMode,
                onSelectMetric = onSelectTelemetryMetric,
            )
        }
    }
}

@Composable
private fun GbpOnboardingCard(
    snapshot: ClientPanelSnapshot,
    businessInput: String,
    linkInput: String,
    onBusinessChanged: (String) -> Unit,
    onLinkChanged: (String) -> Unit,
    onConfirmRole: () -> Unit,
) {
    val palette = BravexoColors.current
    val strings = AppStrings.current
    val context = LocalContext.current
    var copiedEmail by remember { mutableStateOf(false) }
    val managerEmail = snapshot.gbpManagerEmail.ifBlank { BravexoConfig.DEFAULT_GBP_MANAGER_EMAIL }

    BravexoGlassCard(
        modifier = Modifier.testTag("gbp_onboarding_card"),
        borderColor = palette.borderGlow.copy(alpha = 0.65f),
        contentPadding = PaddingValues(18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = null,
                        tint = palette.primary,
                    )
                }
                Text(
                    text = strings.gbpTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            BravexoBadgePill(
                text = strings.gbpRequiredBadge,
                dotColor = null,
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = strings.gbpSubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Exact 3-step Bravexo instruction panel highlighting agencjakryspindadok@gmail.com
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(palette.inputBg)
                .border(1.dp, palette.borderSubtle, RoundedCornerShape(14.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = strings.gbpStep1,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.gbpStep2Prefix,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textPrimary,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.cardSurface)
                        .border(1.dp, palette.borderGlow.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = managerEmail,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = palette.primaryBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("Bravexo GBP Email", managerEmail))
                            copiedEmail = true
                        },
                        modifier = Modifier.testTag("copy_gbp_email_button"),
                        shape = RoundedCornerShape(10.dp),
                        color = palette.cardElevated,
                        border = BorderStroke(1.dp, palette.borderGlow.copy(alpha = 0.55f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = if (copiedEmail) Icons.Rounded.CheckCircle else Icons.Outlined.ContentCopy,
                                contentDescription = strings.gbpCopy,
                                tint = if (copiedEmail) palette.emerald else palette.primary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = if (copiedEmail) strings.copied else strings.gbpCopy,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (copiedEmail) palette.emerald else palette.primary,
                            )
                        }
                    }
                }
            }

            Text(
                text = strings.gbpStep3,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        BravexoTextField(
            label = strings.gbpBizNameLabel,
            value = businessInput,
            onValueChange = onBusinessChanged,
            placeholder = snapshot.projectName.ifBlank { strings.gbpBizNameLabel },
            testTag = "gbp_business_input",
        )

        Spacer(modifier = Modifier.height(10.dp))

        BravexoTextField(
            label = strings.gbpLinkLabel,
            value = linkInput,
            onValueChange = onLinkChanged,
            placeholder = "https://share.google/…",
            testTag = "gbp_link_input",
        )

        Spacer(modifier = Modifier.height(14.dp))

        BravexoPrimaryButton(
            text = strings.gbpConfirmButton,
            onClick = onConfirmRole,
            testTag = "gbp_confirm_role_button",
            leadingContent = {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = null,
                    tint = palette.onCta,
                    modifier = Modifier.size(18.dp),
                )
            },
        )
    }
}

@Composable
private fun KpiStatCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val palette = BravexoColors.current
    BravexoGlassCard(
        modifier = modifier,
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = palette.textPrimary,
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SiteSpeedTabContent(snapshot: ClientPanelSnapshot) {
    val palette = BravexoColors.current
    val strings = AppStrings.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            BravexoGlassCard(contentPadding = PaddingValues(18.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Speed,
                        contentDescription = null,
                        tint = palette.primary,
                    )
                    Column {
                        Text(
                            text = strings.speedTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary,
                        )
                        Text(
                            text = "${strings.speedSubtitlePrefix} ${snapshot.projectDomain.ifBlank { "bravexo.pl" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Animated Radial Circular Gauges for Site Speed, Mapy & NAP, and On-Site SEO
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SpeedRadialGaugeTile("Site Speed", snapshot.siteSpeedScore, Modifier.weight(1f))
                    SpeedRadialGaugeTile("Mapy & NAP", snapshot.mapsNapScore, Modifier.weight(1f))
                    SpeedRadialGaugeTile("On-Site SEO", snapshot.onSiteSeoScore, Modifier.weight(1f))
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = strings.speedCwvTitle,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textSecondary,
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ScoreTile("LCP", snapshot.lcp, palette.textPrimary, Modifier.weight(1f))
                    ScoreTile("INP", snapshot.inp, palette.textPrimary, Modifier.weight(1f))
                    ScoreTile("CLS", snapshot.cls, palette.textPrimary, Modifier.weight(1f))
                }
            }
        }

        item {
            BravexoGlassCard(contentPadding = PaddingValues(18.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        tint = palette.primary,
                    )
                    Text(
                        text = strings.scheduledPostsTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (snapshot.scheduledPosts.isEmpty()) {
                    Text(
                        text = strings.scheduledPostsEmpty,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textMuted,
                    )
                } else {
                    snapshot.scheduledPosts.forEach { post ->
                        Text(
                            text = "• $post",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(vertical = 3.dp),
                        )
                    }
                }
            }
        }

        item {
            BravexoGlassCard(contentPadding = PaddingValues(18.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.TaskAlt,
                        contentDescription = null,
                        tint = palette.emerald,
                    )
                    Text(
                        text = strings.seoPrioritiesTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (snapshot.seoPriorities.isEmpty()) {
                    Text(
                        text = strings.seoPrioritiesEmpty,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textMuted,
                    )
                } else {
                    snapshot.seoPriorities.forEach { item ->
                        Text(
                            text = "• $item",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(vertical = 3.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScoreTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    val palette = BravexoColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(palette.inputBg)
            .border(1.dp, palette.borderSubtle, RoundedCornerShape(14.dp))
            .padding(12.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textMuted,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = valueColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun KeywordsAndReportsTabContent(snapshot: ClientPanelSnapshot) {
    val palette = BravexoColors.current
    val strings = AppStrings.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            BravexoGlassCard(contentPadding = PaddingValues(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = strings.keywordsTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary,
                        )
                        Text(
                            text = strings.keywordsSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                    }
                    BravexoBadgePill(
                        text = "${snapshot.keywords.size} ${strings.keywordsCountSuffix}",
                        dotColor = palette.primary,
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Segmented Google ranking distribution bar + counts & percentages
                KeywordDistributionPanel(
                    title = strings.keywordsDistributionTitle,
                    countLabel = "${snapshot.keywords.size} ${strings.keywordsCountSuffix}",
                    top3 = snapshot.top3Count,
                    top4To10 = snapshot.top4To10Count,
                    top11To20 = snapshot.top11To20Count,
                    pos21Plus = snapshot.pos21PlusCount,
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (snapshot.keywords.isEmpty()) {
                    Text(
                        text = strings.keywordsEmpty,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textMuted,
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(strings.colPhrase, style = MaterialTheme.typography.labelSmall, color = palette.textMuted, modifier = Modifier.weight(1f))
                        Text(strings.colPosition, style = MaterialTheme.typography.labelSmall, color = palette.textMuted, modifier = Modifier.width(66.dp))
                        Text(strings.colVolume, style = MaterialTheme.typography.labelSmall, color = palette.textMuted, modifier = Modifier.width(68.dp))
                    }
                    HorizontalDivider(color = palette.borderSubtle)
                    snapshot.keywords.forEach { kw ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = kw.phrase,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = palette.textPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = kw.position,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.primary,
                                modifier = Modifier.width(66.dp),
                            )
                            Text(
                                text = kw.volume,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.textSecondary,
                                modifier = Modifier.width(68.dp),
                            )
                        }
                        HorizontalDivider(color = palette.borderSubtle.copy(alpha = 0.5f))
                    }
                }
            }
        }

        item {
            BravexoGlassCard(contentPadding = PaddingValues(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Description,
                            contentDescription = null,
                            tint = palette.primary,
                        )
                        Column {
                            Text(
                                text = strings.reportsTitle,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary,
                            )
                            Text(
                                text = strings.reportsSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                            )
                        }
                    }
                    Text(
                        text = "${snapshot.monthlyReports.size} ${strings.reportsCountSuffix}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted,
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (snapshot.monthlyReports.isEmpty()) {
                    Text(
                        text = strings.reportsEmpty,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textMuted,
                    )
                } else {
                    snapshot.monthlyReports.forEach { report ->
                        Text(
                            text = "• $report",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary,
                            modifier = Modifier.padding(vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TasksTabContent(
    uiState: BravexoUiState,
    onSelectCategory: (TaskCategory) -> Unit,
    onMessageChanged: (String) -> Unit,
    onSubmitTask: () -> Unit,
) {
    val palette = BravexoColors.current
    val strings = AppStrings.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            BravexoGlassCard(
                borderColor = palette.borderGlow.copy(alpha = 0.55f),
                contentPadding = PaddingValues(18.dp),
            ) {
                BravexoBadgePill(
                    text = "${strings.taskDirectBadgePrefix} (${uiState.snapshot.projectName.ifBlank { "Bravexo" }})",
                    dotColor = palette.primary,
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = strings.taskTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.textPrimary,
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = strings.taskSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )

                Spacer(modifier = Modifier.height(14.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TaskCategory.entries.forEach { category ->
                        val selected = uiState.selectedTaskCategory == category
                        val shape = RoundedCornerShape(999.dp)
                        Box(
                            modifier = Modifier
                                .testTag("task_category_${category.name.lowercase()}")
                                .clip(shape)
                                .background(if (selected) palette.primary else palette.cardElevated)
                                .border(
                                    1.dp,
                                    if (selected) palette.primaryBright else palette.borderSubtle,
                                    shape,
                                )
                                .clickable(role = Role.RadioButton) { onSelectCategory(category) }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = category.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (selected) palette.onCta else palette.textSecondary,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = uiState.taskMessage,
                    onValueChange = onMessageChanged,
                    placeholder = {
                        Text(
                            text = strings.taskHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted,
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_message_input"),
                    minLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.textPrimary),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = palette.inputBg,
                        unfocusedContainerColor = palette.inputBg,
                        focusedBorderColor = palette.primary,
                        unfocusedBorderColor = palette.borderSubtle,
                        cursorColor = palette.primary,
                    ),
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = strings.taskSla,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted,
                )

                Spacer(modifier = Modifier.height(14.dp))

                BravexoPrimaryButton(
                    text = strings.taskSubmit,
                    onClick = onSubmitTask,
                    testTag = "submit_client_task_button",
                    leadingContent = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = null,
                            tint = palette.onCta,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                )
            }
        }

        if (uiState.snapshot.recentTasks.isNotEmpty()) {
            item {
                BravexoGlassCard(contentPadding = PaddingValues(18.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = null,
                            tint = palette.primary,
                        )
                        Text(
                            text = strings.recentTasksTitle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    uiState.snapshot.recentTasks.forEach { task ->
                        Text(
                            text = "• $task",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(vertical = 3.dp),
                        )
                    }
                }
            }
        }

        item {
            BravexoGlassCard(contentPadding = PaddingValues(16.dp)) {
                Text(
                    text = strings.contactTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "E-mail: ${BravexoConfig.CONTACT_EMAIL}\nTel: ${BravexoConfig.CONTACT_PHONE}",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
            }
        }
    }
}
