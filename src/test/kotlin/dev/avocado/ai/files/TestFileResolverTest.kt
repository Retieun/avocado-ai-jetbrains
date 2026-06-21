package dev.avocado.ai.files

import org.junit.Assert.assertEquals
import org.junit.Test

class TestFileResolverTest {
    private val resolver = TestFileResolver()

    @Test
    fun `chooses existing tests file when present`() {
        val target = resolver.resolve(
            sourcePath = "src/package/math_utils.py",
            existingFiles = setOf("tests/test_math_utils.py", "src/package/math_utils.py")
        )

        assertEquals("tests/test_math_utils.py", target.path)
        assertEquals(TestFileMode.APPEND, target.mode)
    }

    @Test
    fun `creates in nearby tests directory when no matching file exists`() {
        val target = resolver.resolve(
            sourcePath = "src/package/math_utils.py",
            existingFiles = setOf("tests/test_other.py", "src/package/math_utils.py")
        )

        assertEquals("tests/test_math_utils.py", target.path)
        assertEquals(TestFileMode.CREATE, target.mode)
    }

    @Test
    fun `creates next to source when no tests directory exists`() {
        val target = resolver.resolve(
            sourcePath = "src/package/math_utils.py",
            existingFiles = setOf("src/package/math_utils.py")
        )

        assertEquals("src/package/test_math_utils.py", target.path)
        assertEquals(TestFileMode.CREATE, target.mode)
    }
}
