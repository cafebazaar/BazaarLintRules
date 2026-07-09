package com.farsitel.bazaar.lintrules

import com.android.tools.lint.checks.infrastructure.TestFiles.java
import com.android.tools.lint.checks.infrastructure.TestFiles.kotlin
import com.android.tools.lint.checks.infrastructure.TestLintResult
import com.android.tools.lint.checks.infrastructure.TestLintTask.lint
import com.android.tools.lint.checks.infrastructure.TestMode
import com.farsitel.bazaar.lintrules.rules.PreferNotFunctionDetector
import org.intellij.lang.annotations.Language
import org.junit.Test

class PreferNotFunctionDetectorTest {

    @Test
    fun testBangOperatorError() {
        baseTest(
            """
                package test.pkg

                fun check(flag: Boolean): Boolean {
                    return !flag
                }
            """
        )
            .expect(EXPECTED_BANG_ERROR)
    }

    @Test
    fun testBangInIfConditionError() {
        baseTest(
            """
                package test.pkg

                fun check(flag: Boolean) {
                    if (!flag) {
                        return
                    }
                }
            """
        )
            .expectErrorCount(1)
    }

    @Test
    fun testMultipleBangOperatorsError() {
        baseTest(
            """
                package test.pkg

                fun check(a: Boolean, b: Boolean): Boolean {
                    return !a && !b
                }
            """
        )
            .expectErrorCount(2)
    }

    @Test
    fun testNotFunctionClean() {
        baseTest(
            """
                package test.pkg

                fun check(flag: Boolean): Boolean {
                    return flag.not()
                }
            """
        )
            .expectClean()
    }

    @Test
    fun testNotEqualsClean() {
        baseTest(
            """
                package test.pkg

                fun check(a: Int, b: Int): Boolean {
                    return a != b
                }
            """
        )
            .expectClean()
    }

    @Test
    fun testNotNullAssertClean() {
        baseTest(
            """
                package test.pkg

                fun check(value: String?): String {
                    return value!!
                }
            """
        )
            .expectClean()
    }

    @Test
    fun testJavaBangClean() {
        lint()
            .files(
                java(
                    """
                    package test.pkg;

                    class Test {
                        boolean check(boolean flag) {
                            return !flag;
                        }
                    }
                    """
                ).indented()
            )
            .issues(PreferNotFunctionDetector.ISSUE)
            .skipTestModes(TestMode.SUPPRESSIBLE)
            .run()
            .expectClean()
    }

    private fun baseTest(@Language("kotlin") source: String): TestLintResult {
        return lint()
            .files(kotlin("src/test/pkg/Test.kt", source).indented())
            .issues(PreferNotFunctionDetector.ISSUE)
            .skipTestModes(TestMode.SUPPRESSIBLE)
            .run()
    }

    companion object {
        const val EXPECTED_BANG_ERROR = """
src/test/pkg/Test.kt:4: Error: Do not use !; use not() instead [PreferNotFunction]
    return !flag
           ~~~~~
1 errors, 0 warnings"""
    }
}
