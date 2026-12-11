package com.example.template.home.domain.api

import com.example.template.domain.model.Page
import com.example.template.domain.model.ResponseBody
import com.example.template.domain.model.TestModel
import de.jensklingenberg.ktorfit.http.Body
import de.jensklingenberg.ktorfit.http.POST
import de.jensklingenberg.ktorfit.http.Path
import kotlinx.serialization.json.JsonObject

/**
 * 首页 feed 接口（Ktorfit，实现由 KSP 生成 createHomeApiKtorfit()）
 *
 * 仅用于 :feature/home 内部；对外暴露的是 domain 的普通接口
 * [com.example.template.domain.repository.HomeRepository]。
 */
interface HomeApiKtorfit {

    @POST("/app/page/{Id}")
    suspend fun getPostList(
        @Path("Id") id: Int,
        @Body json: JsonObject
    ): ResponseBody<Page<TestModel>>
}