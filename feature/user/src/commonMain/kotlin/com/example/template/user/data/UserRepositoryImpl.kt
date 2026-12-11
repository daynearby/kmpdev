package com.example.template.user.data

import com.example.template.core.cache.CacheManager
import com.example.template.domain.model.User
import com.example.template.domain.repository.UserRepository
import com.example.template.user.domain.api.UserApi
import kotlinx.serialization.json.Json

/**
 * [UserRepository] 的 feature 实现。
 *
 * - 远端数据经 [UserApi]（Ktorfit）获取，并解包统一响应体、判断 code；
 * - 本地持久化当前用 [CacheManager]（无 DB 表时兜底），后续可替换为 SQLDelight。
 */
class UserRepositoryImpl(
    private val userApi: UserApi,
    private val cacheManager: CacheManager
) : UserRepository {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    override suspend fun fetchUser(id: String): User {
        val body = userApi.getUser(id)
        if (body.code != 2000) {
            throw RuntimeException("fetchUser failed: code=${body.code} msg=${body.msg}")
        }
        return body.data
    }

    override suspend fun saveUserLocally(user: User) {
        cacheManager.put(KEY_PREFIX + user.id, json.encodeToString(user))
    }

    override suspend fun readUserLocally(id: String): User? {
        val raw = cacheManager.getString(KEY_PREFIX + id)
        if (raw.isBlank()) return null
        return runCatching { json.decodeFromString<User>(raw) }.getOrNull()
    }

    private companion object {
        const val KEY_PREFIX = "local:user:"
    }
}
