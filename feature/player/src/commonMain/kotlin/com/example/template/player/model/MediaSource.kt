package com.example.template.player.model

/**
 * 播放源描述，屏蔽网络/本地差异。
 *
 * @param url 网络 http(s) 地址或本地 file 路径
 * @param title 控制层标题
 * @param mimeType 可选，部分容器（如 HLS）显式声明可减少探测耗时
 * @param isLocal 本地文件标记，平台侧据此决定是否走本地数据源
 */
data class MediaSource(
    val url: String,
    val title: String = "",
    val mimeType: String? = null,
    val isLocal: Boolean = false,
) {
    companion object {
        /**
         * 首版演示源（W3C 官方示例，https 以满足 iOS ATS）。
         * 后续接入真实业务时由上层传入自己的 [MediaSource]。
         */
        val Demo = MediaSource(
            url = "https://media.w3.org/2010/05/sintel/trailer.mp4",
            title = "Sintel Trailer",
            mimeType = "video/mp4",
        )
    }
}
