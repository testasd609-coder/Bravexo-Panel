package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.BravexoUiState
import com.example.ui.components.BravexoGlassCard
import com.example.ui.components.BravexoLogoMark
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.BravexoColors

@Composable
fun SettingsTabContent(
    uiState: BravexoUiState,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectTheme: (AppThemeMode) -> Unit,
    onToggleDarkLight: () -> Unit,
    onRefresh: () -> Unit,
    onLogout: () -> Unit,
) {
    val palette = BravexoColors.current
    val strings = AppStrings.current
    val snapshot = uiState.snapshot

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = strings.settingsTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.textPrimary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = strings.settingsSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
            }
        }

        // Account & Sync Section
        item {
            BravexoGlassCard(
                borderColor = palette.borderGlow.copy(alpha = 0.5f),
                contentPadding = PaddingValues(18.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    BravexoLogoMark(size = 44.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.settingsAccountSection,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.primary,
                        )
                        Text(
                            text = snapshot.projectName.ifBlank { "Bravexo Panel" },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = snapshot.projectDomain.ifBlank { "bravexo.pl" },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = palette.borderSubtle)
                Spacer(modifier = Modifier.height(12.dp))

                SettingsInfoRow(
                    label = strings.settingsLoggedInAs,
                    value = snapshot.loggedInAs.ifBlank { uiState.loginIdentifier.ifBlank { "—" } },
                )
                Spacer(modifier = Modifier.height(8.dp))
                SettingsInfoRow(
                    label = strings.settingsSyncStatus,
                    value = snapshot.lastSyncedAt.ifBlank { "—" },
                )

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedButton(
                    onClick = onRefresh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_refresh_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, palette.borderGlow.copy(alpha = 0.6f)),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.settingsRefreshButton,
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.primary,
                    )
                }
            }
        }

        // Language Switcher Section
        item {
            BravexoGlassCard(contentPadding = PaddingValues(18.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Translate,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = strings.settingsLanguageSection,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary,
                        )
                        Text(
                            text = strings.settingsLanguageSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AppLanguage.entries.forEach { lang ->
                        val selected = uiState.language == lang
                        val shape = RoundedCornerShape(14.dp)
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("settings_lang_${lang.code}")
                                .clip(shape)
                                .background(if (selected) palette.pillBg else palette.inputBg)
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) palette.primary else palette.borderSubtle,
                                    shape = shape,
                                )
                                .clickable(role = Role.RadioButton) { onSelectLanguage(lang) }
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text(
                                    text = lang.nativeName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) palette.primary else palette.textPrimary,
                                )
                                Text(
                                    text = lang.code.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textMuted,
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = palette.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Theme & Custom Palettes Section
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
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Palette,
                            contentDescription = null,
                            tint = palette.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Column {
                            Text(
                                text = strings.settingsThemeSection,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary,
                            )
                            Text(
                                text = strings.settingsThemeSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Quick Dark <-> Light toggle pill
                    Surface(
                        onClick = onToggleDarkLight,
                        modifier = Modifier.testTag("settings_quick_dark_light_toggle"),
                        shape = RoundedCornerShape(999.dp),
                        color = palette.pillBg,
                        border = BorderStroke(1.dp, palette.borderGlow.copy(alpha = 0.6f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = if (uiState.themeMode.isDark) {
                                    Icons.Outlined.LightMode
                                } else {
                                    Icons.Outlined.DarkMode
                                },
                                contentDescription = null,
                                tint = palette.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (uiState.themeMode.isDark) {
                                    strings.settingsThemeLightTag
                                } else {
                                    strings.settingsThemeDarkTag
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.primary,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 2-column grid of Dark, Light & Custom Bravexo themes
                val chunkedThemes = AppThemeMode.entries.chunked(2)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    chunkedThemes.forEach { rowThemes ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            rowThemes.forEach { mode ->
                                ThemeSwatchCard(
                                    mode = mode,
                                    isSelected = uiState.themeMode == mode,
                                    language = uiState.language,
                                    darkTag = strings.settingsThemeDarkTag,
                                    lightTag = strings.settingsThemeLightTag,
                                    onClick = { onSelectTheme(mode) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (rowThemes.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Logout Section
        item {
            BravexoGlassCard(
                borderColor = palette.rose.copy(alpha = 0.45f),
                contentPadding = PaddingValues(18.dp),
            ) {
                Surface(
                    onClick = onLogout,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("settings_logout_button"),
                    shape = RoundedCornerShape(14.dp),
                    color = palette.roseSoft,
                    border = BorderStroke(1.dp, palette.rose.copy(alpha = 0.65f)),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            tint = palette.rose,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = strings.settingsLogoutButton,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.rose,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = strings.settingsLogoutHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted,
                )
            }
        }
    }
}

@Composable
private fun SettingsInfoRow(label: String, value: String) {
    val palette = BravexoColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textMuted,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ThemeSwatchCard(
    mode: AppThemeMode,
    isSelected: Boolean,
    language: AppLanguage,
    darkTag: String,
    lightTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = BravexoColors.current
    val shape = RoundedCornerShape(16.dp)
    val title = if (language == AppLanguage.EN) mode.displayNameEn else mode.displayNamePl
    val subtitle = if (language == AppLanguage.EN) mode.subtitleEn else mode.subtitlePl

    Column(
        modifier = modifier
            .testTag("settings_theme_${mode.id}")
            .clip(shape)
            .background(if (isSelected) palette.pillBg else palette.inputBg)
            .border(
                width = if (isSelected) 1.6.dp else 1.dp,
                color = if (isSelected) palette.primary else palette.borderSubtle,
                shape = shape,
            )
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(12.dp),
    ) {
        // Color preview bar + selection checkmark
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(mode.previewBg)
                    .border(1.dp, mode.previewPrimary.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(mode.previewPrimary)
                )
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(mode.previewAccent)
                )
            }

            if (isSelected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(18.dp),
                )
            } else {
                Text(
                    text = if (mode.isDark) darkTag else lightTag,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted,
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
