package com.yuanyin.children.profile.data

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RegionRepositoryTest {
    @Test
    fun parsesThreeLevelCatalogAndCachesIt() =
        runTest {
            var providerCalls = 0
            val repository =
                DefaultRegionRepository(
                    jsonProvider = {
                        providerCalls += 1
                        """[{"name":"广东省","sub":[{"name":"深圳市","sub":[{"name":"南山区"}]}]}]"""
                    },
                    dispatcher = UnconfinedTestDispatcher(testScheduler),
                )
            val expected =
                RegionResult.Success(
                    listOf(RegionNode("广东省", listOf(RegionNode("深圳市", listOf(RegionNode("南山区")))))),
                )

            assertEquals(expected, repository.getRegions())
            assertEquals(expected, repository.getRegions())
            assertEquals(1, providerCalls)
        }

    @Test
    fun rejectsMalformedOrIncompleteCatalog() =
        runTest {
            val dispatcher = UnconfinedTestDispatcher(testScheduler)

            assertEquals(
                RegionResult.InvalidData,
                DefaultRegionRepository({ "not-json" }, dispatcher).getRegions(),
            )
            assertEquals(
                RegionResult.InvalidData,
                DefaultRegionRepository({ """[{"name":"广东省","sub":[]}]""" }, dispatcher).getRegions(),
            )
            assertEquals(
                RegionResult.InvalidData,
                DefaultRegionRepository({ error("missing resource") }, dispatcher).getRegions(),
            )
        }
}
