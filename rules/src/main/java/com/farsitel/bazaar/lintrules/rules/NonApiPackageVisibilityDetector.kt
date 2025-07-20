package com.farsitel.bazaar.lintrules.rules

import com.android.tools.lint.client.api.JavaEvaluator
import com.android.tools.lint.client.api.UElementHandler
import com.android.tools.lint.detector.api.Category
import com.android.tools.lint.detector.api.Detector
import com.android.tools.lint.detector.api.Implementation
import com.android.tools.lint.detector.api.Issue
import com.android.tools.lint.detector.api.JavaContext
import com.android.tools.lint.detector.api.LintFix
import com.android.tools.lint.detector.api.Scope
import com.android.tools.lint.detector.api.Severity
import com.intellij.psi.PsiModifierListOwner
import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtClass
import org.jetbrains.kotlin.psi.KtModifierListOwner
import org.jetbrains.uast.UClass
import org.jetbrains.uast.UElement
import org.jetbrains.uast.UField
import org.jetbrains.uast.UMethod

/**
 * Detector ensuring classes in non-api packages are internal or private.
 */
class NonApiPackageVisibilityDetector : Detector(), Detector.UastScanner {

    override fun getApplicableUastTypes(): List<Class<out UElement>> {
        return listOf(
            UClass::class.java,
            UMethod::class.java,
        )
    }

    override fun createUastHandler(context: JavaContext): UElementHandler {
        return object : UElementHandler() {
            override fun visitClass(node: UClass) {
                reportIfNeeded(context, node)
            }

            override fun visitMethod(node: UMethod) {
                reportIfNeeded(context, node)
            }
        }
    }

    private fun reportIfNeeded(context: JavaContext, node: UElement) {
        val evaluator = context.evaluator
        val packageName = context.uastFile?.packageName ?: return
        if (packageName.contains("api")) {
            return
        }

        var currentParent: UElement? = node.uastParent
        while (currentParent != null) {
            if (currentParent is UMethod || currentParent is UField) {
                return
            }

            (currentParent as? PsiModifierListOwner)?.let {
                if (isInternal(it, evaluator)) {
                    return
                }
            }
            currentParent = currentParent.uastParent
        }

        if (isInternal(node as PsiModifierListOwner, evaluator).not()) {
            when (node) {
                is UClass -> {
                    context.report(
                        ISSUE,
                        node,
                        context.getNameLocation(node),
                        """Classes in non-api packages must be internal or private.""",
                        createFix(context, node),
                    )
                }
                is UMethod -> {
                    context.report(
                        ISSUE,
                        node,
                        context.getNameLocation(node),
                        """Functions in non-api packages must be internal or private.""",
                        createFix(context, node),
                    )
                }
            }
        }
    }

    private fun isInternal(node: PsiModifierListOwner, evaluator: JavaEvaluator): Boolean {
        return if (node is KtModifierListOwner) {
            evaluator.isInternal(node) ||
                    evaluator.hasModifier(node, KtTokens.PRIVATE_KEYWORD)
        } else {
            evaluator.isPublic(node).not()
        }
    }

    private fun createFix(context: JavaContext, node: UElement): LintFix {
        val isKotlin = node.sourcePsi is KtModifierListOwner
        val publicElement = if (isKotlin) {
            val ktModifiers = (node.sourcePsi as? KtModifierListOwner)?.modifierList
            ktModifiers?.getModifier(KtTokens.PUBLIC_KEYWORD)
        } else {
            node.sourcePsi?.children?.find { it.text == "public" }
        }

        val locElement = publicElement
            ?: (node.sourcePsi as? KtClass)?.getClassOrInterfaceKeyword()
            ?: node.sourcePsi?.firstChild

        return fix()
            .name(
                "Make "
                        + (if (node is UMethod) "function " else "class ")
                        + (if (isKotlin) "internal" else "private")
            )
            .replace()
            .text(if (publicElement != null) "public" else "")
            .with(
                when {
                    isKotlin.not() -> ""
                    publicElement != null -> "internal"
                    else -> "internal "
                }
            )
            .range(context.getLocation(locElement))
            .shortenNames()
            .reformat(true)
            .build()
    }

    companion object {

        @JvmField
        val ISSUE: Issue = Issue.create(
            id = "NonApiPackageVisibility",
            briefDescription = "Non-api package visibility",
            explanation = """
                Classes and top-level functions in packages not containing 'api' in their name must be declared as internal or private.
                Public visibility (explicit or implicit) is not allowed.
                Example: In package com.test.A, class A must be internal or private.
                In package com.test.api.A, class A can be public.
            """.trimIndent(),
            category = Category.CORRECTNESS,
            priority = 7,
            severity = Severity.ERROR,
            implementation = Implementation(
                NonApiPackageVisibilityDetector::class.java,
                Scope.JAVA_FILE_SCOPE,
            )
        )
    }
}