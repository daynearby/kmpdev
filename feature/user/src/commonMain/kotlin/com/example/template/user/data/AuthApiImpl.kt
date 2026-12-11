package com.example.template.user.data

import com.example.template.domain.model.LoginRequest
import com.example.template.domain.model.LoginResponse
import com.example.template.domain.model.ResponseBody
import com.example.template.domain.repository.AuthApi
import com.example.template.user.domain.api.AuthApiKtorfit

/**
 * domain [AuthApi] 的 feature 实现，委托给 Ktorfit 接口。
 */
class AuthApiImpl(
    private val api: AuthApiKtorfit
) : AuthApi {

    override suspend fun login(request: LoginRequest): ResponseBody<LoginResponse> =
        api.login(request)
}
