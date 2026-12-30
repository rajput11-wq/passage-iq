package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.ApiKeyStore
import com.example.model.PracticeStage
import com.example.ui.PracticeViewModel
import com.example.ui.PracticeViewModelFactory
import com.example.ui.components.ApiKeyDialog
import com.example.ui.screens.PracticeScreen
import com.example.ui.screens.SetupScreen
import com.example.ui.theme.CloseReadTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CloseReadTheme {
                CloseReadApp()
            }
        }
    }
}

@Composable
private fun CloseReadApp() {
    val context = LocalContext.current
    val factory = remember(context) {
        PracticeViewModelFactory(ApiKeyStore(context.applicationContext))
    }
    val viewModel: PracticeViewModel = viewModel(factory = factory)
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    AnimatedContent(
        targetState = uiState.stage,
        transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
        label = "appStageTransition"
    ) { stage ->
        when (stage) {
            PracticeStage.SETUP -> {
                SetupScreen(
                    uiState = uiState,
                    onPassageChanged = viewModel::onPassageChanged,
                    onDifficultySelected = viewModel::onDifficultySelected,
                    onQuestionCountChanged = viewModel::onQuestionCountChanged,
                    onMakeQuestions = viewModel::makeQuestions,
                    onDismissError = viewModel::dismissError,
                    onOpenApiKeyDialog = { viewModel.openApiKeyDialog() }
                )
            }

            PracticeStage.PRACTICE -> {
                PracticeScreen(
                    uiState = uiState,
                    onSelectTab = viewModel::selectTab,
                    onSelectOption = viewModel::selectOption,
                    onCheckAnswers = viewModel::checkAnswers,
                    onTryAgain = viewModel::tryAgain,
                    onNewPassage = viewModel::startNewPassage,
                    onColorSelected = viewModel::selectHighlightColor,
                    onAddHighlight = viewModel::addHighlight,
                    onRemoveHighlightAt = { offset ->
                        viewModel.removeHighlightAt(offset) != null
                    },
                    onUndoRemoveHighlight = viewModel::undoRemoveHighlight,
                    onClearAllHighlights = viewModel::clearAllHighlights,
                    onShowQuoteInPassage = viewModel::showQuoteInPassage,
                    onClearSpotlight = viewModel::clearSpotlightQuote,
                    onOpenApiKeyDialog = { viewModel.openApiKeyDialog() }
                )
            }
        }
    }

    if (uiState.showApiKeyDialog) {
        ApiKeyDialog(
            hasExistingKey = uiState.hasApiKey,
            maskedExistingKey = uiState.maskedApiKey,
            promptMessage = uiState.apiKeyDialogMessage,
            onSave = viewModel::saveApiKey,
            onRemove = viewModel::removeApiKey,
            onDismiss = viewModel::dismissApiKeyDialog
        )
    }
}
