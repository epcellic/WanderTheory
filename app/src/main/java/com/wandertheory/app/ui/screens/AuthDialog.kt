package com.wandertheory.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.wandertheory.app.data.CloudSyncClient
import com.wandertheory.app.ui.components.GlassChip
import com.wandertheory.app.ui.components.GlowingPrimaryButton
import com.wandertheory.app.ui.i18n.LocalAppStrings
import com.wandertheory.app.ui.theme.LocalWanderPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class AuthTab {
    LOGIN_PASSWORD,
    LOGIN_CODE,
    REGISTER,
    RESET
}

@Composable
fun CloudAuthDialog(
    initialServerUrl: String,
    initialEmail: String,
    onAuthenticated: (serverUrl: String, email: String, token: String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalWanderPalette.current
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()

    var tab by remember { mutableStateOf(AuthTab.LOGIN_PASSWORD) }
    val normalizedInitial = remember(initialServerUrl) {
        CloudSyncClient.normalizeServerUrl(initialServerUrl).ifBlank { CloudSyncClient.DEFAULT_SERVER_URL }
    }
    var useCustomServer by remember {
        mutableStateOf(normalizedInitial != CloudSyncClient.DEFAULT_SERVER_URL)
    }
    var serverUrl by remember { mutableStateOf(normalizedInitial) }
    var email by remember { mutableStateOf(initialEmail) }
    var code by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    var countdown by remember { mutableIntStateOf(0) }
    var sendingCode by remember { mutableStateOf(false) }
    var submitting by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var infoMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(countdown) {
        if (countdown > 0) {
            delay(1000)
            countdown -= 1
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = palette.primary,
        unfocusedBorderColor = palette.glassBorder,
        focusedTextColor = palette.onSurface,
        unfocusedTextColor = palette.onSurface,
        focusedLabelColor = palette.primary,
        unfocusedLabelColor = palette.onSurfaceVariant,
        cursorColor = palette.primary
    )

    val cardShape = RoundedCornerShape(26.dp)
    val cardBg = if (palette.isDark) Color(0xFF171633) else Color(0xFFFFFFFF)
    val borderBrush = Brush.linearGradient(
        listOf(palette.primary, palette.primaryContainer, palette.tertiary.copy(alpha = 0.75f))
    )

    Dialog(
        onDismissRequest = { if (!submitting) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .shadow(22.dp, cardShape)
                .clip(cardShape)
                .background(cardBg)
                .border(1.5.dp, borderBrush, cardShape)
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.accountLoginTitle,
                        color = palette.onSurface,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(palette.glassSurfaceElevated)
                            .clickable(enabled = !submitting, onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = strings.cancel,
                            tint = palette.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Mode Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GlassChip(selected = tab == AuthTab.LOGIN_PASSWORD, onClick = { tab = AuthTab.LOGIN_PASSWORD; errorMsg = null }) {
                        Text(strings.authTabPassword, color = palette.onSurface, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    GlassChip(selected = tab == AuthTab.LOGIN_CODE, onClick = { tab = AuthTab.LOGIN_CODE; errorMsg = null }) {
                        Text(strings.authTabCode, color = palette.onSurface, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    GlassChip(selected = tab == AuthTab.REGISTER, onClick = { tab = AuthTab.REGISTER; errorMsg = null }) {
                        Text(strings.authTabRegister, color = palette.onSurface, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    GlassChip(selected = tab == AuthTab.RESET, onClick = { tab = AuthTab.RESET; errorMsg = null }) {
                        Text(strings.authTabReset, color = palette.onSurface, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Server Selector (Default Server by default, optional Custom Server toggle)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.glassSurfaceElevated)
                        .border(1.dp, palette.glassBorder, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (useCustomServer) strings.authCustomServerToggle else strings.authDefaultServerBadge,
                            color = palette.onSurface,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (useCustomServer) {
                                serverUrl.ifBlank { CloudSyncClient.DEFAULT_SERVER_DISPLAY }
                            } else {
                                CloudSyncClient.DEFAULT_SERVER_DISPLAY
                            },
                            color = palette.onSurfaceVariant,
                            fontSize = 11.sp
                        )
                    }
                    Text(
                        text = if (useCustomServer) strings.authUseDefaultServer else strings.authCustomServerToggle,
                        color = palette.primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.primaryContainer.copy(alpha = if (palette.isDark) 0.24f else 0.14f))
                            .clickable {
                                useCustomServer = !useCustomServer
                                if (!useCustomServer) {
                                    serverUrl = CloudSyncClient.DEFAULT_SERVER_URL
                                }
                                errorMsg = null
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                AnimatedVisibility(visible = useCustomServer) {
                    OutlinedTextField(
                        value = serverUrl,
                        onValueChange = { serverUrl = it; errorMsg = null },
                        label = { Text(strings.authServerUrlLabel) },
                        placeholder = { Text(strings.authServerUrlHint, color = palette.outline, fontSize = 12.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Email
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it; errorMsg = null },
                    label = { Text(strings.authEmailLabel) },
                    placeholder = { Text(strings.authEmailHint, color = palette.outline) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                // Email OTP Code Row (for OTP Login / Register / Reset)
                if (tab != AuthTab.LOGIN_PASSWORD) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = code,
                            onValueChange = { if (it.length <= 6) code = it.filter(Char::isDigit); errorMsg = null },
                            label = { Text(strings.authCodeLabel) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )

                        val canSend = countdown == 0 && !sendingCode && !submitting
                        Box(
                            modifier = Modifier
                                .height(54.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (canSend) palette.primaryContainer else palette.glassSurfaceElevated
                                )
                                .border(1.dp, palette.glassBorder, RoundedCornerShape(14.dp))
                                .clickable(enabled = canSend) {
                                    val activeRawUrl = if (useCustomServer) serverUrl else CloudSyncClient.DEFAULT_SERVER_URL
                                    val urlNorm = CloudSyncClient.normalizeServerUrl(activeRawUrl)
                                    if (urlNorm.isBlank()) {
                                        errorMsg = strings.authNeedServerUrl
                                        return@clickable
                                    }
                                    if (!email.contains("@")) {
                                        errorMsg = strings.authNeedEmail
                                        return@clickable
                                    }
                                    val purpose = when (tab) {
                                        AuthTab.REGISTER -> "register"
                                        AuthTab.RESET -> "reset"
                                        else -> "login"
                                    }
                                    sendingCode = true
                                    errorMsg = null
                                    infoMsg = null
                                    scope.launch {
                                        val res = withContext(Dispatchers.IO) {
                                            CloudSyncClient.sendCode(urlNorm, email, purpose)
                                        }
                                        sendingCode = false
                                        if (res.ok) {
                                            countdown = 60
                                            infoMsg = strings.authCodeSent
                                        } else {
                                            errorMsg = res.error
                                        }
                                    }
                                }
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (sendingCode) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Text(
                                    text = if (countdown > 0) "${countdown}s" else strings.authSendCode,
                                    color = if (canSend) palette.onPrimary else palette.onSurfaceVariant,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Password Field (for Password Login / Register / Reset)
                if (tab != AuthTab.LOGIN_CODE) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it; errorMsg = null },
                        label = {
                            Text(if (tab == AuthTab.RESET) strings.authNewPasswordLabel else strings.authPasswordLabel)
                        },
                        singleLine = true,
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            Icon(
                                imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = null,
                                tint = palette.onSurfaceVariant,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable { showPassword = !showPassword }
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Inline status feedback
                if (!errorMsg.isNullOrBlank()) {
                    Text(
                        text = errorMsg!!,
                        color = palette.error,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                } else if (!infoMsg.isNullOrBlank()) {
                    Text(
                        text = infoMsg!!,
                        color = palette.emerald,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(Modifier.height(2.dp))

                // Submit CTA
                val submitLabel = when (tab) {
                    AuthTab.REGISTER -> strings.authSubmitRegister
                    AuthTab.RESET -> strings.authSubmitReset
                    else -> strings.authSubmitLogin
                }
                if (submitting) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.primaryContainer.copy(alpha = 0.6f)),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = palette.onPrimary,
                            strokeWidth = 2.4.dp,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                } else {
                    GlowingPrimaryButton(
                        text = submitLabel,
                        onClick = {
                            val activeRawUrl = if (useCustomServer) serverUrl else CloudSyncClient.DEFAULT_SERVER_URL
                            val urlNorm = CloudSyncClient.normalizeServerUrl(activeRawUrl)
                            if (urlNorm.isBlank()) {
                                errorMsg = strings.authNeedServerUrl
                                return@GlowingPrimaryButton
                            }
                            if (!email.contains("@")) {
                                errorMsg = strings.authNeedEmail
                                return@GlowingPrimaryButton
                            }
                            if (tab != AuthTab.LOGIN_PASSWORD && code.length < 6) {
                                errorMsg = strings.authNeedCode
                                return@GlowingPrimaryButton
                            }
                            if (tab != AuthTab.LOGIN_CODE && password.length < 6) {
                                errorMsg = strings.authNeedPassword
                                return@GlowingPrimaryButton
                            }

                            submitting = true
                            errorMsg = null
                            scope.launch {
                                val res = withContext(Dispatchers.IO) {
                                    when (tab) {
                                        AuthTab.LOGIN_PASSWORD -> CloudSyncClient.loginWithPassword(urlNorm, email, password)
                                        AuthTab.LOGIN_CODE -> CloudSyncClient.loginWithCode(urlNorm, email, code)
                                        AuthTab.REGISTER -> CloudSyncClient.register(urlNorm, email, code, password)
                                        AuthTab.RESET -> CloudSyncClient.resetPassword(urlNorm, email, code, password)
                                    }
                                }
                                submitting = false
                                if (res.ok && res.token.isNotBlank()) {
                                    onAuthenticated(urlNorm, res.email.ifBlank { email.trim() }, res.token)
                                } else {
                                    errorMsg = res.error
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
