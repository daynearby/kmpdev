package com.example.kmpdev.domain.usecase

import com.example.kmpdev.domain.model.User
import com.example.kmpdev.domain.repository.UserRepository

/**
 * 读取本地已保存的用户（不走网络，不进缓存策略）
 *
 * 未保存过或数据损坏时返回 null。
 */
class ReadUserUseCase(
    private val repository: UserRepository
) {
    suspend operator fun invoke(id: String): User? = repository.readUserLocally(id)
}
