// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.di

import com.aritxonly.bdfun.feature.login.application.QrLoginStateHolder
import com.aritxonly.bdfun.infra.bili.BiliQrLoginRepository

/**
 * 扫码登录容器的装配。
 *
 * 与 AppContainerWatchStats 同理：AppContainer 本体贴着 400 行尺寸门槛，
 * 扩展函数对调用点透明，上游合并时冲突面也只有这一个新文件。
 */
internal fun AppContainer.createQrLogin() = QrLoginStateHolder(
    BiliQrLoginRepository(api::qrGenerate, api::qrPoll),
)
