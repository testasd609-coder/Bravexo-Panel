package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BravexoConfig
import com.example.data.ConnectionStatus
import com.example.data.LoginSyncResult
import com.example.ui.BravexoUiState
import com.example.ui.components.BravexoAmbientBackground
import com.example.ui.components.BravexoBadgePill
import com.example.ui.components.BravexoGlassCard
import com.example.ui.components.BravexoPrimaryButton
import com.example.ui.components.BravexoTextField
import com.example.ui.components.BravexoWordmark
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.BravexoColors

@Composable
fun LoginScreen(
    uiState: BravexoUiState,
    onIdentifierChanged: (String) -> Unit,
    onPasswordChanged: (String) -> Unit,
    onRememberChanged: (Boolean) -> Unit,
    onSubmitLogin: () -> Unit,
    onOpenApplication: () -> Unit,
    onOpenInteractiveWebLogin: () -> Unit,
    onRetryConnection: () -> Unit,
    onToggleTheme: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
) {
    val palette = BravexoColors.current
    val strings = AppStrings.current
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    val isAuthenticating = uiState.loginSyncResult is LoginSyncResult.Authenticating
    val loginError = (uiState.loginSyncResult as? LoginSyncResult.Failed)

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
                    .widthIn(max = 520.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Top Brand Header + quick Theme/Language pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BravexoWordmark(logoSize = 38.dp)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        // Compact PL/EN toggle
                        Surface(
                            onClick = {
                                val next = if (uiState.language == AppLanguage.PL) AppLanguage.EN else AppLanguage.PL
                                onSelectLanguage(next)
                            },
                            modifier = Modifier.testTag("login_language_toggle"),
                            shape = RoundedCornerShape(999.dp),
                            color = palette.cardElevated.copy(alpha = 0.9f),
                            border = BorderStroke(1.dp, palette.borderSubtle),
                        ) {
                            Text(
                                text = uiState.language.code.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            )
                        }

                        // Compact Dark/Light toggle
                        Surface(
                            onClick = onToggleTheme,
                            modifier = Modifier.testTag("login_theme_toggle"),
                            shape = CircleShape,
                            color = palette.cardElevated.copy(alpha = 0.9f),
                            border = BorderStroke(1.dp, palette.borderSubtle),
                        ) {
                            Box(
                                modifier = Modifier.size(32.dp),
                                contentAlignment = Alignment.Center,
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
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Connection status pill row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    ConnectionStatusChip(
                        status = uiState.connectionStatus,
                        onRetry = onRetryConnection,
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Main Login Card
                BravexoGlassCard(
                    borderColor = palette.borderGlow.copy(alpha = 0.55f),
                    contentPadding = PaddingValues(22.dp),
                ) {
                    BravexoBadgePill(
                        text = strings.loginBadge,
                        dotColor = palette.primary,
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = strings.loginTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.textPrimary,
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = strings.loginSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    BravexoTextField(
                        label = strings.loginFieldIdentifier,
                        value = uiState.loginIdentifier,
                        onValueChange = onIdentifierChanged,
                        placeholder = strings.loginFieldIdentifierHint,
                        testTag = "login_identifier_input",
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next,
                        ),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.PersonOutline,
                                contentDescription = null,
                                tint = palette.primary,
                            )
                        },
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    BravexoTextField(
                        label = strings.loginFieldPassword,
                        value = uiState.loginPassword,
                        onValueChange = onPasswordChanged,
                        placeholder = strings.loginFieldPasswordHint,
                        testTag = "login_password_input",
                        visualTransformation = if (passwordVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { onSubmitLogin() },
                        ),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = palette.primary,
                            )
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = { passwordVisible = !passwordVisible },
                                modifier = Modifier.testTag("toggle_password_visibility"),
                            ) {
                                Icon(
                                    imageVector = if (passwordVisible) {
                                        Icons.Outlined.VisibilityOff
                                    } else {
                                        Icons.Outlined.Visibility
                                    },
                                    contentDescription = stringResource(R.string.cd_toggle_password),
                                    tint = palette.textSecondary,
                                )
                            }
                        },
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(role = Role.Checkbox) {
                                onRememberChanged(!uiState.rememberSession)
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = uiState.rememberSession,
                            onCheckedChange = onRememberChanged,
                            colors = CheckboxDefaults.colors(
                                checkedColor = palette.primary,
                                uncheckedColor = palette.borderGlow,
                                checkmarkColor = palette.onCta,
                            ),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.loginRememberSession,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                        )
                    }

                    AnimatedVisibility(visible = loginError != null) {
                        if (loginError != null) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 10.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.roseSoft)
                                    .border(1.dp, palette.rose.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                                    .padding(12.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = palette.rose,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = loginError.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textPrimary,
                                    )
                                }
                                if (loginError.allowInteractiveFallback) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    TextButton(
                                        onClick = onOpenInteractiveWebLogin,
                                        modifier = Modifier.testTag("login_web_fallback_button"),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Language,
                                            contentDescription = null,
                                            tint = palette.primary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = strings.loginOpenWebLogin,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.primary,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    BravexoPrimaryButton(
                        text = if (isAuthenticating) strings.loginSubmitting else strings.loginSubmitButton,
                        onClick = onSubmitLogin,
                        testTag = "login_submit_button",
                        isLoading = isAuthenticating,
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        color = palette.borderSubtle,
                    )
                    Text(
                        text = strings.loginOrDivider,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        color = palette.borderSubtle,
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Prominent Business Inquiry Application Button right beneath Login
                val applyShape = RoundedCornerShape(20.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_business_application_button")
                        .clip(applyShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    palette.cardSurface,
                                    palette.cardElevated,
                                    palette.emeraldSoft.copy(alpha = if (palette.isDark) 0.72f else 0.9f),
                                )
                            )
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    palette.primary.copy(alpha = 0.65f),
                                    palette.emeraldBorder,
                                )
                            ),
                            shape = applyShape,
                        )
                        .clickable(role = Role.Button, onClick = onOpenApplication)
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.primary.copy(alpha = 0.14f))
                            .border(1.dp, palette.primary.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Description,
                            contentDescription = null,
                            tint = palette.primary,
                            modifier = Modifier.size(24.dp),
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.loginApplyTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary,
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = strings.loginApplySubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(palette.primary.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = palette.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                TextButton(
                    onClick = onOpenInteractiveWebLogin,
                    modifier = Modifier.testTag("direct_bravexo_web_login_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Language,
                        contentDescription = null,
                        tint = palette.textSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.loginOpenWebLogin,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MailOutline,
                        contentDescription = null,
                        tint = palette.textMuted,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = BravexoConfig.CONTACT_EMAIL,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted,
                    )
                    Text(
                        text = "  ·  ",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.borderGlow,
                    )
                    Icon(
                        imageVector = Icons.Outlined.Phone,
                        contentDescription = null,
                        tint = palette.textMuted,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = BravexoConfig.CONTACT_PHONE,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun ConnectionStatusChip(
    status: ConnectionStatus,
    onRetry: () -> Unit,
) {
    val palette = BravexoColors.current
    val strings = AppStrings.current
    val (label, dotColor, borderColor) = when (status) {
        is ConnectionStatus.Online -> Triple(
            strings.loginStatusOnline,
            palette.emerald,
            palette.emeraldBorder,
        )
        is ConnectionStatus.Checking -> Triple(
            strings.loginStatusChecking,
            palette.amber,
            palette.borderSubtle,
        )
        is ConnectionStatus.Offline -> Triple(
            strings.loginStatusOffline,
            palette.rose,
            palette.rose.copy(alpha = 0.5f),
        )
    }

    Surface(
        onClick = onRetry,
        modifier = Modifier.testTag("connection_status_chip"),
        shape = RoundedCornerShape(999.dp),
        color = palette.cardElevated.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textPrimary,
            )
            if (status is ConnectionStatus.Offline) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    tint = palette.textSecondary,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
    }
}
