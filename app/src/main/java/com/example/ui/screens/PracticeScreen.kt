package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Forum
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
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AiExplanationResult
import com.example.data.model.Attempt
import com.example.data.model.Bookmark
import com.example.data.model.Exam
import com.example.data.model.ExamCatalogHelper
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
    explanationCache: Map<String, AiExplanationResult>,
    isExplanationLoading: Boolean,
    explanationError: String?,
    checkAnswerCorrect: (Question, String) -> Boolean,
    onRequestAiExplanation: (Question) -> Unit,
    onDiscussWithAi: (Question) -> Unit,
    onStartPractice: (PracticeConfig) -> Unit,
    onSelectAnswer: (questionId: String, answer: String, submitForFeedback: Boolean) -> Unit,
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
                explanationCache = explanationCache,
                isExplanationLoading = isExplanationLoading,
                explanationError = explanationError,
                checkAnswerCorrect = checkAnswerCorrect,
                onRequestAiExplanation = onRequestAiExplanation,
                onDiscussWithAi = onDiscussWithAi,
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
    onStartPractice: (PracticeConfig) -> Unit
) {
    val pyqColors = LocalPyqColors.current
    val isAllExamsProfile = defaultExamId.isNullOrBlank()

    // Strictly follow the Exam & Sub-Branch set in Profile (no inline exam/branch switching here)
    val activeExam = remember(exams, defaultExamId, questions) {
        if (!defaultExamId.isNullOrBlank()) {
            exams.firstOrNull { it.id == defaultExamId }
        } else {
            exams.firstOrNull { ex -> questions.any { it.examId == ex.id } } ?: exams.firstOrNull()
        }
    }
    val selectedExamId = activeExam?.id.orEmpty()
    val availableBranches = remember(activeExam) { ExamCatalogHelper.resolvedSubBranches(activeExam) }
    val activeBranch = remember(defaultSubBranch, availableBranches) {
        if (availableBranches.isEmpty()) null
        else defaultSubBranch?.takeIf { b ->
            b.isNotBlank() && availableBranches.any { it.equals(b, ignoreCase = true) }
        }?.let { b -> availableBranches.firstOrNull { it.equals(b, ignoreCase = true) } ?: b }
            ?: availableBranches.firstOrNull()
    }

    // Exact 5 dropdown filters:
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
            ExamCatalogHelper.matchesExamAndBranch(q, selectedExamId, activeBranch)
        }
    }

    val solvedIds = remember(attempts) { attempts.map { it.questionId }.toSet() }
    val incorrectIds = remember(attempts) {
        attempts.groupBy { it.questionId }.filterValues { it.firstOrNull()?.correct == false }.keys
    }
    val bookmarkedIds = remember(bookmarks) { bookmarks.map { it.questionId }.toSet() }

    val resolvedBranchSubjects = remember(activeExam, activeBranch) {
        ExamCatalogHelper.resolvedSubjects(activeExam, activeBranch)
    }
    val subjectOptions = remember(resolvedBranchSubjects, examQuestions) {
        listOf("All subjects") + ExamCatalogHelper.deduplicateSubjects(
            resolvedBranchSubjects + examQuestions.map { it.subjectName }
        )
    }

    LaunchedEffect(selectedExamId, activeBranch, subjectOptions) {
        if (selectedSubject != "All subjects" && subjectOptions.none { ExamCatalogHelper.subjectsMatch(it, selectedSubject) }) {
            selectedSubject = "All subjects"
            selectedChapter = "All chapters"
        }
    }

    val chapterOptions = remember(activeExam, examQuestions, selectedSubject) {
        val subjFilter = if (selectedSubject == "All subjects") null else selectedSubject
        listOf("All chapters") + ExamCatalogHelper.resolvedChapters(activeExam, subjFilter, examQuestions).sorted()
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
            (selectedSubject == "All subjects" || ExamCatalogHelper.subjectsMatch(q.subjectName, selectedSubject)) &&
                (selectedChapter == "All chapters" || ExamCatalogHelper.chaptersMatch(q.topicName, selectedChapter)) &&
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
            // Graphical Practice Header Banner
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(126.dp)
                    ) {
                        if (activeExam != null) {
                            Image(
                                painter = painterResource(id = ExamCatalogHelper.thumbnailFor(activeExam)),
                                contentDescription = "${activeExam.name} banner",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color.Black.copy(alpha = 0.80f),
                                            Color.Black.copy(alpha = 0.56f),
                                            Color.Black.copy(alpha = 0.32f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = Color.White.copy(alpha = 0.18f),
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = if (isAllExamsProfile) "All Exams Mode" else (activeExam?.let { ExamCatalogHelper.categoryGroupFor(it).shortLabel } ?: "Practice"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "$headerExamLabel Practice",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "${resolvedBranchSubjects.size} subjects • ${examQuestions.size} verified PYQs • Change Exam/Branch in Profile",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.88f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // 2-Row Compact Dropdown Filter Bar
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
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(5, 10, 20, 0).forEach { cnt ->
                                    val labelText = if (cnt == 0) "All" else "$cnt"
                                    val tagSuffix = if (cnt == 0) "all" else "$cnt"
                                    FilterChip(
                                        selected = questionCount == cnt,
                                        onClick = { questionCount = cnt },
                                        label = {
                                            Text(
                                                text = labelText,
                                                fontWeight = if (questionCount == cnt) FontWeight.Bold else FontWeight.Medium
                                            )
                                        },
                                        modifier = Modifier.testTag("practice_count_$tagSuffix")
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
                            val selectedLaunchCount = if (questionCount == 0) matchingVerifiedCount else minOf(questionCount, matchingVerifiedCount)
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Start Verified PYQ Practice")
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (questionCount == 0 && matchingVerifiedCount > 0) {
                                    "Start Practice (All $selectedLaunchCount)"
                                } else {
                                    "Start Practice"
                                },
                                fontWeight = FontWeight.SemiBold
                            )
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
                                        questionCount = if (questionCount == 0) 5 else questionCount.coerceIn(1, 5),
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

private val practiceOptionKeyRegex = Regex("^\\(?([A-Fa-f])\\)?[).:\\-]\\s*(.*)$")

private fun extractPracticeOptionKey(rawOption: String, index: Int): String {
    val trimmed = rawOption.trim()
    val match = practiceOptionKeyRegex.matchEntire(trimmed)
    if (match != null) return match.groupValues[1].uppercase()
    return ('A' + index).toString()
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
    explanationCache: Map<String, AiExplanationResult>,
    isExplanationLoading: Boolean,
    explanationError: String?,
    checkAnswerCorrect: (Question, String) -> Boolean,
    onRequestAiExplanation: (Question) -> Unit,
    onDiscussWithAi: (Question) -> Unit,
    onSelectAnswer: (String, String, Boolean) -> Unit,
    onNavigateIndex: (Int) -> Unit,
    onFinishSession: () -> Unit,
    onExit: () -> Unit
) {
    val pyqColors = LocalPyqColors.current
    val question = session.questions.getOrNull(session.currentIndex) ?: return
    val currentAnswer = session.answers[question.id].orEmpty()
    val isEvaluated = session.submittedQuestionIds.contains(question.id)
    var numericalDraft by remember(question.id) { mutableStateOf(currentAnswer) }
    var activeTab by rememberSaveable(question.id) { mutableIntStateOf(0) } // 0 = Question, 1 = AI Explanation

    val aiExplanation = explanationCache[question.id]

    // Automatically request AI explanation when user switches to AI Explanation tab
    LaunchedEffect(activeTab, question.id) {
        if (activeTab == 1 && aiExplanation == null && !isExplanationLoading) {
            onRequestAiExplanation(question)
        }
    }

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
                        text = "${question.examShortName} ${question.year} • Q ${session.currentIndex + 1}/${session.questions.size}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    VerificationBadge(
                        isOfficialVerified = !session.isAiGeneratedPractice,
                        label = if (session.isAiGeneratedPractice) "AI Practice" else "Verified Official PYQ"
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

            // Always-accessible Early Completion Strip with live answered counter
            val answeredCount = remember(session.answers, session.questions) {
                session.questions.count { !session.answers[it.id].isNullOrBlank() }
            }
            Surface(
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Answered: $answeredCount / ${session.questions.size}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        color = pyqColors.emeraldContainer,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, VerifiedEmerald.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onFinishSession)
                            .testTag("practice_finish_early_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DoneAll,
                                contentDescription = "Finish and View Score",
                                tint = pyqColors.onEmeraldContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Finish & View Score",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = pyqColors.onEmeraldContainer
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Matching Question Viewer Tab Strip: Question | AI Explanation
            TabRow(
                selectedTabIndex = activeTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = {
                        Text(
                            text = "Question",
                            fontWeight = if (activeTab == 0) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    modifier = Modifier.testTag("practice_tab_question")
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = {
                        Text(
                            text = "AI Explanation",
                            fontWeight = if (activeTab == 1) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    modifier = Modifier.testTag("practice_tab_ai_explanation")
                )
            }

            Box(modifier = Modifier.weight(1f)) {
                if (activeTab == 0) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = pyqColors.cobaltContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = question.subjectName,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = pyqColors.onCobaltContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Surface(
                                    color = pyqColors.subtleSurface,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = question.topicName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = question.questionText,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        val qTypeUpper = question.questionType.trim().uppercase()
                        val isMsq = qTypeUpper == "MSQ"
                        val isNatOrText = qTypeUpper == "NUMERICAL" || qTypeUpper == "NAT" || qTypeUpper == "TEXT" || question.options.isEmpty()

                        if (isMsq && !isNatOrText) {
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

                        if (isNatOrText) {
                            item {
                                OutlinedTextField(
                                    value = numericalDraft,
                                    onValueChange = { numericalDraft = it },
                                    label = {
                                        Text(
                                            if (qTypeUpper == "TEXT") "Enter Answer" else "Enter Numerical Answer (NAT)"
                                        )
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("practice_numerical_input")
                                )
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = { onSelectAnswer(question.id, numericalDraft.trim(), true) },
                                    enabled = numericalDraft.isNotBlank(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("practice_save_numerical_button")
                                ) {
                                    Text(
                                        text = if (session.config.immediateFeedback) "Check Official Answer" else "Save Answer",
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        } else {
                            val answerSep = Regex("[,;/\\s]+")
                            val selectedSet = currentAnswer.uppercase()
                                .split(answerSep)
                                .map { it.trim() }
                                .filter { it.isNotEmpty() }
                                .toSet()
                            val officialSet = question.officialAnswer.uppercase()
                                .split(answerSep)
                                .map { it.trim() }
                                .filter { it.isNotEmpty() }
                                .toSet()

                            items(question.options.indices.toList(), key = { "${question.id}_$it" }) { idx ->
                                val option = question.options[idx]
                                val keyChar = extractPracticeOptionKey(option, idx)
                                val selected = if (isMsq) {
                                    keyChar in selectedSet
                                } else {
                                    currentAnswer.trim().equals(keyChar, ignoreCase = true)
                                }
                                val isCorrectOption = keyChar in officialSet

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
                                        .clip(RoundedCornerShape(14.dp))
                                        .testTag("practice_option_$idx")
                                        .clickable(enabled = !isEvaluated) {
                                            if (isMsq) {
                                                val nextSet = selectedSet.toMutableSet()
                                                if (keyChar in nextSet) nextSet.remove(keyChar) else nextSet.add(keyChar)
                                                val nextAns = nextSet.sorted().joinToString(", ")
                                                onSelectAnswer(question.id, nextAns, false)
                                            } else {
                                                onSelectAnswer(question.id, keyChar, true)
                                            }
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (isMsq) {
                                            Icon(
                                                imageVector = if (selected) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                                contentDescription = if (selected) "Selected option $keyChar" else "Select option $keyChar",
                                                tint = when {
                                                    isEvaluated && isCorrectOption -> VerifiedEmerald
                                                    isEvaluated && selected && !isCorrectOption -> ErrorCoral
                                                    selected -> MaterialTheme.colorScheme.primary
                                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        Text(
                                            text = option,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = textColor,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (isEvaluated && isCorrectOption) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = "Correct option",
                                                tint = VerifiedEmerald,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        } else if (isEvaluated && selected && !isCorrectOption) {
                                            Icon(
                                                imageVector = Icons.Rounded.Cancel,
                                                contentDescription = "Incorrect option",
                                                tint = ErrorCoral,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (isMsq && !isEvaluated) {
                                item {
                                    val selectedDisplay = selectedSet.sorted().joinToString(", ")
                                    if (session.config.immediateFeedback) {
                                        Button(
                                            onClick = { onSelectAnswer(question.id, selectedDisplay, true) },
                                            enabled = selectedSet.isNotEmpty(),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("practice_submit_msq_button")
                                        ) {
                                            Text(
                                                text = if (selectedSet.isEmpty()) {
                                                    "Select Options to Check Answer"
                                                } else {
                                                    "Check Official Answer ($selectedDisplay)"
                                                },
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    } else if (selectedSet.isNotEmpty()) {
                                        Text(
                                            text = "Selected options: $selectedDisplay (tap options to toggle)",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        if (isEvaluated && currentAnswer.isNotBlank()) {
                            item {
                                val correct = checkAnswerCorrect(question, currentAnswer)
                                Surface(
                                    color = if (correct) pyqColors.emeraldContainer else pyqColors.coralContainer,
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, (if (correct) VerifiedEmerald else ErrorCoral).copy(alpha = 0.4f)),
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

                        // Dedicated Explain with AI + Ask AI action row inside Practice PYQ
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        activeTab = 1
                                        if (aiExplanation == null && !isExplanationLoading) {
                                            onRequestAiExplanation(question)
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("practice_explain_ai_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = "Explain with AI",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Explain with AI", fontWeight = FontWeight.SemiBold)
                                }
                                OutlinedButton(
                                    onClick = { onDiscussWithAi(question) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("practice_ask_ai_chat_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Forum,
                                        contentDescription = "Ask AI",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Ask AI", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                } else {
                    AiExplanationTabContent(
                        question = question,
                        explanation = aiExplanation,
                        isLoading = isExplanationLoading,
                        error = explanationError,
                        onRetry = { onRequestAiExplanation(question) },
                        onDiscussWithAi = { onDiscussWithAi(question) }
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Surface(
                tonalElevation = 0.dp,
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
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("practice_prev_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Previous",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Previous")
                    }
                    if (session.currentIndex < session.questions.lastIndex) {
                        Button(
                            onClick = { onNavigateIndex(session.currentIndex + 1) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("practice_next_button")
                        ) {
                            Text("Next", fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Next",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else {
                        Button(
                            onClick = onFinishSession,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = VerifiedEmerald, contentColor = Color.White),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("practice_submit_button")
                        ) {
                            Text("Finish & View Score", fontWeight = FontWeight.SemiBold)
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
    val attemptedQuestions = remember(session.questions, session.answers) {
        session.questions.filter { !session.answers[it.id].isNullOrBlank() }
    }
    val attemptedCount = attemptedQuestions.size
    val correctCount = remember(attemptedQuestions, session.answers) {
        attemptedQuestions.count { q -> checkAnswerCorrect(q, session.answers[q.id].orEmpty()) }
    }
    val incorrectCount = attemptedCount - correctCount
    val skippedCount = (total - attemptedCount).coerceAtLeast(0)
    val accuracy = if (attemptedCount > 0) (correctCount * 100) / attemptedCount else 0
    val timeText = String.format("%02d:%02d", session.elapsedSeconds / 60, session.elapsedSeconds % 60)

    var reviewFilter by rememberSaveable(session.sessionId) {
        mutableStateOf(if (attemptedCount > 0 && skippedCount > 0) "Attempted" else "All")
    }
    val reviewQuestions = remember(session.questions, session.answers, reviewFilter) {
        when (reviewFilter) {
            "Attempted" -> session.questions.filter { !session.answers[it.id].isNullOrBlank() }
            "Incorrect" -> session.questions.filter { q ->
                val ans = session.answers[q.id].orEmpty()
                ans.isNotBlank() && !checkAnswerCorrect(q, ans)
            }
            "Skipped" -> session.questions.filter { session.answers[it.id].isNullOrBlank() }
            else -> session.questions
        }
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
                        value = if (attemptedCount > 0) "$accuracy%" else "—",
                        subtitle = "$correctCount / $attemptedCount attempted",
                        icon = Icons.Rounded.CheckCircle,
                        accentColor = VerifiedEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    StatMetricCard(
                        title = "Progress",
                        value = "$attemptedCount/$total",
                        subtitle = "$incorrectCount wrong • $skippedCount skipped",
                        icon = Icons.Rounded.DoneAll,
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                StatMetricCard(
                    title = "Time Spent",
                    value = timeText,
                    subtitle = if (session.config.timedMode) "Timed Mode" else "Self-paced untimed",
                    icon = Icons.Rounded.Timer,
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (incorrectCount > 0 || skippedCount > 0) {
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
                        Icon(Icons.Rounded.Replay, contentDescription = "Retry questions")
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (incorrectCount > 0) {
                                "Retry $incorrectCount Incorrect Question(s)"
                            } else {
                                "Continue $skippedCount Skipped Question(s)"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Detailed Review (${reviewQuestions.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val filters = listOf(
                            "Attempted" to attemptedCount,
                            "Incorrect" to incorrectCount,
                            "Skipped" to skippedCount,
                            "All" to total
                        )
                        items(filters, key = { it.first }) { (label, cnt) ->
                            FilterChip(
                                selected = reviewFilter == label,
                                onClick = { reviewFilter = label },
                                label = { Text("$label ($cnt)") },
                                modifier = Modifier.testTag("results_filter_${label.lowercase()}")
                            )
                        }
                    }
                }
            }

            items(reviewQuestions, key = { it.id }) { q ->
                val userAns = session.answers[q.id].orEmpty()
                val isSkipped = userAns.isBlank()
                val correct = !isSkipped && checkAnswerCorrect(q, userAns)
                val borderColor = when {
                    correct -> VerifiedEmerald.copy(alpha = 0.45f)
                    isSkipped -> MaterialTheme.colorScheme.outlineVariant
                    else -> ErrorCoral.copy(alpha = 0.45f)
                }
                val statusLabel = when {
                    correct -> "Correct"
                    isSkipped -> "Skipped"
                    else -> "Incorrect"
                }
                val statusColor = when {
                    correct -> VerifiedEmerald
                    isSkipped -> MaterialTheme.colorScheme.onSurfaceVariant
                    else -> ErrorCoral
                }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenQuestion(q, reviewQuestions) }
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
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = statusColor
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
