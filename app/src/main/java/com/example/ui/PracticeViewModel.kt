package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.ApiKeyStore
import com.example.ai.InvalidApiKeyException
import com.example.ai.QuestionGeneratorRepository
import com.example.model.Difficulty
import com.example.model.GenerationUiState
import com.example.model.HighlightColor
import com.example.model.HighlightSpan
import com.example.model.PracticeStage
import com.example.model.PracticeTab
import com.example.model.PracticeUiState
import com.example.model.addOrReplaceHighlight
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "PracticeViewModel"

class PracticeViewModel(
    private val apiKeyStore: ApiKeyStore,
    private val repository: QuestionGeneratorRepository = QuestionGeneratorRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        PracticeUiState(
            hasApiKey = apiKeyStore.hasKey(),
            maskedApiKey = apiKeyStore.maskedPreview()
        )
    )
    val uiState: StateFlow<PracticeUiState> = _uiState.asStateFlow()

    private var statusTickerJob: Job? = null
    private var generationJob: Job? = null

    fun onPassageChanged(text: String) {
        _uiState.update { state ->
            state.copy(
                passageDraft = text,
                generationState = if (state.generationState is GenerationUiState.Error) {
                    GenerationUiState.Idle
                } else {
                    state.generationState
                }
            )
        }
    }

    fun onDifficultySelected(difficulty: Difficulty) {
        _uiState.update { it.copy(difficulty = difficulty) }
    }

    fun onQuestionCountChanged(count: Int) {
        val clamped = count.coerceIn(PracticeUiState.MIN_QUESTIONS, PracticeUiState.MAX_QUESTIONS)
        _uiState.update { it.copy(questionCount = clamped) }
    }

    fun dismissError() {
        _uiState.update {
            if (it.generationState is GenerationUiState.Error) {
                it.copy(generationState = GenerationUiState.Idle)
            } else {
                it
            }
        }
    }

    fun openApiKeyDialog(message: String? = null) {
        _uiState.update {
            it.copy(
                showApiKeyDialog = true,
                apiKeyDialogMessage = message
            )
        }
    }

    fun dismissApiKeyDialog() {
        _uiState.update {
            it.copy(
                showApiKeyDialog = false,
                apiKeyDialogMessage = null
            )
        }
    }

    fun saveApiKey(key: String) {
        val cleaned = key.trim()
        if (cleaned.isEmpty()) return
        apiKeyStore.saveKey(cleaned)
        _uiState.update {
            it.copy(
                hasApiKey = true,
                maskedApiKey = apiKeyStore.maskedPreview(),
                showApiKeyDialog = false,
                apiKeyDialogMessage = null,
                generationState = if (it.generationState is GenerationUiState.Error) {
                    GenerationUiState.Idle
                } else {
                    it.generationState
                }
            )
        }
    }

    fun removeApiKey() {
        apiKeyStore.clearKey()
        _uiState.update {
            it.copy(
                hasApiKey = false,
                maskedApiKey = "",
                showApiKeyDialog = false,
                apiKeyDialogMessage = null
            )
        }
    }

    fun makeQuestions() {
        val snapshot = _uiState.value
        val trimmed = snapshot.passageDraft.trim()
        if (snapshot.wordCount < PracticeUiState.MIN_PASSAGE_WORDS) {
            return
        }

        val apiKey = apiKeyStore.loadKey()
        if (apiKey.isEmpty()) {
            openApiKeyDialog("Enter your own free Gemini API key to generate questions.")
            return
        }

        generationJob?.cancel()
        statusTickerJob?.cancel()

        _uiState.update {
            it.copy(generationState = GenerationUiState.Loading(statusIndex = 0))
        }

        statusTickerJob = viewModelScope.launch {
            delay(2_200L)
            _uiState.update { state ->
                if (state.generationState is GenerationUiState.Loading) {
                    state.copy(generationState = GenerationUiState.Loading(statusIndex = 1))
                } else {
                    state
                }
            }
            delay(3_200L)
            _uiState.update { state ->
                if (state.generationState is GenerationUiState.Loading) {
                    state.copy(generationState = GenerationUiState.Loading(statusIndex = 2))
                } else {
                    state
                }
            }
        }

        generationJob = viewModelScope.launch {
            try {
                val questions = repository.generateQuestions(
                    apiKey = apiKey,
                    passage = trimmed,
                    difficulty = snapshot.difficulty,
                    questionCount = snapshot.questionCount,
                    onStatusUpdate = {
                        _uiState.update { state ->
                            if (state.generationState is GenerationUiState.Loading) {
                                state.copy(generationState = GenerationUiState.Loading(statusIndex = 2))
                            } else {
                                state
                            }
                        }
                    }
                )
                statusTickerJob?.cancel()
                _uiState.update {
                    it.copy(
                        stage = PracticeStage.PRACTICE,
                        activeTab = PracticeTab.PASSAGE,
                        passage = trimmed,
                        questions = questions,
                        selectedAnswers = emptyMap(),
                        isChecked = false,
                        highlights = emptyList(),
                        lastRemovedHighlight = null,
                        spotlightQuote = null,
                        generationState = GenerationUiState.Idle
                    )
                }
            } catch (e: InvalidApiKeyException) {
                statusTickerJob?.cancel()
                Log.w(TAG, "API key rejected by Gemini API")
                _uiState.update {
                    it.copy(
                        generationState = GenerationUiState.Error(
                            e.message ?: "Your Gemini API key was rejected."
                        ),
                        showApiKeyDialog = true,
                        apiKeyDialogMessage = e.message
                    )
                }
            } catch (e: TimeoutCancellationException) {
                statusTickerJob?.cancel()
                Log.e(TAG, "Question generation timed out", e)
                _uiState.update {
                    it.copy(
                        generationState = GenerationUiState.Error(
                            "Generation timed out. Please try again with a shorter passage or fewer questions."
                        )
                    )
                }
            } catch (e: CancellationException) {
                statusTickerJob?.cancel()
                throw e
            } catch (e: Exception) {
                statusTickerJob?.cancel()
                Log.e(TAG, "Question generation failed", e)
                _uiState.update {
                    it.copy(
                        generationState = GenerationUiState.Error(
                            e.localizedMessage
                                ?: "Could not generate questions right now. Please try again."
                        )
                    )
                }
            }
        }
    }

    fun selectTab(tab: PracticeTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun selectOption(questionId: Int, optionIndex: Int) {
        _uiState.update { state ->
            if (state.isChecked) return@update state
            state.copy(selectedAnswers = state.selectedAnswers + (questionId to optionIndex))
        }
    }

    fun checkAnswers() {
        _uiState.update { state ->
            if (state.questions.isEmpty()) return@update state
            state.copy(
                isChecked = true,
                activeTab = PracticeTab.QUESTIONS
            )
        }
    }

    fun tryAgain() {
        _uiState.update { state ->
            state.copy(
                selectedAnswers = emptyMap(),
                isChecked = false,
                spotlightQuote = null
            )
        }
    }

    fun startNewPassage() {
        generationJob?.cancel()
        statusTickerJob?.cancel()
        _uiState.update { state ->
            state.copy(
                stage = PracticeStage.SETUP,
                activeTab = PracticeTab.PASSAGE,
                passage = "",
                questions = emptyList(),
                selectedAnswers = emptyMap(),
                isChecked = false,
                highlights = emptyList(),
                lastRemovedHighlight = null,
                spotlightQuote = null,
                generationState = GenerationUiState.Idle
            )
        }
    }

    fun selectHighlightColor(color: HighlightColor) {
        _uiState.update { it.copy(activeHighlightColor = color) }
    }

    fun addHighlight(start: Int, end: Int): Boolean {
        val state = _uiState.value
        val maxLen = state.passage.length
        val safeStart = start.coerceIn(0, maxLen)
        val safeEnd = end.coerceIn(0, maxLen)
        if (safeEnd <= safeStart) return false

        val newSpan = HighlightSpan(
            start = safeStart,
            end = safeEnd,
            color = state.activeHighlightColor
        )
        _uiState.update {
            it.copy(
                highlights = addOrReplaceHighlight(it.highlights, newSpan),
                spotlightQuote = null
            )
        }
        return true
    }

    fun removeHighlightAt(offset: Int): HighlightSpan? {
        val target = _uiState.value.highlights.firstOrNull { offset in it.start until it.end }
            ?: return null
        _uiState.update { state ->
            state.copy(
                highlights = state.highlights.filterNot { it == target },
                lastRemovedHighlight = target
            )
        }
        return target
    }

    fun undoRemoveHighlight() {
        val removed = _uiState.value.lastRemovedHighlight ?: return
        _uiState.update { state ->
            state.copy(
                highlights = addOrReplaceHighlight(state.highlights, removed),
                lastRemovedHighlight = null
            )
        }
    }

    fun clearAllHighlights() {
        _uiState.update {
            it.copy(highlights = emptyList(), lastRemovedHighlight = null)
        }
    }

    fun showQuoteInPassage(quote: String) {
        if (quote.isBlank()) return
        _uiState.update {
            it.copy(
                activeTab = PracticeTab.PASSAGE,
                spotlightQuote = quote
            )
        }
    }

    fun clearSpotlightQuote() {
        _uiState.update { it.copy(spotlightQuote = null) }
    }

    override fun onCleared() {
        statusTickerJob?.cancel()
        generationJob?.cancel()
        super.onCleared()
    }
}

class PracticeViewModelFactory(
    private val apiKeyStore: ApiKeyStore
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(PracticeViewModel::class.java)) {
            return PracticeViewModel(apiKeyStore = apiKeyStore) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
