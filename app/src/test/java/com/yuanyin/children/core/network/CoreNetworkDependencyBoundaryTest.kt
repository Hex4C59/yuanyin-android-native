package com.yuanyin.children.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CoreNetworkDependencyBoundaryTest {
    @Test
    fun coreNetworkMainSourcesDoNotReferenceFeaturePackages() {
        val sourceDir = coreNetworkSourceDir()
        val sources = sourceDir.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
        assertTrue("Expected Kotlin sources under ${sourceDir.path}", sources.isNotEmpty())

        val violations =
            sources.flatMap { file ->
                file.readLines().mapIndexedNotNull { index, line ->
                    FEATURE_REFERENCE.find(line)?.let { match ->
                        "${file.relativeTo(sourceDir).path}:${index + 1}: ${match.value}"
                    }
                }
            }

        assertEquals(
            "core.network must not reference feature packages; create feature APIs in the composition root",
            emptyList<String>(),
            violations,
        )
    }

    private fun coreNetworkSourceDir(): File =
        listOf(
            File("src/main/java/com/yuanyin/children/core/network"),
            File("app/src/main/java/com/yuanyin/children/core/network"),
        ).firstOrNull(File::isDirectory)
            ?: error("Cannot locate core/network sources from ${File("").absolutePath}")

    private companion object {
        val FEATURE_REFERENCE =
            Regex(
                """com\.yuanyin\.children\.(auth|course|evaluation|history|news|profile|rehab|settings|training|ui)\b""",
            )
    }
}
