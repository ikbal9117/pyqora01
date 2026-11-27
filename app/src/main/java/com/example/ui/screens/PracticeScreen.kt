package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Attempt
import com.example.data.model.Bookmark
import com.example.data.model.Exam
import com.example.data.model.PracticeConfig
import com.example.data.model.PracticeSessionState
import com.example.data.model.Question
import com.example.ui.components.StatMetricCard
import com.example.ui.components.VerificationBadge
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.LocalPyqColors
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.WarningAmber

@Composable
fun PracticeScreen(
    exams: List<Exam>,
    questions: List<Question>,
    attempts: List<Attempt>,
    bookmarks: List<Bookmark>,
    defaultExamId: String?,
    defaultSubBranch: String?,
    session: PracticeSessionState?,
    isLoading: Boolean,
    checkAnswerCorrect: (Question, String) -> Boolean,
    onChangeExam: () -> Unit,
    onStartPractice: (PracticeConfig) -> Unit,
    onSelectAnswer: (questionId: String, answer: String) -> Unit,
    onNavigateIndex: (Int) -> Unit,
    onFinishSession: () -> Unit,
    onRetryIncorrect: () -> Unit,
    onExitSession: () -> Unit,
    onOpenQuestion: (Question, List<Question>) -> Unit
) {
    if (session != null) {
        BackHandler(onBack = onExitSession)
        if (session.finished) {
            PracticeResultsView(
                session = session,
                checkAnswerCorrect = checkAnswerCorrect,
                onRetryIncorrect = onRetryIncorrect,
                onExit = onExitSession,
                onOpenQuestion = onOpenQuestion
            )
        } else {
            PracticeRunnerView(
                session = session,
                checkAnswerCorrect = checkAnswerCorrect,
                onSelectAnswer = onSelectAnswer,
                onNavigateIndex = onNavigateIndex,
                onFinishSession = onFinishSession,
                onExit = onExitSession
            )
        }
        return
    }

    PracticeBuilderView(
        exams = exams,
        questions = questions,
        attempts = attempts,
        bookmarks = bookmarks,
        defaultExamId = defaultExamId,
        defaultSubBranch = defaultSubBranch,
        isLoading = isLoading,
        onChangeExam = onChangeExam,
        onStartPractice = onStartPractice
    )
}

