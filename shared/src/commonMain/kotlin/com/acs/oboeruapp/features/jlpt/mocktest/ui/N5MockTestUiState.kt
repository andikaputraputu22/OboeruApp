package com.acs.oboeruapp.features.jlpt.mocktest.ui

import com.acs.oboeruapp.features.jlpt.matome.domain.model.MatomeResultRecord
import com.acs.oboeruapp.features.jlpt.mocktest.domain.model.MockTestMode
import com.acs.oboeruapp.features.jlpt.mocktest.domain.model.MockTestQuestion
import com.acs.oboeruapp.features.jlpt.mocktest.domain.model.MockTestReport
import com.acs.oboeruapp.features.jlpt.mocktest.domain.model.MockTestReviewItem
import com.acs.oboeruapp.features.jlpt.mocktest.domain.model.MockTestSection
import com.acs.oboeruapp.features.jlpt.mocktest.domain.model.N5MockTestSpec

enum class MockTestPhase {
    SETUP,
    SECTION_INTRO,
    IN_PROGRESS,
    REPORT,
}

enum class MockTestReviewFilter(val label: String) {
    ALL("All"),
    MISSED("Missed"),
}

data class N5MockTestUiState(
    val isLoading: Boolean = true,
    val phase: MockTestPhase = MockTestPhase.SETUP,
    val selectedMode: MockTestMode = MockTestMode.TIMED,
    val savedBestResult: MatomeResultRecord? = null,
    val questions: List<MockTestQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val answers: Map<String, String> = emptyMap(),
    val remainingSec: Int = N5MockTestSpec.TIMED_DURATION_SEC,
    val elapsedSec: Int = 0,
    val report: MockTestReport? = null,
    val showFurigana: Boolean = true,
    val isPassageExpanded: Boolean = true,
    val isReviewExpanded: Boolean = false,
    val reviewFilter: MockTestReviewFilter = MockTestReviewFilter.ALL,
) {
    val totalQuestions: Int
        get() = questions.size

    val currentQuestion: MockTestQuestion?
        get() = questions.getOrNull(currentIndex)

    val currentSection: MockTestSection?
        get() = currentQuestion?.section

    val currentSelectedOptionId: String?
        get() = currentQuestion?.let { answers[it.id] }

    val hasSelectedCurrent: Boolean
        get() = currentSelectedOptionId != null

    val answeredCount: Int
        get() = answers.size

    val isLastQuestion: Boolean
        get() = totalQuestions > 0 && currentIndex >= totalQuestions - 1

    val isEmptyExam: Boolean
        get() = !isLoading && phase != MockTestPhase.SETUP && questions.isEmpty()

    val isLowTime: Boolean
        get() = selectedMode == MockTestMode.TIMED &&
            remainingSec <= N5MockTestSpec.LOW_TIME_WARNING_SEC

    val progressFraction: Float
        get() {
            if (totalQuestions <= 0) return 0f
            val step = currentIndex + if (hasSelectedCurrent) 1 else 0
            return (step.toFloat() / totalQuestions.toFloat()).coerceIn(0f, 1f)
        }

    val currentSectionQuestionCount: Int
        get() {
            val section = currentSection ?: return 0
            return questions.count { it.section == section }
        }

    val currentSectionRangeLabel: String
        get() {
            val section = currentSection ?: return ""
            val firstIdx = questions.indexOfFirst { it.section == section }
            val lastIdx = questions.indexOfLast { it.section == section }
            if (firstIdx < 0 || lastIdx < 0) return ""
            return "Questions ${firstIdx + 1}–${lastIdx + 1}"
        }

    val filteredReviewItems: List<MockTestReviewItem>
        get() {
            val items = report?.reviewItems.orEmpty()
            return when (reviewFilter) {
                MockTestReviewFilter.ALL -> items
                MockTestReviewFilter.MISSED -> items.filter { !it.isCorrect }
            }
        }
}
