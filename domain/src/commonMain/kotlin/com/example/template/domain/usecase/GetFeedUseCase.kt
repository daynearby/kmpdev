package com.example.template.domain.usecase

import com.example.template.domain.network.CachePolicy
import com.example.template.domain.network.CacheThenNetworkStrategy
import com.example.template.domain.network.RequestResult
import com.example.template.domain.network.execute
import com.example.template.domain.model.Page
import com.example.template.domain.model.ResponseBody
import com.example.template.domain.model.TestModel
import com.example.template.domain.repository.HomeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class GetFeedUseCase(val strategy: CacheThenNetworkStrategy, val homeRepository: HomeRepository) {

    suspend operator fun invoke(id: Int = 1, current: Int = 1): Flow<Page<TestModel>> {


        val jsonObject = buildJsonObject {
            put("id", 1)
            put("size", 20)
        }
        val requestResult: Flow<RequestResult<ResponseBody<Page<TestModel>>>> =
            strategy.execute(
                if (current == 1) CachePolicy.CACHE_THEN_NETWORK else CachePolicy.NO_CACHE,
                "feed:page:id$id"
            ) {
                homeRepository.getPostList(id, jsonObject)
            }

        return requestResult.map { result ->
            when (result) {
                is RequestResult.FromCache<ResponseBody<Page<TestModel>>> -> result.data.data
                is RequestResult.FromNetwork<ResponseBody<Page<TestModel>>> -> result.data.data
                is RequestResult.NetworkErrorWithCache -> Page<TestModel>()
                is RequestResult.Error -> {
                    Page<TestModel>()
                }
            }
        }
    }

}