package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AiExplanationResult
import com.example.data.model.MatchedPyq
import com.example.data.model.Question
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.FormulaBlock
import com.example.ui.components.LoadingStateView
import com.example.ui.components.VerificationBadge
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.LocalPyqColors
import com.example.ui.theme.VerifiedEmerald

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuestionViewerScreen(
    questionList: List<Question>,
    currentIndex: Int,
    isBookmarked: Boolean,
    aiExplanation: AiExplanationResult?,
    isExplanationLoading: Boolean,
    explanationError: String?,
    similarQuestions: List<MatchedPyq>,
    checkAnswerCorrect: (Question, String) -> Boolean,
    onBack: () -> Unit,
    onNavigateDelta: (Int) -> Unit,
    onToggleBookmark: (Question) -> Unit,
    onRecordAttempt: (Question, String) -> Unit,
    onRequestAiExplanation: (Question) -> Unit,
    onDiscussWithAi: (Question) -> Unit,
    onSaveNote: (title: String, body: String, question: Question) -> Unit,
    onSubmitReport: (Question, String, String) -> Unit,
    onOpenSimilarQuestion: (Question) -> Unit
) {
    BackHandler(onBack = onBack)

    val question = questionList.getOrNull(currentIndex)
    if (question == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            EmptyStateCard(
                icon = Icons.Rounded.Lightbulb,
                title = "No Question Selected",
                subtitle = "Select a verified PYQ from Explore or Home to view it here.",
                actionLabel = "Go Back",
                onAction = onBack
            )
        }
        return
    }

    var selectedTab by rememberSaveable(question.id) { mutableIntStateOf(0) }
    var selectedAnswer by rememberSaveable(question.id) { mutableStateOf("") }
    var submitted by rememberSaveable(question.id) { mutableStateOf(false) }

    var showNoteDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "${question.examShortName} ${question.year}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("viewer_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { onToggleBookmark(question) },
                        modifier = Modifier.testTag("viewer_bookmark_button")
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = if (isBookmarked) "Remove Bookmark" else "Save Bookmark",
                            tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = { showNoteDialog = true }) {
                        Icon(Icons.Rounded.EditNote, contentDescription = "Add Study Note")
                    }
                    IconButton(onClick = { showReportDialog = true }) {
                        Icon(Icons.Rounded.Flag, contentDescription = "Report Question")
                    }
                }
            )
        },
        bottomBar = {
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Surface(
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                    color = MaterialTheme.colorScheme.surface
                ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { onNavigateDelta(-1) },
                        enabled = currentIndex > 0,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("viewer_prev_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Previous")
                    }

                    Button(
                        onClick = {
                            if (currentIndex < questionList.lastIndex) {
                                onNavigateDelta(1)
                            } else {
                                onDiscussWithAi(question)
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("viewer_next_button")
                    ) {
                        Text(if (currentIndex < questionList.lastIndex) "Next" else "Ask AI")
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize()
            ) {
                // Clean Tabs matching Panels 5 & 6: Question | AI Explanation | Similar
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Question", fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Medium) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = {
                            selectedTab = 1
                            if (aiExplanation == null && !isExplanationLoading) {
                                onRequestAiExplanation(question)
                            }
                        },
                        text = { Text("AI Explanation", fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Medium) }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("Similar (${similarQuestions.size})", fontWeight = if (selectedTab == 2) FontWeight.Bold else FontWeight.Medium) }
                    )
                }

                when (selectedTab) {
                    0 -> QuestionTabContent(
                        question = question,
                        positionLabel = "Q ${currentIndex + 1}/${questionList.size.coerceAtLeast(1)}",
                        selectedAnswer = selectedAnswer,
                        submitted = submitted,
                        isCorrect = checkAnswerCorrect(question, selectedAnswer),
                        onSelectAnswer = { selectedAnswer = it },
                        onSubmit = {
                            if (selectedAnswer.isNotBlank()) {
                                submitted = true
                                onRecordAttempt(question, selectedAnswer)
                            }
                        },
                        onOpenExplanationTab = {
                            selectedTab = 1
                            if (aiExplanation == null && !isExplanationLoading) {
                                onRequestAiExplanation(question)
                            }
                        },
                        onDiscussWithAi = { onDiscussWithAi(question) }
                    )

                    1 -> AiExplanationTabContent(
                        question = question,
                        explanation = aiExplanation,
                        isLoading = isExplanationLoading,
                        error = explanationError,
                        onRetry = { onRequestAiExplanation(question) },
                        onDiscussWithAi = { onDiscussWithAi(question) }
                    )

                    2 -> SimilarPyqsTabContent(
                        similar = similarQuestions,
                        onOpenSimilar = onOpenSimilarQuestion
                    )
                }
            }
        }
    }

    if (showNoteDialog) {
        AttachNoteDialog(
            defaultTitle = "${question.examShortName} ${question.year} — ${question.topicName}",
            onDismiss = { showNoteDialog = false },
            onSave = { title, body ->
                onSaveNote(title, body, question)
                showNoteDialog = false
            }
        )
    }

    if (showReportDialog) {
        ReportQuestionDialog(
            onDismiss = { showReportDialog = false },
            onSubmit = { reason, details ->
                onSubmitReport(question, reason, details)
                showReportDialog = false
            }
        )
    }
}

