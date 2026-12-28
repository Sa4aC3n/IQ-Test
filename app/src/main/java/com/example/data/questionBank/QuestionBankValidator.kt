package com.example.data.questionBank

import com.example.data.generator.QuestionEngine
import com.example.domain.model.Question

data class ValidationIssue(
    val questionId: String,
    val reason: String
)

data class QuestionBankValidationReport(
    val validQuestions: List<Question>,
    val rejectedIssues: List<ValidationIssue>,
    val duplicateCount: Int
)

/**
 * Strict Question Bank Validator (Phase 3.8):
 * Enforces unique IDs, non-empty prompts/explanations, 4 distinct non-blank options,
 * valid in-bounds correctIndex, valid age bounds, and exact text deduplication.
 */
object QuestionBankValidator {

    fun validateBatch(
        candidates: List<Question>,
        existingIds: Set<String> = emptySet(),
        existingSignatures: Set<String> = emptySet()
    ): QuestionBankValidationReport {
        val valid = mutableListOf<Question>()
        val issues = mutableListOf<ValidationIssue>()
        val seenIds = existingIds.toMutableSet()
        val seenSigs = existingSignatures.toMutableSet()
        var duplicateCount = 0

        for (q in candidates) {
            val id = q.id.trim()
            if (id.isEmpty()) {
                issues.add(ValidationIssue("(empty)", "معرّف السؤال فارغ"))
                continue
            }
            if (id in seenIds) {
                duplicateCount++
                continue
            }
            val text = q.questionText.trim()
            if (text.isEmpty()) {
                issues.add(ValidationIssue(id, "نص السؤال فارغ"))
                continue
            }
            if (q.options.size != 4) {
                issues.add(ValidationIssue(id, "عدد الخيارات يجب أن يكون 4 (الحالي: ${q.options.size})"))
                continue
            }
            val cleanedOptions = q.options.map { it.trim() }
            if (cleanedOptions.any { it.isEmpty() }) {
                issues.add(ValidationIssue(id, "يوجد خيار فارغ"))
                continue
            }
            if (cleanedOptions.distinct().size != 4) {
                issues.add(ValidationIssue(id, "توجد خيارات مكررة"))
                continue
            }
            if (q.correctIndex !in 0 until 4) {
                issues.add(ValidationIssue(id, "فهرس الإجابة الصحيحة خارج النطاق: ${q.correctIndex}"))
                continue
            }
            if (q.explanation.isBlank()) {
                issues.add(ValidationIssue(id, "شرح الإجابة فارغ"))
                continue
            }
            if (q.minAge > q.maxAge) {
                issues.add(ValidationIssue(id, "نطاق العمر غير صالح (${q.minAge}..${q.maxAge})"))
                continue
            }

            val sig = QuestionEngine.computeQuestionSignature(text)
            if (sig in seenSigs) {
                duplicateCount++
                continue
            }

            seenIds.add(id)
            seenSigs.add(sig)
            valid.add(
                q.copy(
                    id = id,
                    questionText = text,
                    options = cleanedOptions,
                    explanation = q.explanation.trim()
                )
            )
        }

        return QuestionBankValidationReport(
            validQuestions = valid,
            rejectedIssues = issues,
            duplicateCount = duplicateCount
        )
    }
}
