package dev.avocado.ai.files

enum class TestFileMode {
    APPEND,
    CREATE,
}

data class TestFileTarget(
    val path: String,
    val mode: TestFileMode,
)

class TestFileResolver {
    fun resolve(sourcePath: String, existingFiles: Set<String>): TestFileTarget {
        val normalizedSource = sourcePath.normalizePath()
        val sourceName = normalizedSource.substringAfterLast("/")
        val testName = "test_$sourceName"
        val existingTest = existingFiles
            .map { it.normalizePath() }
            .firstOrNull { it.endsWith("/$testName") || it == testName }

        if (existingTest != null) {
            return TestFileTarget(existingTest, TestFileMode.APPEND)
        }

        val testsDir = existingFiles
            .map { it.normalizePath() }
            .mapNotNull { path ->
                val index = path.indexOf("/tests/")
                when {
                    path.startsWith("tests/") -> "tests"
                    index >= 0 -> path.substring(0, index + "/tests".length)
                    else -> null
                }
            }
            .firstOrNull()

        if (testsDir != null) {
            return TestFileTarget("$testsDir/$testName", TestFileMode.CREATE)
        }

        val sourceDir = normalizedSource.substringBeforeLast("/", missingDelimiterValue = "")
        val path = if (sourceDir.isBlank()) testName else "$sourceDir/$testName"
        return TestFileTarget(path, TestFileMode.CREATE)
    }

    private fun String.normalizePath(): String = replace('\\', '/').trimStart('/')
}
