package com.yuanyin.children.profile.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.yuanyin.children.R
import com.yuanyin.children.profile.data.AvatarCrop
import com.yuanyin.children.profile.data.AvatarDraft
import com.yuanyin.children.ui.InternalMediaImage
import com.yuanyin.children.ui.YuanyinLayout
import kotlin.math.max

private val LegacyAvatarBlue = Color(0xFF03A9F4)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AvatarEditScreen(
    currentAvatarUrl: String,
    draftUiState: AvatarDraftUiState,
    editUiState: ProfileEditUiState,
    onBack: () -> Unit,
    onImageSelected: (android.net.Uri) -> Unit,
    onSave: (AvatarCrop) -> Unit,
    onSaved: () -> Unit,
) {
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) onImageSelected(uri)
        }
    LaunchedEffect(editUiState.isSaved) {
        if (editUiState.isSaved) onSaved()
    }
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("设置头像") },
                navigationIcon = {
                    IconButton(onClick = onBack, enabled = !editUiState.isSaving) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = LegacyAvatarBlue,
                        titleContentColor = Color.White,
                        navigationIconContentColor = Color.White,
                    ),
            )
        },
    ) { padding ->
        BoxWithConstraints(
            Modifier.fillMaxSize().padding(padding).padding(YuanyinLayout.pageHorizontalPadding),
            contentAlignment = Alignment.Center,
        ) {
            val editorSize = minOf(maxWidth, (maxHeight - 180.dp).coerceAtLeast(180.dp), 420.dp)
            Column(
                Modifier.widthIn(max = YuanyinLayout.contentMaxWidth),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                when {
                    draftUiState.isPreparing -> CircularProgressIndicator()
                    draftUiState.draft != null ->
                        AvatarCropEditor(
                            draft = draftUiState.draft,
                            editorSize = editorSize,
                            isSaving = editUiState.isSaving,
                            onSave = onSave,
                        )
                    else -> CurrentAvatarPreview(currentAvatarUrl)
                }
                AvatarMessage(draftUiState.message, editUiState.message)
                TextButton(
                    onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    enabled = !draftUiState.isPreparing && !editUiState.isSaving,
                    modifier = Modifier.padding(top = 12.dp),
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                    Text(if (draftUiState.draft == null) "选择照片" else "重新选择", Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}

@Composable
private fun CurrentAvatarPreview(currentAvatarUrl: String) {
    if (currentAvatarUrl.isBlank()) {
        Image(
            painter = painterResource(R.drawable.default_avatar),
            contentDescription = "当前头像",
            modifier =
                Modifier
                    .size(144.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    .clip(CircleShape),
            contentScale = ContentScale.Crop,
        )
    } else {
        InternalMediaImage(
            imageUrl = currentAvatarUrl,
            contentDescription = "当前头像",
            modifier =
                Modifier
                    .size(144.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    .clip(CircleShape),
            contentScale = ContentScale.Crop,
        )
    }
}

@Composable
private fun AvatarCropEditor(
    draft: AvatarDraft,
    editorSize: Dp,
    isSaving: Boolean,
    onSave: (AvatarCrop) -> Unit,
) {
    var viewportPixels by remember(draft.absolutePath) { mutableFloatStateOf(0f) }
    var zoom by remember(draft.absolutePath) { mutableFloatStateOf(1f) }
    var offset by remember(draft.absolutePath) { mutableStateOf(Offset.Zero) }

    fun constrainedOffset(
        candidate: Offset,
        candidateZoom: Float,
    ): Offset {
        if (viewportPixels <= 0f) return Offset.Zero
        val baseScale = max(viewportPixels / draft.width, viewportPixels / draft.height)
        val maximumX = ((draft.width * baseScale * candidateZoom - viewportPixels) / 2f).coerceAtLeast(0f)
        val maximumY = ((draft.height * baseScale * candidateZoom - viewportPixels) / 2f).coerceAtLeast(0f)
        return Offset(
            candidate.x.coerceIn(-maximumX, maximumX),
            candidate.y.coerceIn(-maximumY, maximumY),
        )
    }

    val transformState =
        rememberTransformableState { _, zoomChange, panChange, _ ->
            val nextZoom = (zoom * zoomChange).coerceIn(1f, 4f)
            offset = constrainedOffset(offset + panChange, nextZoom)
            zoom = nextZoom
        }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(editorSize)
                .background(Color.Black)
                .onSizeChanged {
                    viewportPixels = it.width.toFloat()
                    offset = constrainedOffset(offset, zoom)
                }.transformable(transformState),
        ) {
            AsyncImage(
                model = draft.absolutePath,
                contentDescription = "待裁剪头像",
                modifier =
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer(
                            scaleX = zoom,
                            scaleY = zoom,
                            translationX = offset.x,
                            translationY = offset.y,
                        ),
                contentScale = ContentScale.Crop,
            )
            Box(Modifier.fillMaxSize().border(3.dp, Color.White, CircleShape))
        }
        Button(
            onClick = {
                if (viewportPixels <= 0f) return@Button
                val baseScale = max(viewportPixels / draft.width, viewportPixels / draft.height)
                val scaled = baseScale * zoom
                val cropEdge = viewportPixels / scaled
                onSave(
                    AvatarCrop(
                        centerX = (draft.width / 2f - offset.x / scaled) / draft.width,
                        centerY = (draft.height / 2f - offset.y / scaled) / draft.height,
                        visibleFraction = (cropEdge / minOf(draft.width, draft.height)).coerceIn(0.25f, 1f),
                    ),
                )
            },
            enabled = !isSaving && viewportPixels > 0f,
            modifier = Modifier.padding(top = 18.dp),
        ) {
            if (isSaving) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                Text("保存")
            }
        }
    }
}

@Composable
private fun AvatarMessage(
    draftMessage: AvatarDraftMessage?,
    editMessage: ProfileEditMessage?,
) {
    val text =
        when {
            draftMessage == AvatarDraftMessage.InvalidImage -> "无法读取这张图片，请重新选择。"
            draftMessage == AvatarDraftMessage.FileFailure -> "图片处理失败，请重新选择。"
            editMessage == ProfileEditMessage.InvalidInput -> "头像文件无效，请重新选择。"
            editMessage == ProfileEditMessage.Offline -> "网络不可用，请确认设备已连接缘音内网。"
            editMessage == ProfileEditMessage.Timeout -> "服务器连接超时，请稍后重试。"
            editMessage == ProfileEditMessage.InvalidResponse -> "服务器未确认头像更新，请重试。"
            editMessage == ProfileEditMessage.Unexpected -> "头像更新失败，请稍后重试。"
            else -> null
        }
    if (text != null) {
        Text(text, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 12.dp))
    }
}
