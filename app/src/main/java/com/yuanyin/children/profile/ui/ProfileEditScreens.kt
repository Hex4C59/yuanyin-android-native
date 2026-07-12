package com.yuanyin.children.profile.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.yuanyin.children.R
import com.yuanyin.children.ui.YuanyinLayout

private val LegacyEditBlue = Color(0xFF03A9F4)

val ProfileBurdenTypes = listOf("自闭症", "听觉障碍", "功能性构音障碍", "言语发音迟缓", "无")

@Composable
fun NicknameEditScreen(
    initialValue: String,
    editUiState: ProfileEditUiState,
    onBack: () -> Unit,
    onSave: (String) -> Unit,
    onSaved: () -> Unit,
) {
    var nickname by rememberSaveable(initialValue) { mutableStateOf(initialValue) }
    ProfileEditScaffold("设置昵称", onBack) {
        Column(
            Modifier.fillMaxWidth().padding(top = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            OutlinedTextField(
                value = nickname,
                onValueChange = { value ->
                    if (value.codePointCount(0, value.length) <= 50) nickname = value
                },
                label = { Text("昵称") },
                placeholder = { Text("请输入昵称") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                supportingText = { Text("${nickname.codePointCount(0, nickname.length)}/50") },
            )
            ProfileEditMessage(editUiState.message, invalidInputText = "昵称应为1-50个字符。")
            EditActions(
                isSaving = editUiState.isSaving,
                canSave = nickname.isNotBlank(),
                onSave = { onSave(nickname) },
                onCancel = onBack,
            )
        }
    }
    SavedEffect(editUiState, onSaved)
}

@Composable
fun SexEditScreen(
    initialValue: String,
    editUiState: ProfileEditUiState,
    onBack: () -> Unit,
    onSave: (String) -> Unit,
    onSaved: () -> Unit,
) {
    var selected by rememberSaveable(initialValue) {
        mutableStateOf(
            when (initialValue) {
                "男" -> "m"
                "女" -> "f"
                else -> null
            },
        )
    }
    ProfileEditScaffold("设置性别", onBack) {
        Column(
            Modifier.fillMaxWidth().padding(top = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("请设置性别", style = MaterialTheme.typography.titleMedium, color = LegacyEditBlue)
            Row(
                Modifier.fillMaxWidth().padding(top = 20.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                SexChoice("m", "男", selected == "m", onSelect = { selected = "m" })
                SexChoice("f", "女", selected == "f", onSelect = { selected = "f" })
            }
            ProfileEditMessage(editUiState.message, invalidInputText = "请先选择性别。")
            EditActions(
                isSaving = editUiState.isSaving,
                canSave = selected != null,
                onSave = { selected?.let(onSave) },
                onCancel = onBack,
            )
        }
    }
    SavedEffect(editUiState, onSaved)
}

@Composable
fun BurdenTypeEditScreen(
    initialValue: String,
    editUiState: ProfileEditUiState,
    onBack: () -> Unit,
    onSave: (String) -> Unit,
    onSaved: () -> Unit,
) {
    var selected by rememberSaveable(initialValue) {
        mutableStateOf(initialValue.takeIf(ProfileBurdenTypes::contains))
    }
    ProfileEditScaffold("言语障碍类型", onBack) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = 16.dp)) {
            Text(
                "请选择言语障碍类型",
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 12.dp),
                style = MaterialTheme.typography.titleMedium,
                color = LegacyEditBlue,
            )
            ProfileBurdenTypes.forEach { option ->
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = selected == option,
                                onClick = { selected = option },
                                role = Role.RadioButton,
                            ).padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = selected == option, onClick = null)
                    Text(option, modifier = Modifier.padding(start = 12.dp))
                }
            }
            ProfileEditMessage(editUiState.message, invalidInputText = "请先选择言语障碍类型。")
            EditActions(
                isSaving = editUiState.isSaving,
                canSave = selected != null,
                onSave = { selected?.let(onSave) },
                onCancel = onBack,
            )
        }
    }
    SavedEffect(editUiState, onSaved)
}

@Composable
private fun SexChoice(
    value: String,
    label: String,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    Column(
        modifier = Modifier.clickable(onClick = onSelect).padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val resource =
            when {
                value == "m" && selected -> R.drawable.boy_selected
                value == "m" -> R.drawable.boy_unselected
                value == "f" && selected -> R.drawable.girl_selected
                else -> R.drawable.girl_unselected
            }
        Image(
            painter = painterResource(resource),
            contentDescription = label,
            modifier = Modifier.size(132.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileEditScaffold(
    title: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = LegacyEditBlue,
                        titleContentColor = Color.White,
                        navigationIconContentColor = Color.White,
                    ),
            )
        },
    ) { padding ->
        Box(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = YuanyinLayout.pageHorizontalPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(Modifier.widthIn(max = 640.dp).fillMaxSize()) { content() }
        }
    }
}

@Composable
private fun EditActions(
    isSaving: Boolean,
    canSave: Boolean,
    onSave: () -> Unit,
    onCancel: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(top = 24.dp)) {
        Button(
            onClick = onSave,
            enabled = canSave && !isSaving,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (isSaving) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = Color.White)
            } else {
                Text("确认")
            }
        }
        TextButton(onClick = onCancel, enabled = !isSaving, modifier = Modifier.fillMaxWidth()) {
            Text("取消")
        }
    }
}

@Composable
private fun ProfileEditMessage(
    message: ProfileEditMessage?,
    invalidInputText: String,
) {
    if (message == null) return
    val text =
        when (message) {
            ProfileEditMessage.InvalidInput -> invalidInputText
            ProfileEditMessage.Offline -> "网络不可用，请确认设备已连接缘音内网。"
            ProfileEditMessage.Timeout -> "保存超时，请稍后重试。"
            ProfileEditMessage.InvalidResponse -> "服务器未确认资料更新，请重试。"
            ProfileEditMessage.Unexpected -> "资料保存失败，请稍后重试。"
        }
    Text(
        text,
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        color = MaterialTheme.colorScheme.error,
    )
}

@Composable
private fun SavedEffect(
    editUiState: ProfileEditUiState,
    onSaved: () -> Unit,
) {
    LaunchedEffect(editUiState.isSaved) {
        if (editUiState.isSaved) onSaved()
    }
}
