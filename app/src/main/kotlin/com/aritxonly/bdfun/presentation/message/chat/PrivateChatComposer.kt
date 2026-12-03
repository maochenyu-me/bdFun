package com.aritxonly.bdfun

import androidx.compose.runtime.*
import androidx.compose.foundation.layout.BoxScope
import com.aritxonly.bdfun.ui.CommentEditorScrim
import com.aritxonly.bdfun.ui.ComposerImeDismissEffect
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.ui.CommentEditorSheet
import com.aritxonly.bdfun.ui.ComposerTrigger
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.Modifier
import com.aritxonly.bdfun.input.DismissOnBlank
import com.aritxonly.teak.common.chrome.TeakChromeDefaults
import com.aritxonly.teak.common.icons.AppGlyph
import com.aritxonly.teak.common.icons.LucideIcons
import com.aritxonly.teak.common.material.*
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun BoxScope.PrivateChatComposer(content: PrivateChatComposerContent, actions: PrivateChatComposerActions, imagePickerOpen: Boolean) {
    var expanded by remember { mutableStateOf(false) }
    val requester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val dismiss: () -> Unit = {
        expanded = false
        if (content.showEmoji) actions.onToggleEmoji()
        focusManager.clearFocus()
        keyboard?.hide()
    }
    ComposerImeDismissEffect(expanded, content.showEmoji || imagePickerOpen, dismiss)
    CommentEditorScrim(expanded, content.showEmoji || imagePickerOpen, dismiss)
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
    LaunchedEffect(expanded) {
        if (expanded) {
            requester.requestFocus()
            if (!content.showEmoji) keyboard?.show()
        }
    }
    CommentEditorSheet(
        expanded = expanded, showEmoji = content.showEmoji,
        bottomRaise = if (AppGraph.settings.bottomBarRaise) TeakChromeDefaults.RaisedBottomBarExtra else 0.dp,
        trigger = { ComposerTrigger("发个消息聊聊呗", { expanded = true }, material.recipe, material.backdrop) },
        field = { PrivateChatTextField(content, wrapped, expanded = true, fieldModifier = Modifier.focusRequester(requester)) },
        collapsedAction = {
            TeakGlassIconButton(onClick = wrapped.onToggleEmoji, size = 46.dp,
                recipe = material.recipe, backdrop = material.backdrop) {
                AppGlyph(LucideIcons.FaceGrinning, MiuixTheme.colorScheme.onBackgroundVariant, size = 19.dp)
            }
        },
        toolbar = { PrivateChatExpandedActions(content, wrapped) },
        onPickEmoji = wrapped.onPickEmoji,
        status = {
            if (content.uploading) androidx.compose.material3.Text("图片上传中…", color = androidx.compose.ui.graphics.Color(0xFF666666))
        },
    )
}
