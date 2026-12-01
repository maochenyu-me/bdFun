// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.infra.bili.mapper

import com.aritxonly.bdfun.core.model.video.VideoCardFlags
import org.json.JSONObject

/**
 * 读取视频列表卡片的状态角标字段，对齐 BiliPai `resolveVideoStatusLabels` 的输入。
 *
 * 只读取 B 站真实接口会给的字段（见 infra/bili/src/test/resources/json 样本）：
 * - 付费：`rights.pay` / `rights.arc_pay`
 * - 互动：`rights.is_stein_gate`
 * - 竖屏：`dimension.height > dimension.width`（样本里是 dimension 而非 is_vertical）
 *
 * 字段缺失一律 false，不猜。单独新文件是为了不与上游 mapper 产生合并冲突。
 */
internal fun JSONObject.videoCardFlags(): VideoCardFlags {
    val rights = optJSONObject("rights")
    val paid = rights != null && (rights.optInt("pay", 0) > 0 || rights.optInt("arc_pay", 0) > 0)
    val interactive = rights != null && rights.optInt("is_stein_gate", 0) == 1
    val dimension = optJSONObject("dimension")
    val vertical = dimension != null &&
        dimension.optInt("height", 0) > dimension.optInt("width", 0) &&
        dimension.optInt("width", 0) > 0
    return VideoCardFlags(paid, interactive, vertical)
}
