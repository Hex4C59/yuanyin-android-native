package com.yuanyin.children.auth.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.text.HtmlCompat
import com.yuanyin.children.R
import com.yuanyin.children.auth.model.UserMode
import java.time.Year

private val LegacyLoginBlue = Color(0xFF03A9F4)
private val LegacyFieldBlue = Color(0xFF459BDE)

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
    LegacyAuthScaffold(
        title = if (uiState.page == AuthPage.SignIn) "言语康复专家" else "用户注册",
        showBack = uiState.page == AuthPage.Registration,
        onBack = onShowSignIn,
    ) {
        when (uiState.page) {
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
    if (uiState.isAgreementVisible) UserAgreementDialog(onDismiss = onHideAgreement)
}

@Composable
private fun LegacyAuthScaffold(
    title: String,
    showBack: Boolean,
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(LegacyLoginBlue)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                if (showBack) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.align(Alignment.CenterStart),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回登录", tint = Color.White)
                    }
                }
                Text(
                    text = title,
                    modifier = Modifier.align(Alignment.Center).testTag("auth-page-title"),
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.height(12.dp))
            content()
            Spacer(Modifier.height(20.dp))
            Text(
                text = "Copyright © ${Year.now().value}",
                color = Color.White,
                style = MaterialTheme.typography.labelMedium,
            )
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
    LegacyAuthCard {
        Text(
            text = "账号密码登录",
            modifier = Modifier.align(Alignment.CenterHorizontally),
            color = LegacyLoginBlue,
            style = MaterialTheme.typography.titleLarge,
        )
        HorizontalDivider(color = LegacyLoginBlue)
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
            Text("记住密码")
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
            Text("用户注册", color = LegacyFieldBlue)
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
    LegacyAuthCard(maxWidth = 620.dp) {
        Text(
            text = "用户注册",
            modifier = Modifier.align(Alignment.CenterHorizontally),
            color = LegacyLoginBlue,
            style = MaterialTheme.typography.titleLarge,
        )
        HorizontalDivider(color = LegacyLoginBlue)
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
                colors = ButtonDefaults.buttonColors(containerColor = LegacyLoginBlue),
                shape = RoundedCornerShape(4.dp),
            ) {
                if (state.isRequestingCode) {
                    CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Text("获取验证码")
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
            Text("阅读并同意")
            TextButton(onClick = onShowAgreement, enabled = enabled) {
                Text("用户协议", color = LegacyFieldBlue)
            }
        }
        state.message?.let {
            AuthMessage(it.displayText(), isError = it != RegistrationMessage.CodeReady)
        }
        PrimaryAuthButton(text = "注册", isLoading = state.isSubmitting, onClick = onRegister, enabled = enabled)
        TextButton(onClick = onShowSignIn, enabled = enabled, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("直接登录", color = LegacyFieldBlue)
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
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, (mode, label) ->
            SegmentedButton(
                selected = selected == mode,
                onClick = { onSelected(mode) },
                enabled = enabled,
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
            ) {
                Text(label)
            }
        }
    }
}

@Composable
private fun LegacyAuthCard(
    maxWidth: androidx.compose.ui.unit.Dp = 520.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = Modifier.widthIn(max = maxWidth).fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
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
        modifier = Modifier.fillMaxWidth().height(48.dp),
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(containerColor = LegacyLoginBlue),
        shape = RoundedCornerShape(4.dp),
    ) {
        if (isLoading) {
            CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
        } else {
            Text(text)
        }
    }
}

@Composable
private fun AuthMessage(
    text: String,
    isError: Boolean,
) {
    Text(
        text = text,
        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
        style = MaterialTheme.typography.bodyLarge,
    )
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
            shape = RoundedCornerShape(6.dp),
            color = Color.White,
        ) {
            Column(Modifier.padding(20.dp)) {
                Text("用户协议", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text(
                    text = agreementText,
                    modifier =
                        Modifier
                            .weight(
                                1f,
                            ).fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 12.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Button(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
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
