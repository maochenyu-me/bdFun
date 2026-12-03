package com.aritxonly.bdfun

import com.aritxonly.bdfun.feature.video.application.VideoBrowsingState

internal fun VideoActivity.returnToXiaomiRelatedParent(
    snapshot: VideoBrowsingState,
): Boolean {
    val parent = browsing.xiaomiParent?.get()?.takeUnless { it.isFinishing || it.isDestroyed } ?: return false
    if (browsing.xiaomiChildKey != browsing.stateHolder.state.value.current?.key ||
        parent.browsing.stateHolder.state.value.current?.key != snapshot.current?.key
    ) return false
    browsing.xiaomiParent = null
    parent.browsing.stateHolder.restore(snapshot)
    finishWithoutOneTake()
    return true
}

internal fun VideoActivity.discardXiaomiRelatedParents() {
    var link = browsing.xiaomiParent
    browsing.xiaomiParent = null
    while (link != null) {
        val parent = link.get() ?: break
        if (parent.isDestroyed) break
        link = parent.browsing.xiaomiParent
        parent.browsing.xiaomiParent = null
        if (!parent.isFinishing) parent.finishWithoutOneTake()
    }
}

internal fun VideoActivity.finishBrowsingReplacement() {
    discardXiaomiRelatedParents()
    finishWithoutOneTake()
}
