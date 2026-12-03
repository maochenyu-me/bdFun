package com.aritxonly.bdfun.ui

import com.aritxonly.bdfun.feature.settings.application.danmakuSpeedAt
import com.aritxonly.bdfun.feature.settings.application.danmakuSpeedPosition
import com.aritxonly.bdfun.feature.settings.application.snapDanmakuArea
import org.junit.Assert.assertEquals
import org.junit.Test

class DanmakuAreaSnapTest {
    @Test fun roundsAndClampsToFiveAreaSteps() {
        listOf(-1f to 0f, 0.12f to 0f, 0.13f to 0.25f, 0.5f to 0.5f,
            0.74f to 0.75f, 1.2f to 1f).forEach { (input, expected) ->
            assertEquals(expected, snapDanmakuArea(input), 0f)
        }
    }

    @Test fun speedKeepsNormalAtTheCenterAndRemainsContinuous() {
        listOf(0f to 0.5f, 0.25f to 0.75f, 0.5f to 1f, 0.75f to 1.5f, 1f to 2f,
            0.31f to 0.81f, 0.68f to 1.36f).forEach { (position, speed) ->
            assertEquals(speed, danmakuSpeedAt(position), 0.0001f)
            assertEquals(position, danmakuSpeedPosition(speed), 0.0001f)
        }
    }
}
