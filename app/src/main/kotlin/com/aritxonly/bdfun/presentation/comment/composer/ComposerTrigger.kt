package com.aritxonly.bdfun.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aritxonly.teak.common.material.*
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.blur.Backdrop

@Composable
internal fun ComposerTrigger(label: String, onClick: () -> Unit, recipe: GlassMaterialRecipe, backdrop: Backdrop?) {
    TeakGlassSurface(modifier = Modifier.fillMaxWidth().height(46.dp).clickable(onClick = onClick),
        shape = ContinuousCornerShape(23.dp), recipe = recipe, backdrop = backdrop,
        contentAlignment = Alignment.CenterStart) {
        Text(label, modifier = Modifier.padding(horizontal = 16.dp), style = ComposerTextStyle,
            color = MiuixTheme.colorScheme.onBackgroundVariant, maxLines = 1)
    }
}
