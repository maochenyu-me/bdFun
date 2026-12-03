package com.aritxonly.bdfun

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.ui.MorphingComposerSheet
import com.aritxonly.bdfun.input.DismissOnBlank
import com.aritxonly.teak.common.chrome.TeakChromeDefaults
import com.aritxonly.teak.common.icons.AppGlyph
import com.aritxonly.teak.common.icons.LucideIcons
import com.aritxonly.teak.common.material.*
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun PrivateChatComposer(content: PrivateChatComposerContent, actions: PrivateChatComposerActions) {
    var expanded by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val dismiss: () -> Unit = {
        expanded = false
        if (content.showEmoji) actions.onToggleEmoji()
        focusManager.clearFocus()
        keyboard?.hide()
    }
    androidx.activity.compose.BackHandler(enabled = expanded, onBack = dismiss)
    DismissOnBlank(expanded, dismiss)
    LaunchedEffect(content.pendingImage) { if (content.pendingImage != null) expanded = true }
    val wrapped = PrivateChatComposerActions(
        actions.onDraftChange,
        { expanded = true; actions.onToggleEmoji(); if (content.showEmoji) keyboard?.show() else keyboard?.hide() },
        actions.onPickEmoji, actions.onPickImage, actions.onClearImage, actions.onSend,
    )
    val material = PrivateChatComposerMaterial(
        TeakGlassRecipes.floatingNavigation(LocalTeakMaterialSpec.current.fineTuning), LocalTeakBackdrop.current)
    val latestContent = rememberUpdatedState(content)
    val latestActions = rememberUpdatedState(wrapped)
    val latestMaterial = rememberUpdatedState(material)
    val field = remember { movableContentOf<Boolean> { active ->
        PrivateChatMorphSurface(latestContent.value, latestActions.value, latestMaterial.value, active) { expanded = true }
    } }
    MorphingComposerSheet(
        expanded = expanded, showEmoji = content.showEmoji,
        bottomRaise = if (AppGraph.settings.bottomBarRaise) TeakChromeDefaults.RaisedBottomBarExtra else 0.dp,
        field = field,
        collapsedAction = {
            TeakGlassIconButton(onClick = wrapped.onToggleEmoji, size = 46.dp,
                recipe = material.recipe, backdrop = material.backdrop) {
                AppGlyph(LucideIcons.FaceGrinning, MiuixTheme.colorScheme.onBackgroundVariant, size = 19.dp)
            }
        },
        toolbar = { PrivateChatExpandedActions(content, wrapped) },
        onPickEmoji = wrapped.onPickEmoji,
        status = {
            if (content.uploading) androidx.compose.material3.Text("图片上传中…", color = MiuixTheme.colorScheme.onBackgroundVariant)
        },
    )
}
