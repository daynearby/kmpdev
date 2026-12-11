package com.example.template.player.model

/**
 * 播放器行为配置，由 DI 提供默认值，页面可覆盖。
 *
 * @param autoPlay 准备完成后是否自动播放
 * @param loop 播放结束后是否循环
 * @param initialSpeed 初始倍速
 */
data class PlayerConfig(
    val autoPlay: Boolean = true,
    val loop: Boolean = false,
    val initialSpeed: Float = 1f,
) {
    companion object {
        val Default = PlayerConfig()

        /** 首版支持的倍速档位，UI 与内核共用，避免两处各写一份 */
        val SpeedOptions: List<Float> = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)

        /** 归一化到最近的合法档位，平台侧传入任意值时兜底 */
        fun normalizeSpeed(speed: Float): Float =
            SpeedOptions.minByOrNull { kotlin.math.abs(it - speed) } ?: 1f
    }
}
