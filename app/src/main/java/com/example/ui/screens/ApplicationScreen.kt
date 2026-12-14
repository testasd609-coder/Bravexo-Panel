package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.ApplicationSyncResult
import com.example.data.BudgetTier
import com.example.data.BusinessApplicationDraft
import com.example.data.ReachScope
import com.example.data.StartPace
import com.example.ui.BravexoUiState
import com.example.ui.components.BravexoAmbientBackground
import com.example.ui.components.BravexoGlassCard
import com.example.ui.components.BravexoLiveDot
import com.example.ui.components.BravexoLogoMark
import com.example.ui.components.BravexoPrimaryButton
import com.example.ui.components.BravexoTextField
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.BravexoColors
import kotlin.math.roundToInt

@Composable
fun ApplicationScreen(
    uiState: BravexoUiState,
    onUpdateDraft: ((BusinessApplicationDraft) -> BusinessApplicationDraft) -> Unit,
    onProceedToVerify: () -> Unit,
    onBackToEdit: () -> Unit,
    onSubmitToBravexo: () -> Unit,
    onOpenFormOnWeb: () -> Unit,
    onBackToLogin: () -> Unit,
) {
    val palette = BravexoColors.current
    val strings = AppStrings.current
    val draft = uiState.applicationDraft

    BackHandler {
        if (uiState.applicationStepVerify) {
            onBackToEdit()
        } else {
            onBackToLogin()
        }
    }

    BravexoAmbientBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(
                        onClick = {
                            if (uiState.applicationStepVerify) onBackToEdit() else onBackToLogin()
                        },
                        modifier = Modifier.testTag("application_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.back,
                            tint = palette.textPrimary,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        BravexoLogoMark(size = 26.dp)
                        Text(
                            text = strings.appEyebrow,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.primary,
                        )
                    }

                    IconButton(
                        onClick = onOpenFormOnWeb,
                        modifier = Modifier.testTag("application_open_web_icon"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Language,
                            contentDescription = "bravexo.pl",
                            tint = palette.textSecondary,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = strings.appTitle,
                    style = MaterialTheme.typography.displaySmall,
                    color = palette.textPrimary,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = strings.appSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 10.dp),
                )

                Spacer(modifier = Modifier.height(20.dp))

                AnimatedContent(
                    targetState = Triple(
                        uiState.applicationStepVerify,
                        uiState.applicationSyncResult is ApplicationSyncResult.Submitted,
                        uiState.applicationSyncResult,
                    ),
                    label = "application_step_transition",
                ) { (isVerifyStep, isSubmitted, syncResult) ->
                    when {
                        isSubmitted -> {
                            ApplicationSubmittedCard(
                                message = (syncResult as? ApplicationSyncResult.Submitted)?.confirmationMessage
                                    ?: strings.appSentBody,
                                email = draft.email,
                                onBackToLogin = onBackToLogin,
                            )
                        }
                        isVerifyStep -> {
                            ApplicationVerificationCard(
                                draft = draft,
                                syncResult = syncResult,
                                onEdit = onBackToEdit,
                                onSubmit = onSubmitToBravexo,
                                onOpenWeb = onOpenFormOnWeb,
                            )
                        }
                        else -> {
                            ApplicationFormCard(
                                draft = draft,
                                validationError = uiState.applicationValidationError,
                                onUpdateDraft = onUpdateDraft,
                                onProceedToVerify = onProceedToVerify,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    onClick = onBackToLogin,
                    modifier = Modifier.testTag("application_back_to_login_button"),
                    shape = RoundedCornerShape(999.dp),
                    color = palette.backgroundSecondary.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, palette.borderSubtle),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = null,
                            tint = palette.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = strings.appBackToLogin,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = palette.textSecondary,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun ApplicationFormCard(
    draft: BusinessApplicationDraft,
    validationError: String?,
    onUpdateDraft: ((BusinessApplicationDraft) -> BusinessApplicationDraft) -> Unit,
    onProceedToVerify: () -> Unit,
) {
    val palette = BravexoColors.current
    val strings = AppStrings.current

    BravexoGlassCard(
        borderColor = palette.borderGlow.copy(alpha = 0.5f),
        contentPadding = PaddingValues(18.dp),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val twoColumns = maxWidth >= 460.dp

            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (twoColumns) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        BravexoTextField(
                            label = strings.appCompanyLabel,
                            value = draft.companyName,
                            onValueChange = { v -> onUpdateDraft { it.copy(companyName = v) } },
                            placeholder = strings.appCompanyHint,
                            testTag = "app_company_input",
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        )
                        BravexoTextField(
                            label = strings.appFullNameLabel,
                            value = draft.fullName,
                            onValueChange = { v -> onUpdateDraft { it.copy(fullName = v) } },
                            placeholder = strings.appFullNameHint,
                            testTag = "app_fullname_input",
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        BravexoTextField(
                            label = strings.appEmailLabel,
                            value = draft.email,
                            onValueChange = { v -> onUpdateDraft { it.copy(email = v) } },
                            placeholder = strings.appEmailHint,
                            testTag = "app_email_input",
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Next,
                            ),
                        )
                        BravexoTextField(
                            label = strings.appPhoneLabel,
                            value = draft.phone,
                            onValueChange = { v -> onUpdateDraft { it.copy(phone = v) } },
                            placeholder = strings.appPhoneHint,
                            testTag = "app_phone_input",
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Phone,
                                imeAction = ImeAction.Next,
                            ),
                        )
                    }
                } else {
                    BravexoTextField(
                        label = strings.appCompanyLabel,
                        value = draft.companyName,
                        onValueChange = { v -> onUpdateDraft { it.copy(companyName = v) } },
                        placeholder = strings.appCompanyHint,
                        testTag = "app_company_input",
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    )
                    BravexoTextField(
                        label = strings.appFullNameLabel,
                        value = draft.fullName,
                        onValueChange = { v -> onUpdateDraft { it.copy(fullName = v) } },
                        placeholder = strings.appFullNameHint,
                        testTag = "app_fullname_input",
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    )
                    BravexoTextField(
                        label = strings.appEmailLabel,
                        value = draft.email,
                        onValueChange = { v -> onUpdateDraft { it.copy(email = v) } },
                        placeholder = strings.appEmailHint,
                        testTag = "app_email_input",
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next,
                        ),
                    )
                    BravexoTextField(
                        label = strings.appPhoneLabel,
                        value = draft.phone,
                        onValueChange = { v -> onUpdateDraft { it.copy(phone = v) } },
                        placeholder = strings.appPhoneHint,
                        testTag = "app_phone_input",
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone,
                            imeAction = ImeAction.Next,
                        ),
                    )
                }

                BravexoTextField(
                    label = strings.appWebsiteLabel,
                    value = draft.websiteUrl,
                    onValueChange = { v -> onUpdateDraft { it.copy(websiteUrl = v) } },
                    placeholder = strings.appWebsiteHint,
                    testTag = "app_website_input",
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Next,
                    ),
                )

                BravexoTextField(
                    label = strings.appGbpLabel,
                    value = draft.googleBusinessUrl,
                    onValueChange = { v -> onUpdateDraft { it.copy(googleBusinessUrl = v) } },
                    placeholder = strings.appGbpHint,
                    testTag = "app_gbp_input",
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Next,
                    ),
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.inputBg)
                        .border(1.dp, palette.borderSubtle, RoundedCornerShape(18.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    InteractiveSliderSelector(
                        icon = Icons.Outlined.AccountBalanceWallet,
                        title = strings.appBudgetTitle,
                        badgeText = draft.budget.badgeLabel,
                        selectedIndex = draft.budget.ordinal,
                        labels = BudgetTier.entries.map { it.shortLabel },
                        onSelect = { idx ->
                            onUpdateDraft { it.copy(budget = BudgetTier.entries[idx]) }
                        },
                        testTagPrefix = "budget",
                    )

                    InteractiveSliderSelector(
                        icon = Icons.Outlined.Schedule,
                        title = strings.appPaceTitle,
                        badgeText = draft.startPace.badgeLabel,
                        selectedIndex = draft.startPace.ordinal,
                        labels = StartPace.entries.map { it.shortLabel },
                        onSelect = { idx ->
                            onUpdateDraft { it.copy(startPace = StartPace.entries[idx]) }
                        },
                        testTagPrefix = "pace",
                    )

                    InteractiveSliderSelector(
                        icon = Icons.Outlined.Explore,
                        title = strings.appScopeTitle,
                        badgeText = draft.scope.badgeLabel,
                        selectedIndex = draft.scope.ordinal,
                        labels = ReachScope.entries.map { it.shortLabel },
                        onSelect = { idx ->
                            onUpdateDraft { it.copy(scope = ReachScope.entries[idx]) }
                        },
                        testTagPrefix = "scope",
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        palette.pillBg,
                                        palette.emeraldSoft,
                                    )
                                )
                            )
                            .border(1.dp, palette.emeraldBorder, RoundedCornerShape(16.dp))
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        BravexoLiveDot(color = palette.emerald, size = 10.dp)

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = palette.primary,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = strings.appStackEyebrow,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = draft.recommendedStack,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary,
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.emerald.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, palette.emeraldBorder),
                        ) {
                            Text(
                                text = strings.appStackBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.emerald,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            )
                        }
                    }
                }

                BravexoTextField(
                    label = strings.appIndustryLabel,
                    value = draft.industryNotes,
                    onValueChange = { v -> onUpdateDraft { it.copy(industryNotes = v) } },
                    placeholder = strings.appIndustryHint,
                    testTag = "app_industry_input",
                    singleLine = false,
                    minLines = 3,
                )

                AnimatedVisibility(visible = validationError != null) {
                    if (validationError != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.roseSoft)
                                .border(1.dp, palette.rose.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = palette.rose,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = validationError,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textPrimary,
                            )
                        }
                    }
                }

                BravexoPrimaryButton(
                    text = strings.appNextButton,
                    onClick = onProceedToVerify,
                    testTag = "app_proceed_verify_button",
                )
            }
        }
    }
}

