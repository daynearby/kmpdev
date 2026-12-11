package com.example.template.home.data

import com.example.template.domain.model.Page
import com.example.template.domain.model.ResponseBody
import com.example.template.domain.model.TestModel
import com.example.template.domain.repository.HomeRepository
import com.example.template.home.domain.api.HomeApiKtorfit
import kotlinx.serialization.json.JsonObject

/**
 * domain [HomeRepository] 的 feature 实现，委托给 Ktorfit 接口。
 */
class HomeRepositoryImpl(
    private val api: HomeApiKtorfit
) : HomeRepository {

    override suspend fun getPostList(id: Int, json: JsonObject): ResponseBody<Page<TestModel>> =
        api.getPostList(id, json)
}