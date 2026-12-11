package com.example.template.domain.network

import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.KSerializer
import kotlinx.serialization.serializer

/**
 * 缓存优先/网络兜底的请求编排端口（domain 侧）。
 *
 *  policy == NO_CACHE
 *    fetcher() → 成功: FromNetwork / 失败: 归类错误 → Error
 *
 *  policy == CACHE_THEN_NETWORK
 *    1. 查缓存 → 命中: emit FromCache（UI 立即展示缓存数据）
 *    2. 同 key 请求进行中 → 跳过（去重）
 *    3. 发起网络请求（实现层透明写缓存）
 *       成功 → FromNetwork；失败 → 有缓存 NetworkErrorWithCache / 无缓存 Error
 *
 * 实现位于 :core（CacheThenNetworkStrategyImpl），由 Koin 注入。
 */
interface CacheThenNetworkStrategy {

    /**
     * @param policy     缓存策略
     * @param cacheKey   缓存 Key（UseCase 根据 API 路径+参数生成）
     * @param ttlSeconds 缓存时长（秒，仅 CACHE_THEN_NETWORK 生效）
     * @param serializer T 的序列化描述符（实现用于缓存解码；接口无法 inline/reified，
     *                   常规调用请用下方 reified 扩展函数）
     * @param fetcher    实际网络请求（正常返回业务对象，不返回 HttpResponse）
     */
    suspend fun <T> execute(
        policy: CachePolicy = CachePolicy.NO_CACHE,
        cacheKey: String = "",
        ttlSeconds: Long = 300,
        serializer: KSerializer<T>,
        fetcher: suspend () -> T
    ): Flow<RequestResult<T>>
}

/**
 * reified 入口：调用点保持 `strategy.execute<T>(...) { fetcher }` 写法，
 * serializer 由调用点经 [serializer] 获取（与 kotlinx.serialization 的
 * reified/serializer 双轨惯例一致）。
 */
suspend inline fun <reified T> CacheThenNetworkStrategy.execute(
    policy: CachePolicy = CachePolicy.NO_CACHE,
    cacheKey: String = "",
    ttlSeconds: Long = 300,
    noinline fetcher: suspend () -> T
): Flow<RequestResult<T>> =
    execute(policy, cacheKey, ttlSeconds, serializer(), fetcher)