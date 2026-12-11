package com.example.template.user.domain.usecase

import com.example.template.core.network.auth.AuthToken
import com.example.template.core.network.auth.TokenRefresher
import com.example.template.user.domain.repository.TokenRefreshRepository

/**
 * 执行token刷新的实际接口
 */
class TokenRefreshUseCase(
    val tokenRefreshRepository: TokenRefreshRepository
) : TokenRefresher {

    override suspend fun refresh(refreshToken: String): AuthToken {
        val authToken = tokenRefreshRepository.refreshToken(refreshToken)
        return authToken.data
    }
}