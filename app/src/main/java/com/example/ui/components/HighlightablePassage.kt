package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BorderColor
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.HighlightColor
import com.example.model.HighlightSpan
import com.example.ui.theme.HighlightGreenSwatch
import com.example.ui.theme.HighlightPinkSwatch
import com.example.ui.theme.HighlightYellowSwatch
import com.example.ui.theme.InkText
import com.example.ui.theme.LocalReaderPalette
import com.example.ui.theme.ParchmentText
import kotlinx.coroutines.delay

@Composable
fun HighlightablePassagePane(
    passage: String,
    highlights: List<HighlightSpan>,
    activeColor: HighlightColor,
    spotlightQuote: String?,
    onColorSelected: (HighlightColor) -> Unit,
    onAddHighlight: (Int, Int) -> Unit,
    onRemoveHighlightAt: (Int) -> Unit,
    onClearAllHighlights: () -> Unit,
    onClearSpotlight: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalReaderPalette.current
    val scrollState = rememberScrollState()
    var textFieldValue by remember(passage) {
        mutableStateOf(TextFieldValue(text = passage, selection = TextRange.Zero))
    }
    var lastTextLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    var suppressNextTapRemoval by remember { mutableStateOf(false) }

    val selectionStart = minOf(textFieldValue.selection.start, textFieldValue.selection.end)
    val selectionEnd = maxOf(textFieldValue.selection.start, textFieldValue.selection.end)
    val hasSelection = selectionEnd > selectionStart

    val spotlightRange = remember(passage, spotlightQuote) {
        if (spotlightQuote.isNullOrBlank()) null
        else findQuoteRange(passage, spotlightQuote)
    }

    // Auto-scroll smoothly to the spotlighted evidence quote when jumped from an explanation.
    LaunchedEffect(spotlightRange, lastTextLayoutResult) {
        val range = spotlightRange ?: return@LaunchedEffect
        val layout = lastTextLayoutResult ?: return@LaunchedEffect
        delay(80L)
        val clampedStart = range.first.coerceIn(0, (passage.length - 1).coerceAtLeast(0))
        val topPx = layout.getLineTop(layout.getLineForOffset(clampedStart)).toInt()
        scrollState.animateScrollTo((topPx - 140).coerceAtLeast(0))
    }

    val visualTransformation = remember(highlights, spotlightRange, palette) {
        VisualTransformation { input ->
            val annotated = buildAnnotatedString {
                append(input.text)
                val maxLen = input.text.length
                for (span in highlights) {
                    val s = span.start.coerceIn(0, maxLen)
                    val e = span.end.coerceIn(0, maxLen)
                    if (e > s) {
                        val bg = when (span.color) {
                            HighlightColor.YELLOW -> palette.highlightYellow
                            HighlightColor.GREEN -> palette.highlightGreen
                            HighlightColor.PINK -> palette.highlightPink
                        }
                        addStyle(
                            style = SpanStyle(
                                background = bg,
                                color = if (palette.isDark) ParchmentText else InkText
                            ),
                            start = s,
                            end = e
                        )
                    }
                }
                if (spotlightRange != null) {
                    val s = spotlightRange.first.coerceIn(0, maxLen)
                    val e = (spotlightRange.last + 1).coerceIn(0, maxLen)
                    if (e > s) {
                        addStyle(
                            style = SpanStyle(
                                background = palette.quoteSpotlight,
                                textDecoration = TextDecoration.Underline,
                                fontWeight = FontWeight.Medium
                            ),
                            start = s,
                            end = e
                        )
                    }
                }
            }
            TransformedText(annotated, OffsetMapping.Identity)
        }
    }

    val selectionColors = TextSelectionColors(
        handleColor = swatchColor(activeColor),
        backgroundColor = when (activeColor) {
            HighlightColor.YELLOW -> palette.highlightYellow
            HighlightColor.GREEN -> palette.highlightGreen
            HighlightColor.PINK -> palette.highlightPink
        }
    )

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Highlighter toolbar
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        HighlightColor.entries.forEach { color ->
                            HighlightSwatchButton(
                                color = color,
                                isSelected = color == activeColor,
                                onClick = { onColorSelected(color) }
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (highlights.isNotEmpty() && !hasSelection) {
                            TextButton(
                                onClick = onClearAllHighlights,
                                modifier = Modifier.testTag("clear_highlights_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.action_clear_highlights),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }

                        Button(
                            onClick = {
                                if (hasSelection) {
                                    suppressNextTapRemoval = true
                                    onAddHighlight(selectionStart, selectionEnd)
                                    textFieldValue = textFieldValue.copy(selection = TextRange.Zero)
                                }
                            },
                            enabled = hasSelection,
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .testTag("apply_highlight_button"),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = swatchColor(activeColor),
                                contentColor = Color(0xFF1A1E22),
                                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.BorderColor,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.action_highlight),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (hasSelection) {
                            stringResource(R.string.highlighter_tip_ready, selectionEnd - selectionStart)
                        } else {
                            stringResource(R.string.highlighter_tip_select)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (hasSelection) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (highlights.isNotEmpty()) {
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(99.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.highlights_count_format, highlights.size),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = !spotlightQuote.isNullOrBlank(),
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FormatQuote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = spotlightQuote.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onClearSpotlight) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_dismiss),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Scrollable reading sheet with native Android selection handles & tap-to-remove
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp, vertical = 22.dp)
            ) {
                CompositionLocalProvider(LocalTextSelectionColors provides selectionColors) {
                    BasicTextField(
                        value = textFieldValue,
                        onValueChange = { updated ->
                            // Ignore any text mutation (read-only); process only selection/tap changes.
                            if (updated.text == passage) {
                                val prev = textFieldValue.selection
                                val next = updated.selection
                                textFieldValue = updated

                                val isCollapsedTap = next.collapsed && next.start in 0 until passage.length
                                val cameFromSelection = !prev.collapsed
                                if (suppressNextTapRemoval) {
                                    suppressNextTapRemoval = false
                                } else if (isCollapsedTap && !cameFromSelection) {
                                    val hitHighlight = highlights.any {
                                        next.start in it.start until it.end
                                    }
                                    if (hitHighlight) {
                                        onRemoveHighlightAt(next.start)
                                    }
                                }
                            }
                        },
                        readOnly = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(Color.Transparent),
                        visualTransformation = visualTransformation,
                        onTextLayout = { lastTextLayoutResult = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("highlightable_passage_field")
                    )
                }
            }
        }
    }
}

@Composable
private fun HighlightSwatchButton(
    color: HighlightColor,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val swatch = swatchColor(color)
    val label = when (color) {
        HighlightColor.YELLOW -> stringResource(R.string.highlighter_yellow)
        HighlightColor.GREEN -> stringResource(R.string.highlighter_green)
        HighlightColor.PINK -> stringResource(R.string.highlighter_pink)
    }

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = "$label highlighter" }
            .testTag("highlight_color_${color.name.lowercase()}"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(if (isSelected) 32.dp else 26.dp)
                .clip(CircleShape)
                .background(swatch)
                .border(
                    width = if (isSelected) 2.5.dp else 1.dp,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        Color.Black.copy(alpha = 0.16f)
                    },
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color(0xFF1A1E22),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

private fun swatchColor(color: HighlightColor): Color = when (color) {
    HighlightColor.YELLOW -> HighlightYellowSwatch
    HighlightColor.GREEN -> HighlightGreenSwatch
    HighlightColor.PINK -> HighlightPinkSwatch
}

private fun findQuoteRange(passage: String, quote: String): IntRange? {
    val cleanedQuote = quote.trim().trim('"', '“', '”', '\'', '‘', '’')
    if (cleanedQuote.isBlank()) return null

    // 1. Exact case-insensitive match
    val exactIndex = passage.indexOf(cleanedQuote, ignoreCase = true)
    if (exactIndex >= 0) {
        return exactIndex until (exactIndex + cleanedQuote.length)
    }

    // 2. Fallback: match first 6 significant words for slightly paraphrased whitespace
    val words = cleanedQuote.split(Regex("\\s+")).filter { it.isNotBlank() }
    if (words.size >= 4) {
        val prefix = words.take(6).joinToString(" ")
        val prefixIndex = passage.indexOf(prefix, ignoreCase = true)
        if (prefixIndex >= 0) {
            val endApprox = (prefixIndex + cleanedQuote.length).coerceAtMost(passage.length)
            return prefixIndex until endApprox
        }
    }
    return null
}
