package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ComprehensionQuestion
import com.example.model.HighlightColor
import com.example.model.PracticeTab
import com.example.model.PracticeUiState
import com.example.ui.components.HighlightablePassagePane
import com.example.ui.theme.LiterataFontFamily
import com.example.ui.theme.LocalReaderPalette
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PracticeScreen(
    uiState: PracticeUiState,
    onSelectTab: (PracticeTab) -> Unit,
    onSelectOption: (Int, Int) -> Unit,
    onCheckAnswers: () -> Unit,
    onTryAgain: () -> Unit,
    onNewPassage: () -> Unit,
    onColorSelected: (HighlightColor) -> Unit,
    onAddHighlight: (Int, Int) -> Unit,
    onRemoveHighlightAt: (Int) -> Boolean,
    onUndoRemoveHighlight: () -> Unit,
    onClearAllHighlights: () -> Unit,
    onShowQuoteInPassage: (String) -> Unit,
    onClearSpotlight: () -> Unit,
    onOpenApiKeyDialog: () -> Unit
) {
    BackHandler(onBack = onNewPassage)

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val highlightRemovedLabel = stringResource(R.string.highlight_removed)
    val undoLabel = stringResource(R.string.action_undo)
    val highlightsClearedLabel = stringResource(R.string.highlights_cleared)

    val handleRemoveHighlight: (Int) -> Unit = { offset ->
        if (onRemoveHighlightAt(offset)) {
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                val res = snackbarHostState.showSnackbar(
                    message = highlightRemovedLabel,
                    actionLabel = undoLabel,
                    duration = SnackbarDuration.Short
                )
                if (res == SnackbarResult.ActionPerformed) {
                    onUndoRemoveHighlight()
                }
            }
        }
    }

    val handleClearAll: () -> Unit = {
        onClearAllHighlights()
        scope.launch {
            snackbarHostState.showSnackbar(
                message = highlightsClearedLabel,
                duration = SnackbarDuration.Short
            )
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.statusBars,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onNewPassage,
                        modifier = Modifier.testTag("back_to_setup_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_new_passage)
                        )
                    }
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(99.dp)
                        ) {
                            Text(
                                text = uiState.difficulty.displayLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenApiKeyDialog,
                        modifier = Modifier.testTag("practice_api_key_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Key,
                            contentDescription = stringResource(R.string.api_key_button_desc),
                            tint = if (uiState.hasApiKey) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    TextButton(
                        onClick = onNewPassage,
                        modifier = Modifier.testTag("new_passage_topbar_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.action_new_passage),
                            maxLines = 1
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isWideScreen = maxWidth >= 740.dp

            if (isWideScreen) {
                // Canonical two-pane layout on tablets/foldables/landscape
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    HighlightablePassagePane(
                        passage = uiState.passage,
                        highlights = uiState.highlights,
                        activeColor = uiState.activeHighlightColor,
                        spotlightQuote = uiState.spotlightQuote,
                        onColorSelected = onColorSelected,
                        onAddHighlight = onAddHighlight,
                        onRemoveHighlightAt = handleRemoveHighlight,
                        onClearAllHighlights = handleClearAll,
                        onClearSpotlight = onClearSpotlight,
                        modifier = Modifier
                            .weight(0.48f)
                            .fillMaxHeight()
                    )

                    QuestionsPane(
                        uiState = uiState,
                        showJumpToPassage = false,
                        onSelectOption = onSelectOption,
                        onCheckAnswers = onCheckAnswers,
                        onTryAgain = onTryAgain,
                        onNewPassage = onNewPassage,
                        onShowQuoteInPassage = onShowQuoteInPassage,
                        modifier = Modifier
                            .weight(0.52f)
                            .fillMaxHeight()
                    )
                }
            } else {
                // Compact phone layout: sleek segmented tabs for effortless reading & answering
                Column(modifier = Modifier.fillMaxSize()) {
                    PracticeTabSwitcher(
                        activeTab = uiState.activeTab,
                        answeredCount = uiState.answeredCount,
                        totalQuestions = uiState.questions.size,
                        isChecked = uiState.isChecked,
                        score = uiState.score,
                        onSelectTab = onSelectTab,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )

                    AnimatedContent(
                        targetState = uiState.activeTab,
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                        label = "practiceTabTransition",
                        modifier = Modifier.weight(1f)
                    ) { tab ->
                        when (tab) {
                            PracticeTab.PASSAGE -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .navigationBarsPadding()
                                        .padding(horizontal = 16.dp)
                                        .padding(top = 8.dp, bottom = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    HighlightablePassagePane(
                                        passage = uiState.passage,
                                        highlights = uiState.highlights,
                                        activeColor = uiState.activeHighlightColor,
                                        spotlightQuote = uiState.spotlightQuote,
                                        onColorSelected = onColorSelected,
                                        onAddHighlight = onAddHighlight,
                                        onRemoveHighlightAt = handleRemoveHighlight,
                                        onClearAllHighlights = handleClearAll,
                                        onClearSpotlight = onClearSpotlight,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                    )

                                    OutlinedButton(
                                        onClick = { onSelectTab(PracticeTab.QUESTIONS) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("go_to_questions_button"),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Quiz,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = if (uiState.isChecked) {
                                                "${stringResource(R.string.action_view_questions)} (${uiState.score}/${uiState.questions.size})"
                                            } else {
                                                "${stringResource(R.string.action_view_questions)} (${uiState.answeredCount}/${uiState.questions.size})"
                                            }
                                        )
                                    }
                                }
                            }

                            PracticeTab.QUESTIONS -> {
                                QuestionsPane(
                                    uiState = uiState,
                                    showJumpToPassage = true,
                                    onSelectOption = onSelectOption,
                                    onCheckAnswers = onCheckAnswers,
                                    onTryAgain = onTryAgain,
                                    onNewPassage = onNewPassage,
                                    onShowQuoteInPassage = onShowQuoteInPassage,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .navigationBarsPadding()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PracticeTabSwitcher(
    activeTab: PracticeTab,
    answeredCount: Int,
    totalQuestions: Int,
    isChecked: Boolean,
    score: Int,
    onSelectTab: (PracticeTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            TabPillButton(
                label = stringResource(R.string.action_view_passage),
                icon = Icons.AutoMirrored.Rounded.MenuBook,
                selected = activeTab == PracticeTab.PASSAGE,
                badge = null,
                onClick = { onSelectTab(PracticeTab.PASSAGE) },
                testTag = "tab_passage",
                modifier = Modifier.weight(1f)
            )
            TabPillButton(
                label = stringResource(R.string.action_view_questions),
                icon = Icons.Outlined.Quiz,
                selected = activeTab == PracticeTab.QUESTIONS,
                badge = if (isChecked) "$score/$totalQuestions" else "$answeredCount/$totalQuestions",
                onClick = { onSelectTab(PracticeTab.QUESTIONS) },
                testTag = "tab_questions",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun TabPillButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    badge: String?,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Tab, onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        shadowElevation = if (selected) 1.dp else 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (badge != null) {
                Spacer(Modifier.width(6.dp))
                Surface(
                    color = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    shape = RoundedCornerShape(99.dp)
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuestionsPane(
    uiState: PracticeUiState,
    showJumpToPassage: Boolean,
    onSelectOption: (Int, Int) -> Unit,
    onCheckAnswers: () -> Unit,
    onTryAgain: () -> Unit,
    onNewPassage: () -> Unit,
    onShowQuoteInPassage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    // Scroll to the top score summary automatically when user grades their answers.
    LaunchedEffect(uiState.isChecked) {
        if (uiState.isChecked) {
            listState.animateScrollToItem(0)
        }
    }

    Column(modifier = modifier) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(
                start = if (showJumpToPassage) 16.dp else 0.dp,
                end = if (showJumpToPassage) 16.dp else 0.dp,
                top = 10.dp,
                bottom = 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (uiState.isChecked) {
                item(key = "score_summary") {
                    ScoreSummaryCard(
                        score = uiState.score,
                        questions = uiState.questions,
                        selectedAnswers = uiState.selectedAnswers,
                        onTryAgain = onTryAgain,
                        onNewPassage = onNewPassage
                    )
                }
            }

            itemsIndexed(
                items = uiState.questions,
                key = { _, q -> q.id }
            ) { index, question ->
                QuestionCard(
                    number = index + 1,
                    question = question,
                    selectedOptionIndex = uiState.selectedAnswers[question.id],
                    isChecked = uiState.isChecked,
                    onSelectOption = { optIndex -> onSelectOption(question.id, optIndex) },
                    onShowQuoteInPassage = { onShowQuoteInPassage(question.supportingQuote) }
                )
            }
        }

        AnimatedVisibility(
            visible = !uiState.isChecked,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut()
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
                shadowElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = onCheckAnswers,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("check_answers_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FactCheck,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.action_check_answers),
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(
                                R.string.answered_progress_format,
                                uiState.answeredCount,
                                uiState.questions.size
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = stringResource(R.string.check_answers_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScoreSummaryCard(
    score: Int,
    questions: List<ComprehensionQuestion>,
    selectedAnswers: Map<Int, Int>,
    onTryAgain: () -> Unit,
    onNewPassage: () -> Unit
) {
    val palette = LocalReaderPalette.current
    val total = questions.size.coerceAtLeast(1)
    val ratio = score.toFloat() / total.toFloat()
    val verdict = when {
        ratio >= 0.85f -> stringResource(R.string.score_verdict_excellent)
        ratio >= 0.65f -> stringResource(R.string.score_verdict_good)
        ratio >= 0.45f -> stringResource(R.string.score_verdict_fair)
        else -> stringResource(R.string.score_verdict_keep_going)
    }

    val ringColor = when {
        ratio >= 0.7f -> palette.correct
        ratio >= 0.4f -> MaterialTheme.colorScheme.secondary
        else -> palette.incorrect
    }

    val breakdown = remember(questions, selectedAnswers) {
        questions.groupBy { it.category }.mapValues { (_, items) ->
            val right = items.count { selectedAnswers[it.id] == it.correctIndex }
            right to items.size
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("score_summary_card"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, ringColor.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier.size(74.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 8.dp.toPx()
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = 360f * ratio,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }
                    Text(
                        text = "$score/$total",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.score_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = verdict,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${(ratio * 100).toInt()}% accuracy",
                        style = MaterialTheme.typography.bodySmall,
                        color = ringColor
                    )
                }
            }

            if (breakdown.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    breakdown.forEach { (category, pair) ->
                        val (right, count) = pair
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(99.dp)
                        ) {
                            Text(
                                text = "$category  $right/$count",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onTryAgain,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("try_again_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Replay,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_try_again))
                }
                Button(
                    onClick = onNewPassage,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("new_passage_results_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_new_passage))
                }
            }
        }
    }
}

@Composable
private fun QuestionCard(
    number: Int,
    question: ComprehensionQuestion,
    selectedOptionIndex: Int?,
    isChecked: Boolean,
    onSelectOption: (Int) -> Unit,
    onShowQuoteInPassage: () -> Unit
) {
    val palette = LocalReaderPalette.current
    val isCorrect = isChecked && selectedOptionIndex == question.correctIndex
    val isUnanswered = isChecked && selectedOptionIndex == null

    val cardBorderColor = when {
        !isChecked -> MaterialTheme.colorScheme.outlineVariant
        isCorrect -> palette.correct.copy(alpha = 0.55f)
        else -> palette.incorrect.copy(alpha = 0.45f)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("question_card_$number"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, cardBorderColor)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.question_number_format, number),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(99.dp)
                    ) {
                        Text(
                            text = question.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }

                if (isChecked) {
                    val statusBg = if (isCorrect) palette.correctContainer else palette.incorrectContainer
                    val statusFg = if (isCorrect) palette.onCorrectContainer else palette.onIncorrectContainer
                    val statusText = when {
                        isCorrect -> stringResource(R.string.answer_correct)
                        isUnanswered -> stringResource(R.string.unanswered_label)
                        else -> stringResource(R.string.answer_incorrect)
                    }
                    Surface(
                        color = statusBg,
                        shape = RoundedCornerShape(99.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.Close,
                                contentDescription = null,
                                tint = statusFg,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelSmall,
                                color = statusFg
                            )
                        }
                    }
                }
            }

            Text(
                text = question.question,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = LiterataFontFamily,
                    lineHeight = 24.sp
                ),
                color = MaterialTheme.colorScheme.onSurface
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val letters = listOf("A", "B", "C", "D")
                question.options.forEachIndexed { idx, optionText ->
                    val isSelected = selectedOptionIndex == idx
                    val isThisCorrect = idx == question.correctIndex
                    val showAsCorrect = isChecked && isThisCorrect
                    val showAsWrong = isChecked && isSelected && !isThisCorrect

                    val optionBg = when {
                        showAsCorrect -> palette.correctContainer
                        showAsWrong -> palette.incorrectContainer
                        isSelected -> MaterialTheme.colorScheme.primaryContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerLow
                    }
                    val optionBorder = when {
                        showAsCorrect -> palette.correct
                        showAsWrong -> palette.incorrect
                        isSelected -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.outlineVariant
                    }
                    val optionTextColor = when {
                        showAsCorrect -> palette.onCorrectContainer
                        showAsWrong -> palette.onIncorrectContainer
                        isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                        else -> MaterialTheme.colorScheme.onSurface
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .clickable(
                                enabled = !isChecked,
                                role = Role.RadioButton,
                                onClick = { onSelectOption(idx) }
                            )
                            .testTag("question_${number}_option_$idx"),
                        shape = MaterialTheme.shapes.medium,
                        color = optionBg,
                        border = BorderStroke(
                            width = if (isSelected || showAsCorrect || showAsWrong) 1.5.dp else 1.dp,
                            color = optionBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            showAsCorrect -> palette.correct
                                            showAsWrong -> palette.incorrect
                                            isSelected -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                when {
                                    showAsCorrect -> Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    showAsWrong -> Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    else -> Text(
                                        text = letters.getOrElse(idx) { "${idx + 1}" },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }

                            Text(
                                text = optionText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = optionTextColor,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = isChecked,
                enter = fadeIn() + expandVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.explanation_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = question.explanation,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (question.supportingQuote.isNotBlank()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(MaterialTheme.colorScheme.secondary)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.FormatQuote,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.evidence_label),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    Text(
                                        text = "“${question.supportingQuote.trim().trim('"', '“', '”')}”",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = LiterataFontFamily,
                                            fontStyle = FontStyle.Italic
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f)
                                    )
                                    TextButton(
                                        onClick = onShowQuoteInPassage,
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("show_quote_button_$number")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.action_jump_to_quote),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
