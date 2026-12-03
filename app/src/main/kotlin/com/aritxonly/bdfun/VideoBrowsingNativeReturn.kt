package com.aritxonly.bdfun

import com.aritxonly.bdfun.feature.video.application.VideoBrowsingState

internal fun VideoActivity.returnToTransitionParent(
    snapshot: VideoBrowsingState,
): Boolean {
    val parent = browsing.transitionParent?.get()?.takeUnless { it.isFinishing || it.isDestroyed } ?: return false
    if (browsing.transitionChildKey != browsing.stateHolder.state.value.current?.key ||
        parent.browsing.stateHolder.state.value.current?.key != snapshot.current?.key
    ) return false
    browsing.transitionParent = null
    parent.browsing.stateHolder.restore(snapshot)
    finish()
    return true
}

internal fun VideoActivity.discardTransitionParents() {
    var link = browsing.transitionParent
    browsing.transitionParent = null
    while (link != null) {
        val parent = link.get() ?: break
        if (parent.isDestroyed) break
        link = parent.browsing.transitionParent
        parent.browsing.transitionParent = null
        if (!parent.isFinishing) parent.finishWithoutOneTake()
    }
}

internal fun VideoActivity.finishBrowsingReplacement() {
    discardTransitionParents()
    finishWithoutOneTake()
}