@Composable
private fun InteractiveSliderSelector(
    icon: ImageVector,
    title: String,
    badgeText: String,
    selectedIndex: Int,
    labels: List<String>,
    onSelect: (Int) -> Unit,
    testTagPrefix: String,
) {
    val palette = BravexoColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary,
                )
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = palette.pillBg,
                border = BorderStroke(1.dp, palette.borderGlow.copy(alpha = 0.7f)),
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Slider(
            value = selectedIndex.toFloat(),
            onValueChange = { onSelect(it.roundToInt().coerceIn(0, labels.lastIndex)) },
            valueRange = 0f..labels.lastIndex.toFloat(),
            steps = (labels.size - 2).coerceAtLeast(0),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("${testTagPrefix}_slider"),
            colors = SliderDefaults.colors(
                thumbColor = palette.primary,
                activeTrackColor = palette.primary,
                inactiveTrackColor = palette.borderSubtle,
                activeTickColor = palette.onCta,
                inactiveTickColor = palette.textMuted,
            ),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            labels.forEachIndexed { index, label ->
                val isSelected = index == selectedIndex
                val chipShape = RoundedCornerShape(999.dp)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${testTagPrefix}_chip_$index")
                        .clip(chipShape)
                        .background(
                            if (isSelected) palette.pillBg else palette.cardSurface
                        )
                        .border(
                            width = 1.dp,
                            color = if (isSelected) palette.primary else palette.borderSubtle,
                            shape = chipShape,
                        )
                        .clickable(role = Role.RadioButton) { onSelect(index) }
                        .padding(vertical = 9.dp, horizontal = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (isSelected) palette.primary else palette.textSecondary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun ApplicationVerificationCard(
    draft: BusinessApplicationDraft,
    syncResult: ApplicationSyncResult,
    onEdit: () -> Unit,
    onSubmit: () -> Unit,
    onOpenWeb: () -> Unit,
) {
    val palette = BravexoColors.current
    val strings = AppStrings.current
    val isSubmitting = syncResult is ApplicationSyncResult.Submitting
    val errorMsg = (syncResult as? ApplicationSyncResult.Failed)?.message

    BravexoGlassCard(
        borderColor = palette.primary.copy(alpha = 0.6f),
        contentPadding = PaddingValues(20.dp),
    ) {
        Text(
            text = strings.appVerifyTitle,
            style = MaterialTheme.typography.headlineSmall,
            color = palette.textPrimary,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = strings.appVerifySubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
        )

        Spacer(modifier = Modifier.height(16.dp))

        SummaryRow(strings.appCompanyLabel.removeSuffix(" *"), draft.companyName)
        SummaryRow(strings.appFullNameLabel.removeSuffix(" *"), draft.fullName)
        SummaryRow(strings.appEmailLabel.removeSuffix(" *"), draft.email)
        SummaryRow(strings.appPhoneLabel.removeSuffix(" *"), draft.phone)
        SummaryRow(strings.appWebsiteLabel.removeSuffix(" *"), draft.websiteUrl)
        if (draft.googleBusinessUrl.isNotBlank()) {
            SummaryRow("Google Business", draft.googleBusinessUrl)
        }
        SummaryRow(strings.appBudgetTitle, draft.budget.badgeLabel)
        SummaryRow(strings.appPaceTitle, draft.startPace.badgeLabel)
        SummaryRow(strings.appScopeTitle, draft.scope.badgeLabel)
        SummaryRow("Stack", draft.recommendedStack)
        if (draft.industryNotes.isNotBlank()) {
            SummaryRow("Notes", draft.industryNotes)
        }

        if (errorMsg != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.roseSoft)
                    .border(1.dp, palette.rose.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    .padding(12.dp),
            ) {
                Text(
                    text = errorMsg,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textPrimary,
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = onOpenWeb,
                    border = BorderStroke(1.dp, palette.primary),
                ) {
                    Text(
                        text = "bravexo.pl",
                        color = palette.primary,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        BravexoPrimaryButton(
            text = if (isSubmitting) strings.appSendingButton else strings.appSendButton,
            onClick = onSubmit,
            testTag = "app_confirm_submit_button",
            isLoading = isSubmitting,
        )

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
            onClick = onEdit,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("app_edit_data_button"),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, palette.borderSubtle),
        ) {
            Text(
                text = strings.appEditButton,
                color = palette.textSecondary,
            )
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    val palette = BravexoColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textMuted,
                modifier = Modifier.weight(0.38f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = palette.textPrimary,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(0.62f),
            )
        }
        HorizontalDivider(color = palette.borderSubtle.copy(alpha = 0.55f))
    }
}

@Composable
private fun ApplicationSubmittedCard(
    message: String,
    email: String,
    onBackToLogin: () -> Unit,
) {
    val palette = BravexoColors.current
    val strings = AppStrings.current
    BravexoGlassCard(
        borderColor = palette.emeraldBorder,
        contentPadding = PaddingValues(24.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(palette.emeraldSoft)
                    .border(1.dp, palette.emeraldBorder, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = palette.emerald,
                    modifier = Modifier.size(34.dp),
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = strings.appSentTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = palette.textPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                textAlign = TextAlign.Center,
            )
            if (email.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = email,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.primary,
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            BravexoPrimaryButton(
                text = strings.appBackToLogin,
                onClick = onBackToLogin,
                testTag = "app_done_back_login",
            )
        }
    }
}
