package com.aritxonly.bdfun

import android.content.Intent
import android.os.Binder
import android.os.Bundle
import com.aritxonly.bdfun.feature.video.application.VideoBrowsingState

internal class VideoBrowsingHandoff private constructor(
    private var snapshot: VideoBrowsingState?,
) : Binder() {
    companion object {
        private const val EXTRA_HANDOFF = "com.aritxonly.bdfun.BROWSING_HANDOFF"
        private const val STATE = "state"

        fun attach(intent: Intent, snapshot: VideoBrowsingState) {
            intent.putExtra(EXTRA_HANDOFF, Bundle().apply { putBinder(STATE, VideoBrowsingHandoff(snapshot)) })
        }

        fun consume(intent: Intent): VideoBrowsingState? {
            val handoff = intent.getBundleExtra(EXTRA_HANDOFF)?.getBinder(STATE) as? VideoBrowsingHandoff
                ?: return null
            intent.removeExtra(EXTRA_HANDOFF)
            return handoff.snapshot.also { handoff.snapshot = null }
        }
    }
}
