package com.aritxonly.bdfun

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.ui.ContinuousCornerShape
import com.aritxonly.teak.common.material.TeakGlassSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun PrivateChatMorphSurface(content: PrivateChatComposerContent, actions: PrivateChatComposerActions,
    material: PrivateChatComposerMaterial, expanded: Boolean, onFocused: () -> Unit) {
    val progress by animateFloatAsState(if (expanded) 1f else 0f, tween(260), label = "chatMaterial")
    val height by animateDpAsState(if (expanded) 100.dp else 46.dp, tween(260), label = "chatHeight")
    val radius by animateDpAsState(if (expanded) 18.dp else 23.dp, tween(260), label = "chatCorner")
    TeakGlassSurface(modifier = Modifier.fillMaxWidth().heightIn(min = height, max = 160.dp),
        shape = ContinuousCornerShape(radius), recipe = material.recipe, backdrop = material.backdrop,
        materialAlpha = 1f - progress, materialAlphaProvider = null, flatBackgroundAlpha = 1f,
        flatBackgroundColor = MiuixTheme.colorScheme.surfaceContainer,
        contentAlignment = BiasAlignment(horizontalBias = -1f, verticalBias = -progress)) {
        Box(Modifier.fillMaxWidth()) {
            PrivateChatTextField(content, actions, expanded, onFocused)
            if (!expanded) PrivateChatActionRow(content, actions)
        }
    }
}
