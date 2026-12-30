package com.example.model

enum class Difficulty(
    val apiLabel: String,
    val displayLabel: String,
    val subtitle: String
) {
    EASY(
        apiLabel = "Easy (Class 9)",
        displayLabel = "Easy",
        subtitle = "Class 9 · Direct answers & simple English"
    ),
    MEDIUM(
        apiLabel = "Medium",
        displayLabel = "Medium",
        subtitle = "Some inference · Plausible wrong options"
    ),
    HARD(
        apiLabel = "Hard (Competitive Exam)",
        displayLabel = "Hard",
        subtitle = "Competitive exam · Subtle distinctions"
    )
}

enum class HighlightColor(val label: String) {
    YELLOW("Yellow"),
    GREEN("Green"),
    PINK("Pink")
}

data class HighlightSpan(
    val start: Int,
    val end: Int,
    val color: HighlightColor
) {
    init {
        require(start >= 0 && end >= start) { "Invalid highlight range: $start..$end" }
    }
}

data class ComprehensionQuestion(
    val id: Int,
    val category: String,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val supportingQuote: String
)

enum class PracticeStage {
    SETUP,
    PRACTICE
}

enum class PracticeTab {
    PASSAGE,
    QUESTIONS
}

sealed interface GenerationUiState {
    data object Idle : GenerationUiState
    data class Loading(val statusIndex: Int = 0) : GenerationUiState
    data class Error(val message: String) : GenerationUiState
}

data class PracticeUiState(
    val stage: PracticeStage = PracticeStage.SETUP,
    val activeTab: PracticeTab = PracticeTab.PASSAGE,
    val passageDraft: String = "",
    val passage: String = "",
    val difficulty: Difficulty = Difficulty.MEDIUM,
    val questionCount: Int = 6,
    val generationState: GenerationUiState = GenerationUiState.Idle,
    val questions: List<ComprehensionQuestion> = emptyList(),
    val selectedAnswers: Map<Int, Int> = emptyMap(),
    val isChecked: Boolean = false,
    val activeHighlightColor: HighlightColor = HighlightColor.YELLOW,
    val highlights: List<HighlightSpan> = emptyList(),
    val lastRemovedHighlight: HighlightSpan? = null,
    val spotlightQuote: String? = null,
    val hasApiKey: Boolean = false,
    val maskedApiKey: String = "",
    val showApiKeyDialog: Boolean = false,
    val apiKeyDialogMessage: String? = null
) {
    val wordCount: Int
        get() = passageDraft.trim()
            .split(Regex("\\s+"))
            .count { it.isNotBlank() }

    val readTimeMinutes: Int
        get() = ((wordCount + 199) / 200).coerceAtLeast(1)

    val canGenerate: Boolean
        get() = wordCount >= MIN_PASSAGE_WORDS && generationState !is GenerationUiState.Loading

    val answeredCount: Int
        get() = selectedAnswers.size

    val score: Int
        get() = questions.count { q -> selectedAnswers[q.id] == q.correctIndex }

    companion object {
        const val MIN_PASSAGE_WORDS = 40
        const val MIN_QUESTIONS = 5
        const val MAX_QUESTIONS = 10
    }
}

/**
 * Merges a new highlight range cleanly with existing highlights:
 * - Removes or trims any existing spans overlapping the new range.
 * - Inserts the new span and keeps the list sorted by start offset.
 */
fun addOrReplaceHighlight(
    existing: List<HighlightSpan>,
    newSpan: HighlightSpan
): List<HighlightSpan> {
    if (newSpan.end <= newSpan.start) return existing
    val result = mutableListOf<HighlightSpan>()
    for (span in existing) {
        if (span.end <= newSpan.start || span.start >= newSpan.end) {
            result.add(span)
        } else {
            if (span.start < newSpan.start) {
                result.add(span.copy(end = newSpan.start))
            }
            if (span.end > newSpan.end) {
                result.add(span.copy(start = newSpan.end))
            }
        }
    }
    result.add(newSpan)
    return result.sortedBy { it.start }
}
