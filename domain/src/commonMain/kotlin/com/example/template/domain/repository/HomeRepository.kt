package com.example.template.domain.repository

import com.example.template.domain.model.Page
import com.example.template.domain.model.ResponseBody
import com.example.template.domain.model.TestModel
import kotlinx.serialization.json.JsonObject

/**
 * 首页 feed 仓库接口（定义于 domain，UseCase 只依赖接口）
 *
 * 实现在 :feature/home（HomeRepositoryImpl 内部委托给 Ktorfit 接口 HomeApiKtorfit），
 * 这样 domain 无需引入 Ktorfit 注解 / 插件。
 */
interface HomeRepository {

    /** 分页拉取 feed（实现负责网络细节；返回 [ResponseBody] 包装） */
    suspend fun getPostList(id: Int, json: JsonObject): ResponseBody<Page<TestModel>>
}