package com.farsitel.bazaar.lintrules.rules

import com.android.tools.lint.client.api.UElementHandler
import com.android.tools.lint.detector.api.Category
import com.android.tools.lint.detector.api.Detector
import com.android.tools.lint.detector.api.Detector.UastScanner
import com.android.tools.lint.detector.api.Implementation
import com.android.tools.lint.detector.api.Issue
import com.android.tools.lint.detector.api.JavaContext
import com.android.tools.lint.detector.api.Scope
import com.android.tools.lint.detector.api.Severity
import com.android.tools.lint.detector.api.isKotlin
import org.jetbrains.uast.UElement
import org.jetbrains.uast.UPrefixExpression
import org.jetbrains.uast.UastPrefixOperator

/**
 * Detector spotting Kotlin logical-not `!` operator; prefer `not()` instead.
 */
class PreferNotFunctionDetector : Detector(), UastScanner {

    override fun getApplicableUastTypes(): List<Class<out UElement?>> {
        return listOf(UPrefixExpression::class.java)
    }

    override fun createUastHandler(context: JavaContext): UElementHandler {
        return object : UElementHandler() {
            override fun visitPrefixExpression(node: UPrefixExpression) {
                if (isKotlin(context.uastFile?.lang).not()) {
                    return
                }
                if ((node.operator == UastPrefixOperator.LOGICAL_NOT).not()) {
                    return
                }
                context.report(
                    ISSUE,
                    node,
                    context.getLocation(node),
                    "Do not use `!`; use `not()` instead"
                )
            }
        }
    }

    companion object {
        @JvmField
        val ISSUE: Issue = Issue.create(
            id = "PreferNotFunction",
            briefDescription = "Prefer not() over !",
            explanation = """
                    Do not use the `!` logical-not operator. Use the `not()` function instead.
                    """,
            category = Category.CORRECTNESS,
            priority = 6,
            severity = Severity.ERROR,
            implementation = Implementation(
                PreferNotFunctionDetector::class.java,
                Scope.JAVA_FILE_SCOPE
            )
        )
    }
}
