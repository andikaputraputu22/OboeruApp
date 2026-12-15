package com.acs.oboeruapp.features.jlpt.matome.ui

import com.acs.oboeruapp.features.jlpt.matome.domain.MatomeCheckpointCatalog
import com.acs.oboeruapp.features.jlpt.matome.domain.model.MatomeCheckpointSpec
import com.acs.oboeruapp.features.jlpt.matome.domain.model.MatomeMissedItem
import com.acs.oboeruapp.features.jlpt.matome.domain.model.MatomeQuestion
import com.acs.oboeruapp.features.jlpt.matome.domain.model.MatomeResultRecord

data class MatomeSessionUiState(
    val isLoading: Boolean = true,
    val checkpointSpec: MatomeCheckpointSpec? = null,
    val savedBestResult: MatomeResultRecord? = null,
    val questions: List<MatomeQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val selectedOptionId: String? = null,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val missedItems: List<MatomeMissedItem> = emptyList(),
    val isPracticeMissedSession: Boolean = false,
    val isSessionComplete: Boolean = false,
    val isNewBest: Boolean = false,
    val showFurigana: Boolean = true,
) {
    val totalQuestions: Int
        get() = questions.size

    val currentQuestion: MatomeQuestion?
        get() = questions.getOrNull(currentIndex)

    val hasAnsweredCurrent: Boolean
        get() = selectedOptionId != null

    val isLastQuestion: Boolean
        get() = questions.isNotEmpty() && currentIndex >= questions.lastIndex

    val progressFraction: Float
        get() {
            if (questions.isEmpty()) return 0f
            val completed = currentIndex + if (hasAnsweredCurrent) 1 else 0
            return (completed.toFloat() / questions.size.toFloat()).coerceIn(0f, 1f)
        }

    val accuracyPercent: Int
        get() = MatomeCheckpointCatalog.calculatePercent(correctCount, totalQuestions)

    val passThresholdPercent: Int
        get() = checkpointSpec?.passThresholdPercent ?: MatomeCheckpointSpec.DEFAULT_PASS_THRESHOLD_PERCENT

    val passed: Boolean
        get() = totalQuestions > 0 && accuracyPercent >= passThresholdPercent

    val isEmptyCheckpoint: Boolean
        get() = !isLoading && questions.isEmpty()
}
