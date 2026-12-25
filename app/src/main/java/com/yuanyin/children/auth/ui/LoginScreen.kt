package com.yuanyin.children.auth.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.text.HtmlCompat
import com.yuanyin.children.R
import com.yuanyin.children.auth.model.UserMode
import com.yuanyin.children.ui.theme.YuanyinMotion
import java.time.Year

@Composable
fun LoginScreen(
    uiState: LoginUiState,
    onPhoneNumberChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onRememberPasswordChange: (Boolean) -> Unit = {},
    onTogglePasswordVisibility: () -> Unit,
    onSignIn: () -> Unit,
    onShowRegistration: () -> Unit = {},
    onShowSignIn: () -> Unit = {},
    onRegistrationPhoneChange: (String) -> Unit = {},
    onRegistrationCodeChange: (String) -> Unit = {},
    onRegistrationPasswordChange: (String) -> Unit = {},
    onRegistrationConfirmationChange: (String) -> Unit = {},
    onRegistrationUserModeChange: (UserMode) -> Unit = {},
    onRegistrationAgreementChange: (Boolean) -> Unit = {},
    onRequestRegistrationCode: () -> Unit = {},
    onRegister: () -> Unit = {},
    onShowAgreement: () -> Unit = {},
    onHideAgreement: () -> Unit = {},
) {
    AuthAmbientScaffold(
        title = if (uiState.page == AuthPage.SignIn) "言语康复专家" else "用户注册",
        showBack = uiState.page == AuthPage.Registration,
        onBack = onShowSignIn,
    ) {
        AnimatedContent(
            targetState = uiState.page,
            transitionSpec = {
                YuanyinMotion.hierarchyTransition(forward = targetState == AuthPage.Registration)
            },
            label = "auth-page",
        ) { page ->
            when (page) {
                AuthPage.SignIn ->
                    LoginForm(
                        uiState = uiState,
                        onPhoneNumberChange = onPhoneNumberChange,
                        onPasswordChange = onPasswordChange,
                        onRememberPasswordChange = onRememberPasswordChange,
                        onTogglePasswordVisibility = onTogglePasswordVisibility,
                        onSignIn = onSignIn,
                        onShowRegistration = onShowRegistration,
                    )
                AuthPage.Registration ->
                    RegistrationForm(
                        state = uiState.registration,
                        onPhoneNumberChange = onRegistrationPhoneChange,
                        onVerificationCodeChange = onRegistrationCodeChange,
                        onPasswordChange = onRegistrationPasswordChange,
                        onConfirmationChange = onRegistrationConfirmationChange,
                        onUserModeChange = onRegistrationUserModeChange,
                        onAgreementChange = onRegistrationAgreementChange,
                        onRequestCode = onRequestRegistrationCode,
                        onRegister = onRegister,
                        onShowAgreement = onShowAgreement,
                        onShowSignIn = onShowSignIn,
                    )
            }
        }
    }
    if (uiState.isAgreementVisible) UserAgreementDialog(onDismiss = onHideAgreement)
}

