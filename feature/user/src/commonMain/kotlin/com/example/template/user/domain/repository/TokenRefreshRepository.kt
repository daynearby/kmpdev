package com.example.template.user.domain.repository

import com.example.template.core.network.auth.AuthToken
import com.example.template.domain.model.ResponseBody
import de.jensklingenberg.ktorfit.http.Body
import de.jensklingenberg.ktorfit.http.POST

/**
 * token刷新接口
 */
interface TokenRefreshRepository {

    @POST("token/refresh")
    suspend fun refreshToken(@Body refreshToken : String) : ResponseBody<AuthToken>
}