@Composable
private fun PracticeBuilderView(
    exams: List<Exam>,
    questions: List<Question>,
    attempts: List<Attempt>,
    bookmarks: List<Bookmark>,
    defaultExamId: String?,
    defaultSubBranch: String?,
    isLoading: Boolean,
    onChangeExam: () -> Unit,
    onStartPractice: (PracticeConfig) -> Unit
) {
    val pyqColors = LocalPyqColors.current
    val activeExam = remember(exams, defaultExamId) {
        exams.firstOrNull { it.id == defaultExamId } ?: exams.firstOrNull()
    }
    val selectedExamId = activeExam?.id.orEmpty()
    val activeBranch = defaultSubBranch?.takeIf { b -> activeExam?.subBranches?.contains(b) == true }

    // Exact 5 dropdown filters from user reference:
    // Row 1: All subjects | All chapters
    // Row 2: All types    | All years   | All status
    var selectedSubject by rememberSaveable(selectedExamId, activeBranch) { mutableStateOf("All subjects") }
    var selectedChapter by rememberSaveable(selectedExamId, activeBranch, selectedSubject) { mutableStateOf("All chapters") }
    var selectedType by rememberSaveable(selectedExamId) { mutableStateOf("All types") }
    var selectedYearLabel by rememberSaveable(selectedExamId) { mutableStateOf("All years") }
    var selectedStatus by rememberSaveable(selectedExamId) { mutableStateOf("All status") }

    var questionCount by rememberSaveable { mutableIntStateOf(5) }
    var timedMode by rememberSaveable { mutableStateOf(false) }
    var durationMinutes by rememberSaveable { mutableIntStateOf(10) }
    var immediateFeedback by rememberSaveable { mutableStateOf(true) }

    val examQuestions = remember(selectedExamId, activeBranch, questions) {
        questions.filter { q ->
            (selectedExamId.isBlank() || q.examId == selectedExamId) &&
                (activeBranch.isNullOrBlank() || q.subBranch.isNullOrBlank() || q.subBranch.equals(activeBranch, ignoreCase = true))
        }
    }

    val solvedIds = remember(attempts) { attempts.map { it.questionId }.toSet() }
    val incorrectIds = remember(attempts) {
        attempts.groupBy { it.questionId }.filterValues { it.firstOrNull()?.correct == false }.keys
    }
    val bookmarkedIds = remember(bookmarks) { bookmarks.map { it.questionId }.toSet() }

    val subjectOptions = remember(activeExam, examQuestions) {
        listOf("All subjects") + (activeExam?.subjects.orEmpty() + examQuestions.map { it.subjectName })
            .map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    }
    val chapterOptions = remember(examQuestions, selectedSubject) {
        val scoped = if (selectedSubject == "All subjects") examQuestions
        else examQuestions.filter { it.subjectName.equals(selectedSubject, ignoreCase = true) }
        listOf("All chapters") + scoped.map { it.topicName }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val typeOptions = remember { listOf("All types", "MCQ", "MSQ", "NUMERICAL", "TEXT") }
    val yearOptions = remember(examQuestions, activeExam) {
        val yrs = (examQuestions.map { it.year } + activeExam?.yearsAvailable.orEmpty()).distinct().sortedDescending()
        listOf("All years") + yrs.map { it.toString() }
    }
    val statusOptions = remember { listOf("All status", "Unattempted", "Solved", "Incorrect", "Bookmarked") }

    val selectedYearInt = selectedYearLabel.toIntOrNull()

    val matchingVerifiedCount = remember(
        examQuestions, selectedSubject, selectedChapter, selectedType, selectedYearInt, selectedStatus,
        solvedIds, incorrectIds, bookmarkedIds
    ) {
        examQuestions.count { q ->
            (selectedSubject == "All subjects" || q.subjectName.equals(selectedSubject, ignoreCase = true)) &&
                (selectedChapter == "All chapters" || q.topicName.equals(selectedChapter, ignoreCase = true)) &&
                (selectedType == "All types" || q.questionType.equals(selectedType, ignoreCase = true)) &&
                (selectedYearInt == null || q.year == selectedYearInt) &&
                when (selectedStatus) {
                    "Unattempted" -> q.id !in solvedIds
                    "Solved" -> q.id in solvedIds
                    "Incorrect" -> q.id in incorrectIds
                    "Bookmarked" -> q.id in bookmarkedIds
                    else -> true
                }
        }
    }

    val headerExamLabel = buildString {
        append(activeExam?.shortName ?: "Exam")
        if (!activeBranch.isNullOrBlank()) append(" • $activeBranch")
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "$headerExamLabel Practice",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Filter PYQs and start a focused practice session.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = onChangeExam,
                        modifier = Modifier.testTag("practice_change_exam_button")
                    ) {
                        Text(
                            text = "Change Exam",
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // 2-Row Compact Dropdown Filter Bar (Matching User Reference Image)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PracticeFilterDropdown(
                            selectedValue = selectedSubject,
                            options = subjectOptions,
                            onSelect = {
                                selectedSubject = it
                                selectedChapter = "All chapters"
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("practice_filter_subject")
                        )
                        PracticeFilterDropdown(
                            selectedValue = selectedChapter,
                            options = chapterOptions,
                            onSelect = { selectedChapter = it },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("practice_filter_chapter")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PracticeFilterDropdown(
                            selectedValue = selectedType,
                            options = typeOptions,
                            onSelect = { selectedType = it },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("practice_filter_type")
                        )
                        PracticeFilterDropdown(
                            selectedValue = selectedYearLabel,
                            options = yearOptions,
                            onSelect = { selectedYearLabel = it },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("practice_filter_year")
                        )
                        PracticeFilterDropdown(
                            selectedValue = selectedStatus,
                            options = statusOptions,
                            onSelect = { selectedStatus = it },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("practice_filter_status")
                        )
                    }
                }
            }

            // Simple Session Options Card
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Questions",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(5, 10, 20).forEach { cnt ->
                                    FilterChip(
                                        selected = questionCount == cnt,
                                        onClick = { questionCount = cnt },
                                        label = { Text("$cnt") }
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Timed Mode",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (timedMode) "$durationMinutes min countdown" else "Self-paced untimed",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = timedMode,
                                onCheckedChange = { timedMode = it },
                                modifier = Modifier.testTag("practice_timed_switch")
                            )
                        }

                        if (timedMode) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(5, 10, 15, 30).forEach { mins ->
                                    FilterChip(
                                        selected = durationMinutes == mins,
                                        onClick = { durationMinutes = mins },
                                        label = { Text("${mins}m") }
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Instant Answer Check",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (immediateFeedback) "Show key right after selecting" else "Show all answers at the end",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = immediateFeedback,
                                onCheckedChange = { immediateFeedback = it },
                                modifier = Modifier.testTag("practice_immediate_switch")
                            )
                        }
                    }
                }
            }

            // Primary Verified PYQ Start Card
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = pyqColors.emeraldContainer),
                    border = BorderStroke(1.dp, VerifiedEmerald.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        VerificationBadge(isOfficialVerified = true, label = "Verified Official PYQs")
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "$matchingVerifiedCount matching question(s) ready.",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = pyqColors.onEmeraldContainer
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                onStartPractice(
                                    PracticeConfig(
                                        examId = selectedExamId,
                                        subBranch = activeBranch,
                                        subjectName = selectedSubject,
                                        topicName = selectedChapter,
                                        yearFilter = selectedYearInt,
                                        questionTypeFilter = selectedType,
                                        statusFilter = selectedStatus,
                                        questionCount = questionCount,
                                        timedMode = timedMode,
                                        durationMinutes = durationMinutes,
                                        immediateFeedback = immediateFeedback,
                                        aiGeneratedMode = false
                                    )
                                )
                            },
                            enabled = matchingVerifiedCount > 0 && !isLoading,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("start_verified_practice_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Start Verified PYQ Practice")
                            Spacer(Modifier.width(8.dp))
                            Text("Start Practice", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Clearly separated Supplemental AI Practice Drill (restrained neutral slate card)
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        VerificationBadge(isOfficialVerified = false, label = "Supplemental AI Drill (Not Official PYQs)")
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Generate additional practice questions for your selected subject and chapter.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = {
                                onStartPractice(
                                    PracticeConfig(
                                        examId = selectedExamId,
                                        subBranch = activeBranch,
                                        subjectName = selectedSubject,
                                        topicName = selectedChapter,
                                        questionTypeFilter = "MCQ",
                                        questionCount = questionCount.coerceAtMost(5),
                                        timedMode = timedMode,
                                        durationMinutes = durationMinutes,
                                        immediateFeedback = immediateFeedback,
                                        aiGeneratedMode = true
                                    )
                                )
                            },
                            enabled = !isLoading,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("start_ai_practice_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text("Generating...", color = MaterialTheme.colorScheme.onSurface)
                            } else {
                                Icon(Icons.Rounded.Lightbulb, contentDescription = "AI Practice", tint = MaterialTheme.colorScheme.onSurface)
                                Spacer(Modifier.width(8.dp))
                                Text("Generate Supplemental Drill", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun PracticeFilterDropdown(
    selectedValue: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val isDefault = selectedValue.startsWith("All ")

    Box(modifier = modifier) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                width = if (!isDefault || expanded) 1.5.dp else 1.dp,
                color = if (!isDefault || expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable { expanded = true }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = selectedValue,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isDefault) FontWeight.Normal else FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Expand $selectedValue",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = option,
                            fontWeight = if (option == selectedValue) FontWeight.Bold else FontWeight.Normal,
                            color = if (option == selectedValue) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun PracticeRunnerView(
    session: PracticeSessionState,
    checkAnswerCorrect: (Question, String) -> Boolean,
    onSelectAnswer: (String, String) -> Unit,
    onNavigateIndex: (Int) -> Unit,
    onFinishSession: () -> Unit,
    onExit: () -> Unit
) {
    val pyqColors = LocalPyqColors.current
    val question = session.questions.getOrNull(session.currentIndex) ?: return
    val currentAnswer = session.answers[question.id].orEmpty()
    val isEvaluated = session.submittedQuestionIds.contains(question.id)
    var numericalDraft by remember(question.id) { mutableStateOf(currentAnswer) }

    val timeDisplay = remember(session.elapsedSeconds, session.config.timedMode, session.config.durationMinutes) {
        val secs = if (session.config.timedMode) {
            (session.config.durationMinutes * 60 - session.elapsedSeconds).coerceAtLeast(0)
        } else session.elapsedSeconds
        String.format("%02d:%02d", secs / 60, secs % 60)
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onExit, modifier = Modifier.testTag("practice_exit_button")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Exit practice", tint = MaterialTheme.colorScheme.onBackground)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Question ${session.currentIndex + 1} of ${session.questions.size}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    VerificationBadge(
                        isOfficialVerified = !session.isAiGeneratedPractice,
                        label = if (session.isAiGeneratedPractice) "AI Practice" else "${question.examShortName} ${question.year} PYQ"
                    )
                }
                Surface(
                    color = pyqColors.cobaltContainer,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.Timer, contentDescription = "Timer", modifier = Modifier.size(16.dp), tint = pyqColors.onCobaltContainer)
                        Spacer(Modifier.width(4.dp))
                        Text(timeDisplay, style = MaterialTheme.typography.labelLarge, color = pyqColors.onCobaltContainer, fontWeight = FontWeight.Bold)
                    }
                }
            }

            LinearProgressIndicator(
                progress = { (session.currentIndex + 1).toFloat() / session.questions.size.coerceAtLeast(1).toFloat() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "${question.subjectName} • ${question.topicName} • ${question.difficulty}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = question.questionText,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                if (question.questionType == "NUMERICAL" || question.options.isEmpty()) {
                    item {
                        OutlinedTextField(
                            value = numericalDraft,
                            onValueChange = { numericalDraft = it },
                            label = { Text("Enter Numerical / Short Answer") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("practice_numerical_input")
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { onSelectAnswer(question.id, numericalDraft.trim()) },
                            enabled = numericalDraft.isNotBlank(),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("practice_save_numerical_button")
                        ) {
                            Text(if (session.config.immediateFeedback) "Check Answer" else "Save Answer")
                        }
                    }
                } else {
                    items(question.options.indices.toList(), key = { "${question.id}_$it" }) { idx ->
                        val option = question.options[idx]
                        val keyChar = option.take(1).uppercase()
                        val selected = if (question.questionType == "MSQ") {
                            currentAnswer.split(",").map { it.trim() }.contains(keyChar)
                        } else {
                            currentAnswer.equals(keyChar, ignoreCase = true)
                        }
                        val isCorrectOption = question.officialAnswer.uppercase()
                            .split(",").map { it.trim() }.contains(keyChar)

                        val borderColor = when {
                            isEvaluated && isCorrectOption -> VerifiedEmerald
                            isEvaluated && selected && !isCorrectOption -> ErrorCoral
                            selected -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }
                        val bgColor = when {
                            isEvaluated && isCorrectOption -> pyqColors.emeraldContainer
                            isEvaluated && selected && !isCorrectOption -> pyqColors.coralContainer
                            selected -> pyqColors.selectedCardBg
                            else -> MaterialTheme.colorScheme.surface
                        }
                        val textColor = when {
                            isEvaluated && isCorrectOption -> pyqColors.onEmeraldContainer
                            isEvaluated && selected && !isCorrectOption -> pyqColors.onCoralContainer
                            else -> MaterialTheme.colorScheme.onSurface
                        }

                        Surface(
                            color = bgColor,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(if (selected || (isEvaluated && isCorrectOption)) 1.5.dp else 1.dp, borderColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("practice_option_$idx")
                                .clickable {
                                    val nextAns = if (question.questionType == "MSQ") {
                                        val set = currentAnswer.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toMutableSet()
                                        if (set.contains(keyChar)) set.remove(keyChar) else set.add(keyChar)
                                        set.sorted().joinToString(",")
                                    } else keyChar
                                    onSelectAnswer(question.id, nextAns)
                                }
                        ) {
                            Text(
                                text = option,
                                style = MaterialTheme.typography.bodyMedium,
                                color = textColor,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }

                if (isEvaluated && currentAnswer.isNotBlank()) {
                    item {
                        val correct = checkAnswerCorrect(question, currentAnswer)
                        Surface(
                            color = if (correct) pyqColors.emeraldContainer else pyqColors.coralContainer,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = if (correct) "Correct! Official Key: ${question.officialAnswer}" else "Incorrect. Official Key: ${question.officialAnswer}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (correct) pyqColors.onEmeraldContainer else pyqColors.onCoralContainer
                                )
                                if (question.verifiedSolution.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = question.verifiedSolution,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (correct) pyqColors.onEmeraldContainer else pyqColors.onCoralContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Surface(
                tonalElevation = 3.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onNavigateIndex(session.currentIndex - 1) },
                        enabled = session.currentIndex > 0,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("practice_prev_button")
                    ) {
                        Text("Previous")
                    }
                    if (session.currentIndex < session.questions.lastIndex) {
                        Button(
                            onClick = { onNavigateIndex(session.currentIndex + 1) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("practice_next_button")
                        ) {
                            Text("Next")
                        }
                    } else {
                        Button(
                            onClick = onFinishSession,
                            colors = ButtonDefaults.buttonColors(containerColor = VerifiedEmerald, contentColor = Color.White),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("practice_submit_button")
                        ) {
                            Text("Finish & Score")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PracticeResultsView(
    session: PracticeSessionState,
    checkAnswerCorrect: (Question, String) -> Boolean,
    onRetryIncorrect: () -> Unit,
    onExit: () -> Unit,
    onOpenQuestion: (Question, List<Question>) -> Unit
) {
    val total = session.questions.size.coerceAtLeast(1)
    val correctCount = session.questions.count { q ->
        checkAnswerCorrect(q, session.answers[q.id].orEmpty())
    }
    val incorrectCount = total - correctCount
    val accuracy = (correctCount * 100) / total
    val timeText = String.format("%02d:%02d", session.elapsedSeconds / 60, session.elapsedSeconds % 60)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Session Results",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        VerificationBadge(
                            isOfficialVerified = !session.isAiGeneratedPractice,
                            label = if (session.isAiGeneratedPractice) "AI Practice Summary" else "Verified PYQ Session Saved"
                        )
                    }
                    OutlinedButton(onClick = onExit, modifier = Modifier.testTag("results_done_button")) {
                        Text("Done")
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatMetricCard(
                        title = "Accuracy",
                        value = "$accuracy%",
                        subtitle = "$correctCount / $total correct",
                        icon = Icons.Rounded.CheckCircle,
                        accentColor = VerifiedEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    StatMetricCard(
                        title = "Time Spent",
                        value = timeText,
                        subtitle = if (session.config.timedMode) "Timed Mode" else "Untimed",
                        icon = Icons.Rounded.Timer,
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (incorrectCount > 0) {
                item {
                    Button(
                        onClick = onRetryIncorrect,
                        colors = ButtonDefaults.buttonColors(containerColor = WarningAmber, contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("retry_incorrect_button")
                    ) {
                        Icon(Icons.Rounded.Replay, contentDescription = "Retry incorrect")
                        Spacer(Modifier.width(8.dp))
                        Text("Retry $incorrectCount Incorrect Question(s)", fontWeight = FontWeight.Bold)
                    }
                }
            }

            item {
                Text(
                    "Detailed Review",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            items(session.questions, key = { it.id }) { q ->
                val userAns = session.answers[q.id].orEmpty()
                val correct = checkAnswerCorrect(q, userAns)
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, if (correct) VerifiedEmerald.copy(alpha = 0.4f) else ErrorCoral.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenQuestion(q, session.questions) }
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${q.examShortName} ${q.year} • ${q.topicName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (correct) "Correct" else "Review",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (correct) VerifiedEmerald else ErrorCoral
                            )
                        }
                        Text(q.questionText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            text = "Your Answer: ${userAns.ifBlank { "Skipped" }}  |  Key: ${q.officialAnswer}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