@Composable
private fun AuthAmbientScaffold(
    title: String,
    showBack: Boolean,
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    val isDark = isSystemInDarkTheme()
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
    ) {
        Image(
            painter = painterResource(R.drawable.login_ambient_backdrop),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alpha = if (isDark) 0.14f else 0.92f,
        )
        BoxWithConstraints(
            modifier =
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding(),
        ) {
            val viewportHeight = maxHeight
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = viewportHeight)
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(44.dp)) {
                    if (showBack) {
                        OutlinedButton(
                            onClick = onBack,
                            modifier =
                                Modifier
                                    .align(Alignment.CenterStart)
                                    .height(42.dp)
                                    .semantics(mergeDescendants = true) {
                                        contentDescription = "返回登录"
                                    },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            colors =
                                ButtonDefaults.outlinedButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                "返回",
                                modifier = Modifier.padding(start = 6.dp).clearAndSetSemantics {},
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            modifier = Modifier.size(56.dp),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            shadowElevation = 3.dp,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.GraphicEq,
                                    contentDescription = null,
                                    modifier = Modifier.size(30.dp),
                                )
                            }
                        }
                        if (!showBack) {
                            Text(
                                text = "缘音",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                        Text(
                            text = title,
                            modifier = Modifier.testTag("auth-page-title"),
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    content()
                }
                Text(
                    text = "Copyright © ${Year.now().value}",
                    modifier = Modifier.padding(top = 12.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

@Composable
private fun LoginForm(
    uiState: LoginUiState,
    onPhoneNumberChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onRememberPasswordChange: (Boolean) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onSignIn: () -> Unit,
    onShowRegistration: () -> Unit,
) {
    AuthFloatingCard(maxWidth = 468.dp) {
        Text(
            text = "账号密码登录",
            modifier = Modifier.align(Alignment.CenterHorizontally),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(2.dp))
        AuthTextField(
            value = uiState.phoneNumber,
            onValueChange = onPhoneNumberChange,
            label = "请输入手机号码",
            keyboardType = KeyboardType.Phone,
            leadingIcon = { Icon(Icons.Default.PhoneAndroid, contentDescription = null) },
            enabled = !uiState.isSubmitting,
        )
        AuthTextField(
            value = uiState.password,
            onValueChange = onPasswordChange,
            label = "请输入密码",
            keyboardType = KeyboardType.Password,
            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
            trailingIcon = {
                IconButton(onClick = onTogglePasswordVisibility, enabled = !uiState.isSubmitting) {
                    Icon(
                        imageVector =
                            if (uiState.isPasswordVisible) {
                                Icons.Default.VisibilityOff
                            } else {
                                Icons.Default.Visibility
                            },
                        contentDescription = if (uiState.isPasswordVisible) "隐藏密码" else "显示密码",
                    )
                }
            },
            visualTransformation =
                if (uiState.isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            enabled = !uiState.isSubmitting,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = uiState.rememberPassword,
                onCheckedChange = onRememberPasswordChange,
                modifier = Modifier.semantics { contentDescription = "记住密码选项" },
                enabled = !uiState.isSubmitting,
            )
            Text("记住密码", style = MaterialTheme.typography.bodyMedium)
        }
        uiState.message?.let {
            AuthMessage(it.displayText(), isError = it != LoginMessage.RegistrationComplete)
        }
        PrimaryAuthButton(
            text = "登录",
            isLoading = uiState.isSubmitting,
            onClick = onSignIn,
        )
        TextButton(onClick = onShowRegistration, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text(
                "用户注册",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun RegistrationForm(
    state: RegistrationUiState,
    onPhoneNumberChange: (String) -> Unit,
    onVerificationCodeChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConfirmationChange: (String) -> Unit,
    onUserModeChange: (UserMode) -> Unit,
    onAgreementChange: (Boolean) -> Unit,
    onRequestCode: () -> Unit,
    onRegister: () -> Unit,
    onShowAgreement: () -> Unit,
    onShowSignIn: () -> Unit,
) {
    val enabled = !state.isSubmitting && !state.isRequestingCode
    AuthFloatingCard(maxWidth = 560.dp) {
        AuthTextField(
            value = state.phoneNumber,
            onValueChange = onPhoneNumberChange,
            label = "请输入手机号",
            keyboardType = KeyboardType.Phone,
            leadingIcon = { Icon(Icons.Default.PhoneAndroid, contentDescription = null) },
            enabled = enabled,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AuthTextField(
                value = state.verificationCode,
                onValueChange = onVerificationCodeChange,
                label = "短信验证码",
                keyboardType = KeyboardType.Number,
                leadingIcon = { Icon(Icons.Default.Mail, contentDescription = null) },
                enabled = enabled,
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = onRequestCode,
                enabled = enabled,
                modifier = Modifier.width(132.dp).height(56.dp),
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                shape = RoundedCornerShape(14.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
            ) {
                if (state.isRequestingCode) {
                    CircularProgressIndicator(
                        Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text("获取验证码", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        AuthTextField(
            value = state.password,
            onValueChange = onPasswordChange,
            label = "请输入密码（6-16位字符）",
            keyboardType = KeyboardType.Password,
            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
            visualTransformation = PasswordVisualTransformation(),
            enabled = enabled,
        )
        AuthTextField(
            value = state.confirmation,
            onValueChange = onConfirmationChange,
            label = "请再次输入确认密码",
            keyboardType = KeyboardType.Password,
            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
            visualTransformation = PasswordVisualTransformation(),
            enabled = enabled,
        )
        UserModeSelector(state.userMode, enabled, onUserModeChange)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = state.hasAcceptedAgreement,
                onCheckedChange = onAgreementChange,
                enabled = enabled,
            )
            Text("阅读并同意", style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = onShowAgreement, enabled = enabled) {
                Text("用户协议", color = MaterialTheme.colorScheme.primary)
            }
        }
        state.message?.let {
            AuthMessage(it.displayText(), isError = it != RegistrationMessage.CodeReady)
        }
        PrimaryAuthButton(text = "注册", isLoading = state.isSubmitting, onClick = onRegister, enabled = enabled)
        TextButton(onClick = onShowSignIn, enabled = enabled, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("直接登录", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun UserModeSelector(
    selected: UserMode,
    enabled: Boolean,
    onSelected: (UserMode) -> Unit,
) {
    val options = listOf(UserMode.Child to "儿童", UserMode.Elder to "老人")
    val colors = MaterialTheme.colorScheme
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, (mode, label) ->
            SegmentedButton(
                selected = selected == mode,
                onClick = { onSelected(mode) },
                enabled = enabled,
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
                colors =
                    SegmentedButtonDefaults.colors(
                        activeContainerColor = colors.primaryContainer,
                        activeContentColor = colors.onPrimaryContainer,
                        inactiveContainerColor = colors.surfaceContainerLow,
                        inactiveContentColor = colors.onSurfaceVariant,
                        activeBorderColor = colors.outlineVariant,
                        inactiveBorderColor = colors.outlineVariant,
                    ),
            ) {
                Text(label)
            }
        }
    }
}

@Composable
private fun AuthFloatingCard(
    maxWidth: Dp = 468.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = Modifier.widthIn(max = maxWidth).fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        shadowElevation = 6.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 28.dp, vertical = 26.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content,
        )
    }
}

@Composable
private fun AuthTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType,
    leadingIcon: @Composable (() -> Unit),
    enabled: Boolean,
    modifier: Modifier = Modifier,
    trailingIcon: @Composable (() -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
) {
    val colors = MaterialTheme.colorScheme
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        label = { Text(label) },
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        visualTransformation = visualTransformation,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors =
            OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.surfaceContainerLowest,
                unfocusedContainerColor = colors.surfaceContainerLow,
                disabledContainerColor = colors.surfaceContainerLow,
                focusedBorderColor = colors.primary,
                unfocusedBorderColor = colors.outlineVariant,
            ),
    )
}

@Composable
private fun PrimaryAuthButton(
    text: String,
    isLoading: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = !isLoading,
) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(54.dp),
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
        shape = CircleShape,
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp, pressedElevation = 0.dp),
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                Modifier.size(20.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.dp,
            )
        } else {
            Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun AuthMessage(
    text: String,
    isError: Boolean,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color =
            if (isError) {
                MaterialTheme.colorScheme.errorContainer
            } else {
                MaterialTheme.colorScheme.primaryContainer
            },
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            color =
                if (isError) {
                    MaterialTheme.colorScheme.onErrorContainer
                } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                },
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun UserAgreementDialog(onDismiss: () -> Unit) {
    val resources = LocalResources.current
    val agreementText =
        remember(resources) {
            resources.openRawResource(R.raw.legacy_user_agreement).bufferedReader().use { reader ->
                val html = reader.readText()
                val body = html.substringAfterLast("<body", html).substringAfter('>', html).substringBefore("</body>")
                HtmlCompat
                    .fromHtml(body, HtmlCompat.FROM_HTML_MODE_LEGACY)
                    .toString()
                    .replace(Regex("\\n{3,}"), "\n\n")
                    .trim()
            }
        }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.86f),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
        ) {
            Column(Modifier.padding(20.dp)) {
                Text("用户协议", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text(
                    text = agreementText,
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 12.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Button(onClick = onDismiss, modifier = Modifier.align(Alignment.End), shape = CircleShape) {
                    Text("关闭")
                }
            }
        }
    }
}

private fun LoginMessage.displayText(): String =
    when (this) {
        LoginMessage.InvalidPhoneNumber -> "请输入正确的手机号码。"
        LoginMessage.InvalidPassword -> "请输入正确的密码。密码应为6-16位数字和字母的组合。"
        LoginMessage.InvalidCredentials -> "用户未注册或提供的登录信息不正确。"
        LoginMessage.SessionExpired -> "登录状态已过期，请重新登录。"
        LoginMessage.Offline -> "网络不可用，请确认设备已连接缘音内网。"
        LoginMessage.Timeout -> "服务器连接超时，请稍后重试。"
        LoginMessage.InvalidResponse -> "服务器返回了无法识别的数据。"
        LoginMessage.Unexpected -> "登录失败，请稍后重试。"
        LoginMessage.LogoutNotConfirmed -> "已清除本机会话，但服务器退出状态未能确认。"
        LoginMessage.RegistrationComplete -> "注册成功，请使用新密码登录。"
    }

private fun RegistrationMessage.displayText(): String =
    when (this) {
        RegistrationMessage.InvalidPhoneNumber -> "请输入正确的手机号码。"
        RegistrationMessage.InvalidVerificationCode -> "请输入6位验证码。"
        RegistrationMessage.InvalidPassword -> "密码应为6-16位数字和字母的组合。"
        RegistrationMessage.PasswordMismatch -> "两次密码不一致，请重新输入。"
        RegistrationMessage.AgreementRequired -> "请阅读并同意用户协议。"
        RegistrationMessage.CodeReady -> "验证码已生成，请输入 123456。"
        RegistrationMessage.VerificationRejected -> "验证码错误或当前环境未启用模拟验证。"
        RegistrationMessage.VerificationUnavailable -> "当前环境未启用模拟验证码。"
        RegistrationMessage.AlreadyRegistered -> "手机号已注册，请直接登录。"
        RegistrationMessage.RateLimited -> "请求过于频繁，请稍后再试。"
        RegistrationMessage.Offline -> "网络不可用，请确认设备已连接缘音内网。"
        RegistrationMessage.Timeout -> "服务器连接超时，请稍后重试。"
        RegistrationMessage.InvalidResponse -> "服务器返回了无法识别的数据。"
        RegistrationMessage.Unexpected -> "注册失败，请稍后重试。"
    }