@Composable
private fun QuestionTabContent(
    question: Question,
    positionLabel: String,
    selectedAnswer: String,
    submitted: Boolean,
    isCorrect: Boolean,
    onSelectAnswer: (String) -> Unit,
    onSubmit: () -> Unit,
    onOpenExplanationTab: () -> Unit,
    onDiscussWithAi: () -> Unit
) {
    val pyqColors = LocalPyqColors.current
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Metadata chips row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(color = pyqColors.cobaltContainer, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = question.subjectName,
                        style = MaterialTheme.typography.labelMedium,
                        color = pyqColors.onCobaltContainer,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Surface(color = pyqColors.subtleSurface, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = question.topicName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                Surface(color = pyqColors.subtleSurface, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = positionLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Question Stem
        item {
            Text(
                text = question.questionText,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 17.sp,
                    lineHeight = 26.sp
                ),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }

        // Option Cards (Multi-select Checkboxes for MSQ, Circular letter badge for MCQ)
        val qTypeUpper = question.questionType.trim().uppercase()
        val isMsq = qTypeUpper == "MSQ"
        val isChoiceQuestion = (qTypeUpper == "MCQ" || isMsq) && question.options.isNotEmpty()
        val answerSep = Regex("[,;/\\s]+")
        val selectedSet = selectedAnswer.uppercase()
            .split(answerSep)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()

        if (isMsq && isChoiceQuestion) {
            item {
                Surface(
                    color = pyqColors.amberContainer,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, pyqColors.amberAccent.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckBox,
                            contentDescription = null,
                            tint = pyqColors.onAmberContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "MSQ • Select one or more options",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = pyqColors.onAmberContainer
                        )
                    }
                }
            }
        }

        if (isChoiceQuestion) {
            val officialSet = question.officialAnswer.uppercase()
                .split(answerSep)
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toSet()
            items(question.options.indices.toList(), key = { "${question.id}_opt_$it" }) { idx ->
                val rawOption = question.options[idx]
                val (optionKey, optionBody) = extractViewerOptionKeyAndBody(rawOption, idx)
                val isSelected = if (isMsq) optionKey in selectedSet
                else selectedAnswer.trim().equals(optionKey, ignoreCase = true)
                val isOfficial = optionKey in officialSet

                val bgColor = when {
                    submitted && isOfficial -> pyqColors.emeraldContainer
                    submitted && isSelected && !isOfficial -> pyqColors.coralContainer
                    isSelected -> pyqColors.selectedCardBg
                    else -> MaterialTheme.colorScheme.surfaceVariant
                }
                val borderColor = when {
                    submitted && isOfficial -> VerifiedEmerald
                    submitted && isSelected && !isOfficial -> ErrorCoral
                    isSelected -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.outlineVariant
                }
                val badgeBg = when {
                    submitted && isOfficial -> VerifiedEmerald
                    submitted && isSelected && !isOfficial -> ErrorCoral
                    isSelected -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.surface
                }
                val badgeText = when {
                    submitted && (isOfficial || isSelected) -> Color.White
                    isSelected -> MaterialTheme.colorScheme.onPrimary
                    else -> MaterialTheme.colorScheme.onSurface
                }
                val optionTextColor = when {
                    submitted && isOfficial -> pyqColors.onEmeraldContainer
                    submitted && isSelected && !isOfficial -> pyqColors.onCoralContainer
                    isSelected -> pyqColors.onCobaltContainer
                    else -> MaterialTheme.colorScheme.onSurface
                }

                Surface(
                    color = bgColor,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(if (isSelected || (submitted && isOfficial)) 1.5.dp else 1.dp, borderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = !submitted) {
                            if (isMsq) {
                                val next = if (optionKey in selectedSet) selectedSet - optionKey else selectedSet + optionKey
                                onSelectAnswer(next.sorted().joinToString(", "))
                            } else {
                                onSelectAnswer(optionKey)
                            }
                        }
                        .testTag("option_$optionKey")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isMsq) {
                            Icon(
                                imageVector = if (isSelected) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                contentDescription = if (isSelected) "Option $optionKey selected" else "Select option $optionKey",
                                tint = when {
                                    submitted && isOfficial -> VerifiedEmerald
                                    submitted && isSelected && !isOfficial -> ErrorCoral
                                    isSelected -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                        }
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(if (isMsq) RoundedCornerShape(8.dp) else CircleShape)
                                .background(badgeBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = optionKey,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = badgeText
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = optionBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = optionTextColor,
                            modifier = Modifier.weight(1f)
                        )
                        if (submitted && isOfficial) {
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Correct Option",
                                tint = VerifiedEmerald,
                                modifier = Modifier.size(22.dp)
                            )
                        } else if (submitted && isSelected && !isOfficial) {
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Rounded.Cancel,
                                contentDescription = "Incorrect Option",
                                tint = ErrorCoral,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        } else {
            item {
                OutlinedTextField(
                    value = selectedAnswer,
                    onValueChange = { if (!submitted) onSelectAnswer(it) },
                    label = {
                        Text(
                            if (qTypeUpper == "NUMERICAL" || qTypeUpper == "NAT") "Enter Numerical Answer (NAT)"
                            else "Enter Answer"
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("numerical_answer_input")
                )
            }
        }

        // Check Answer or Result Banner
        item {
            if (!submitted) {
                val selectedDisplay = selectedSet.sorted().joinToString(", ")
                Button(
                    onClick = onSubmit,
                    enabled = selectedAnswer.isNotBlank(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("check_answer_button")
                ) {
                    Text(
                        text = if (isMsq && selectedDisplay.isNotBlank()) {
                            "Check Official Answer ($selectedDisplay)"
                        } else {
                            "Check Official Answer"
                        },
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                Surface(
                    color = if (isCorrect) pyqColors.emeraldContainer else pyqColors.coralContainer,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, if (isCorrect) VerifiedEmerald else ErrorCoral),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (isCorrect) "Correct Answer: ${question.officialAnswer}"
                            else "Official Verified Answer: ${question.officialAnswer}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isCorrect) pyqColors.onEmeraldContainer else pyqColors.onCoralContainer
                        )
                        if (question.verifiedSolution.isNotBlank()) {
                            Text(
                                text = question.verifiedSolution,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isCorrect) pyqColors.onEmeraldContainer else pyqColors.onCoralContainer
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(onClick = onOpenExplanationTab, shape = RoundedCornerShape(10.dp)) {
                                Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Step-by-Step AI")
                            }
                            OutlinedButton(
                                onClick = onDiscussWithAi,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("viewer_discuss_ai_button")
                            ) {
                                Icon(Icons.Rounded.Forum, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Ask AI")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AiExplanationTabContent(
    question: Question,
    explanation: AiExplanationResult?,
    isLoading: Boolean,
    error: String?,
    onRetry: () -> Unit,
    onDiscussWithAi: () -> Unit
) {
    val pyqColors = LocalPyqColors.current
    val officialOptionFull = remember(question.id) {
        question.options.firstOrNull {
            it.take(1).equals(question.officialAnswer.trim(), ignoreCase = true)
        } ?: question.officialAnswer
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Prominent Emerald Correct Answer Banner
        item {
            Surface(
                color = pyqColors.emeraldContainer,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, VerifiedEmerald.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(VerifiedEmerald),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Correct Answer",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Correct Answer (Verified Official Key)",
                            style = MaterialTheme.typography.labelMedium,
                            color = pyqColors.onEmeraldContainer,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = officialOptionFull,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = pyqColors.onEmeraldContainer
                        )
                    }
                }
            }
        }

        if (isLoading) {
            item { LoadingStateView("Generating step-by-step grounded AI explanation...") }
        } else if (!error.isNullOrBlank()) {
            item { ErrorStateCard(message = error, onRetry = onRetry) }
        } else if (explanation == null) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Lightbulb,
                    title = "Step-by-Step AI Explanation",
                    subtitle = "Tap below to generate numbered derivation steps, core concept, formulas, exam-hall shortcut, and option elimination.",
                    actionLabel = "Generate Explanation",
                    onAction = onRetry
                )
            }
        } else {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VerificationBadge(isOfficialVerified = false, label = "AI Step-by-step Explanation")
                }
            }

            // Numbered blue square badges (1, 2, 3...) matching Panel 6
            if (explanation.solutionSteps.isNotEmpty()) {
                items(explanation.solutionSteps.indices.toList()) { idx ->
                    val stepText = explanation.solutionSteps[idx]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(pyqColors.cobaltContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${idx + 1}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = pyqColors.onCobaltContainer
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = stepText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .weight(1f)
                                .padding(top = 2.dp)
                        )
                    }
                }
            }

            if (explanation.importantFormulas.isNotEmpty()) {
                item {
                    SectionCard(title = "Important Formulas") {
                        explanation.importantFormulas.forEach { formula ->
                            FormulaBlock(formula = formula, modifier = Modifier.padding(vertical = 4.dp))
                        }
                    }
                }
            }

            if (explanation.conceptExplanation.isNotBlank()) {
                item {
                    SectionCard(title = "Core Concept Tested") {
                        Text(text = explanation.conceptExplanation, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            if (explanation.shortcutMethod.isNotBlank()) {
                item {
                    SectionCard(title = "Exam-Hall Shortcut") {
                        Text(text = explanation.shortcutMethod, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            if (explanation.incorrectOptionsAnalysis.isNotEmpty()) {
                item {
                    SectionCard(title = "Why Other Options Are Incorrect") {
                        explanation.incorrectOptionsAnalysis.forEach { line ->
                            Text(
                                text = "• $line",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = onDiscussWithAi,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.Forum, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Ask a Follow-Up Question", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun SimilarPyqsTabContent(
    similar: List<MatchedPyq>,
    onOpenSimilar: (Question) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (similar.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Hub,
                    title = "No Related PYQs in Current Dataset",
                    subtitle = "As more verified papers are imported for this topic, conceptually related PYQs will appear here automatically."
                )
            }
        } else {
            items(similar, key = { it.question.id }) { match ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onOpenSimilar(match.question) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val pyqColors = LocalPyqColors.current
                            Text(
                                text = "${match.question.examShortName} ${match.question.year} • ${match.question.topicName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                color = pyqColors.cobaltContainer,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "${match.confidencePercent}% match",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = pyqColors.onCobaltContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = match.question.questionText,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 3
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            content()
        }
    }
}

@Composable
private fun AttachNoteDialog(
    defaultTitle: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var title by remember { mutableStateOf(defaultTitle) }
    var body by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Attach Personal Note") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Note Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Key takeaway, trap, or shortcut") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, body) },
                enabled = title.isNotBlank() && body.isNotBlank()
            ) { Text("Save Note") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

private val viewerOptionRegex = Regex("^\\(?([A-Fa-f])\\)?[).:\\-]\\s*(.*)$")

private fun extractViewerOptionKeyAndBody(rawOption: String, index: Int): Pair<String, String> {
    val trimmed = rawOption.trim()
    val match = viewerOptionRegex.matchEntire(trimmed)
    return if (match != null) {
        val key = match.groupValues[1].uppercase()
        val body = match.groupValues[2].trim().ifBlank { trimmed }
        key to body
    } else {
        ('A' + index).toString() to trimmed
    }
}


@Composable
private fun ReportQuestionDialog(
    onDismiss: () -> Unit,
    onSubmit: (String, String) -> Unit
) {
    var reason by remember { mutableStateOf("Answer Key Discrepancy") }
    var details by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Report Question Issue") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Issue Category") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    label = { Text("Describe the error or official key reference") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(reason, details) },
                enabled = reason.isNotBlank()
            ) { Text("Submit Report") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
