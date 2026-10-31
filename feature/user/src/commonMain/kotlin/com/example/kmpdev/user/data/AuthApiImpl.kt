package com.example.kmpdev.user.data

import com.example.kmpdev.domain.model.LoginRequest
import com.example.kmpdev.domain.model.LoginResponse
import com.example.kmpdev.domain.model.ResponseBody
import com.example.kmpdev.domain.repository.AuthApi
import com.example.kmpdev.user.domain.api.AuthApiKtorfit

/**
 * domain [AuthApi] 的 feature 实现，委托给 Ktorfit 接口。
 */
class AuthApiImpl(
    private val api: AuthApiKtorfit
) : AuthApi {

    override suspend fun login(request: LoginRequest): ResponseBody<LoginResponse> =
        api.login(request)
}
