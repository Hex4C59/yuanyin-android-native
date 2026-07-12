package com.yuanyin.children.profile.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class RegionNode(
    val name: String,
    val sub: List<RegionNode> = emptyList(),
)

sealed interface RegionResult {
    data class Success(
        val provinces: List<RegionNode>,
    ) : RegionResult

    data object InvalidData : RegionResult
}

interface RegionRepository {
    suspend fun getRegions(): RegionResult
}

class DefaultRegionRepository(
    private val jsonProvider: () -> String,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val json: Json = Json { ignoreUnknownKeys = true },
) : RegionRepository {
    @Volatile
    private var cached: RegionResult? = null

    override suspend fun getRegions(): RegionResult =
        cached ?: withContext(dispatcher) {
            cached
                ?: runCatching { parseRegions(jsonProvider()) }
                    .getOrDefault(RegionResult.InvalidData)
                    .also { cached = it }
        }

    private fun parseRegions(rawJson: String): RegionResult =
        runCatching { json.decodeFromString<List<RegionNode>>(rawJson) }
            .mapCatching { provinces ->
                require(provinces.isNotEmpty())
                require(
                    provinces.all { province ->
                        province.name.isNotBlank() &&
                            province.sub.isNotEmpty() &&
                            province.sub.all { city ->
                                city.name.isNotBlank() && city.sub.isNotEmpty() && city.sub.all { it.name.isNotBlank() }
                            }
                    },
                )
                RegionResult.Success(provinces)
            }.getOrDefault(RegionResult.InvalidData)
}
