package com.example.template.player.model

/**
 * 统一错误模型：把双端千差万别的错误码收敛成 UI 可用的三类信息。
 *
 * @param kind 错误归类，决定文案与图标
 * @param message 面向用户的简短说明（不包含原始堆栈与完整 URL）
 * @param retryable 是否值得重试；源不存在（404）这类错误重试也不会成功
 */
data class PlayerError(
    val kind: Kind,
    val message: String,
    val retryable: Boolean = true,
) {
    enum class Kind {
        /** 网络不可达、超时、DNS 失败 */
        Network,

        /** 播放源无效：404、协议不支持、格式无法解析 */
        Source,

        /** 解码失败（编码不支持、硬件解码器异常） */
        Decode,

        /** 兜底 */
        Unknown,
    }

    companion object {
        fun network(message: String = "网络连接异常，请检查网络后重试"): PlayerError =
            PlayerError(Kind.Network, message, retryable = true)

        fun source(message: String = "视频源不可用或格式不支持"): PlayerError =
            PlayerError(Kind.Source, message, retryable = false)

        fun decode(message: String = "视频解码失败，暂无法播放"): PlayerError =
            PlayerError(Kind.Decode, message, retryable = false)

        fun unknown(message: String = "播放出错了，请稍后重试"): PlayerError =
            PlayerError(Kind.Unknown, message, retryable = true)
    }
}
