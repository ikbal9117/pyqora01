package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Attempt
import com.example.data.model.Bookmark
import com.example.data.model.Exam
import com.example.data.model.Question
import com.example.data.model.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.LocalPyqColors
import com.example.ui.theme.PyqSemanticColors

@Composable
fun HomeDashboardScreen(
    profile: UserProfile?,
    exams: List<Exam>,
    questions: List<Question>,
    attempts: List<Attempt>,
    bookmarks: List<Bookmark>,
    isAdmin: Boolean,
    onOpenQuickSearch: () -> Unit,
    onOpenScanPhoto: () -> Unit,
    onOpenAiChat: () -> Unit,
    onOpenExplore: () -> Unit,
    onOpenSubjectInExplore: (String) -> Unit,
    onOpenIntelligence: () -> Unit,
    onOpenPractice: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenNotes: () -> Unit,
    onChangeExam: () -> Unit,
    onOpenQuestion: (Question, List<Question>) -> Unit,
    onOpenAdminConsole: () -> Unit
) {
    val pyqColors = LocalPyqColors.current

    val activeExam = remember(exams, profile?.primaryExamId) {
        exams.firstOrNull { it.id == profile?.primaryExamId } ?: exams.firstOrNull()
    }
    val activeSubBranch = profile?.primarySubBranch?.takeIf { branch ->
        branch.isNotBlank() && (activeExam?.subBranches?.contains(branch) == true)
    }

    // Strictly scope ALL Home Dashboard data to the user's selected active exam & sub-branch
    val examQuestions = remember(questions, activeExam?.id, activeSubBranch) {
        questions.filter { q ->
            val matchExam = activeExam == null || q.examId == activeExam.id
            val matchBranch = activeSubBranch.isNullOrBlank() ||
                q.subBranch.isNullOrBlank() ||
                q.subBranch.equals(activeSubBranch, ignoreCase = true)
            matchExam && matchBranch
        }
    }
    val examAttempts = remember(attempts, activeExam?.id) {
        if (activeExam == null) attempts else attempts.filter { it.examId == activeExam.id }
    }
    val solvedQuestionIds = remember(examAttempts) {
        examAttempts.map { it.questionId }.toSet()
    }

    val totalExamQuestions = examQuestions.size
    val solvedCount = examQuestions.count { it.id in solvedQuestionIds }
    val overallProgress = if (totalExamQuestions > 0) {
        solvedCount.toFloat() / totalExamQuestions.toFloat()
    } else 0f
    val overallPercent = (overallProgress * 100).toInt()

    // Subject-wise Progress Bars (hide >3 subjects behind "See more")
    val subjectProgressList = remember(activeExam, examQuestions, solvedQuestionIds) {
        val orderedSubjects = (activeExam?.subjects.orEmpty() + examQuestions.map { it.subjectName })
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()

        orderedSubjects.map { subject ->
            val subjQs = examQuestions.filter { it.subjectName.equals(subject, ignoreCase = true) }
            val subjSolved = subjQs.count { it.id in solvedQuestionIds }
            SubjectProgressItem(
                subjectName = subject,
                solvedCount = subjSolved,
                totalCount = subjQs.size
            )
        }
    }
    var showAllSubjects by rememberSaveable(activeExam?.id) { mutableStateOf(false) }
    val visibleSubjects = remember(subjectProgressList, showAllSubjects) {
        if (showAllSubjects || subjectProgressList.size <= 3) subjectProgressList
        else subjectProgressList.take(3)
    }

    // Continue Practice chapter cards scoped to the active exam
    val chapterPracticeCards = remember(examQuestions, solvedQuestionIds) {
        examQuestions.groupBy { it.topicName }
            .map { (topic, list) ->
                val latestYear = list.maxOfOrNull { it.year } ?: 2024
                ChapterContinueCardData(
                    topicName = topic,
                    subjectName = list.first().subjectName,
                    examShortName = list.first().examShortName,
                    latestYear = latestYear,
                    solvedCount = list.count { it.id in solvedQuestionIds },
                    totalCount = list.size,
                    questions = list
                )
            }
            .sortedWith(
                compareByDescending<ChapterContinueCardData> { it.solvedCount > 0 && it.solvedCount < it.totalCount }
                    .thenByDescending { it.totalCount }
            )
            .take(5)
    }

    val greetingName = profile?.fullName?.split(" ")?.firstOrNull()?.takeIf { it.isNotBlank() } ?: "Aspirant"
    val examShort = activeExam?.shortName ?: "Exam"
    val examDisplay = if (!activeSubBranch.isNullOrBlank()) "$examShort • $activeSubBranch" else examShort
    val targetLabel = profile?.targetExamDate?.take(4)?.ifBlank { "2027" } ?: "2027"

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Clean Top App Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        color = pyqColors.cobaltContainer,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onChangeExam)
                            .testTag("home_switch_exam_pill")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = examDisplay,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = pyqColors.onCobaltContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = "Switch Exam",
                                tint = pyqColors.onCobaltContainer,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Text(
                        text = "PYQora",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onOpenIntelligence,
                            modifier = Modifier.testTag("home_intelligence_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BarChart,
                                contentDescription = "PYQ Trends & Intelligence",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (isAdmin) {
                            IconButton(
                                onClick = onOpenAdminConsole,
                                modifier = Modifier.testTag("home_admin_console_card")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AdminPanelSettings,
                                    contentDescription = "Admin Console",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // Greeting
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Hello, $greetingName",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "$examDisplay • $solvedCount of $totalExamQuestions verified PYQs solved",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Clean Overall Progress Card
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Overall $examDisplay Progress",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "$overallPercent%",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        LinearProgressIndicator(
                            progress = { overallProgress.coerceIn(0f, 1f) },
                            color = pyqColors.emeraldAccent,
                            trackColor = pyqColors.progressTrack,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )

                        Spacer(Modifier.height(14.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(onClick = onChangeExam)
                                    .padding(vertical = 2.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(pyqColors.subtleSurface),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarMonth,
                                        contentDescription = "Target Exam",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "$examDisplay $targetLabel",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Target Exam",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "$solvedCount / $totalExamQuestions",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Questions Solved",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Subject-wise Progress Bars Card (>3 subjects hidden behind "See more")
            if (subjectProgressList.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_subject_progress_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$examShort Subjects",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${subjectProgressList.size} Subjects",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            val primaryColor = MaterialTheme.colorScheme.primary
                            visibleSubjects.forEachIndexed { idx, subj ->
                                val barColor = subjectAccentColor(idx, primaryColor, pyqColors)
                                val ratio = if (subj.totalCount > 0) {
                                    subj.solvedCount.toFloat() / subj.totalCount.toFloat()
                                } else 0f
                                val pct = (ratio * 100).toInt()

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onOpenSubjectInExplore(subj.subjectName) }
                                        .padding(vertical = 2.dp)
                                        .testTag("home_subject_progress_${subj.subjectName.lowercase().replace(" ", "_")}"),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = subj.subjectName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = if (subj.totalCount > 0) "${subj.solvedCount}/${subj.totalCount} ($pct%)" else "0 PYQs",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (subj.totalCount > 0) barColor else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { ratio.coerceIn(0f, 1f) },
                                        color = barColor,
                                        trackColor = pyqColors.progressTrack,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                    )
                                }
                            }

                            if (subjectProgressList.size > 3) {
                                TextButton(
                                    onClick = { showAllSubjects = !showAllSubjects },
                                    modifier = Modifier
                                        .align(Alignment.CenterHorizontally)
                                        .testTag("home_subjects_see_more")
                                ) {
                                    Text(
                                        text = if (showAllSubjects) {
                                            "Show less"
                                        } else {
                                            "See more (${subjectProgressList.size - 3} more)"
                                        },
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        imageVector = if (showAllSubjects) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Quick Search Pill
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = pyqColors.subtleSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenQuickSearch)
                        .testTag("home_quick_search_bar")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search PYQs",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Search $examShort PYQs by topic, concept...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onOpenScanPhoto,
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("home_scan_photo_chip")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = "Scan question photo",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // 4 Quick Action Tiles: AI Chat | Practice | Bookmarks | Notes
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PastelQuickActionTile(
                        icon = Icons.Rounded.Forum,
                        label = "Ask AI",
                        iconTint = pyqColors.onCobaltContainer,
                        iconBg = pyqColors.cobaltContainer,
                        onClick = onOpenAiChat,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_quick_ai_chat")
                    )
                    PastelQuickActionTile(
                        icon = Icons.Rounded.FitnessCenter,
                        label = "Practice",
                        iconTint = pyqColors.onEmeraldContainer,
                        iconBg = pyqColors.emeraldContainer,
                        onClick = onOpenPractice,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_continue_practice_button")
                    )
                    PastelQuickActionTile(
                        icon = Icons.Rounded.Bookmark,
                        label = "Bookmarks",
                        iconTint = pyqColors.onCoralContainer,
                        iconBg = pyqColors.coralContainer,
                        onClick = onOpenBookmarks,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_quick_bookmarks")
                    )
                    PastelQuickActionTile(
                        icon = Icons.Rounded.Description,
                        label = "Notes",
                        iconTint = pyqColors.onAmberContainer,
                        iconBg = pyqColors.amberContainer,
                        onClick = onOpenNotes,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_quick_notes")
                    )
                }
            }

            // Continue Practice section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Continue Practice",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(onClick = onOpenExplore) {
                        Text("See All", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (chapterPracticeCards.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Explore,
                        title = "$examDisplay Papers Pending Import",
                        subtitle = "Your workspace is configured for ${activeExam?.name ?: examShort}. Once verified papers are imported by an administrator, chapters and PYQs will appear here.",
                        actionLabel = if (isAdmin) "Open Admin Console" else "Switch Exam",
                        onAction = if (isAdmin) onOpenAdminConsole else onChangeExam
                    )
                }
            } else {
                items(chapterPracticeCards, key = { "${it.subjectName}_${it.topicName}" }) { card ->
                    val progress = if (card.totalCount > 0) {
                        card.solvedCount.toFloat() / card.totalCount.toFloat()
                    } else 0f
                    val visual = chapterCardVisual(card.subjectName, pyqColors)

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                card.questions.firstOrNull()?.let { firstQ ->
                                    onOpenQuestion(firstQ, card.questions)
                                }
                            }
                            .testTag("continue_chapter_${card.topicName.lowercase().replace(" ", "_")}")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(visual.bg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = visual.icon,
                                    contentDescription = card.subjectName,
                                    tint = visual.tint,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${card.topicName} - ${card.examShortName} ${card.latestYear}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "${card.solvedCount}/${card.totalCount} questions • ${card.subjectName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { progress.coerceIn(0f, 1f) },
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = pyqColors.progressTrack,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Open chapter",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun PastelQuickActionTile(
    icon: ImageVector,
    label: String,
    iconTint: Color,
    iconBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private data class SubjectProgressItem(
    val subjectName: String,
    val solvedCount: Int,
    val totalCount: Int
)

private data class ChapterContinueCardData(
    val topicName: String,
    val subjectName: String,
    val examShortName: String,
    val latestYear: Int,
    val solvedCount: Int,
    val totalCount: Int,
    val questions: List<Question>
)

private data class SubjectVisual(
    val icon: ImageVector,
    val tint: Color,
    val bg: Color
)

private fun subjectAccentColor(index: Int, primary: Color, colors: PyqSemanticColors): Color = when (index % 4) {
    0 -> primary
    1 -> colors.emeraldAccent
    2 -> colors.neutralAccent
    else -> colors.amberAccent
}

private fun chapterCardVisual(subjectName: String, colors: PyqSemanticColors): SubjectVisual {
    val lower = subjectName.lowercase()
    return when {
        "phys" in lower -> SubjectVisual(Icons.Rounded.Bolt, colors.onAmberContainer, colors.amberContainer)
        "chem" in lower -> SubjectVisual(Icons.Rounded.Science, colors.onNeutralAccentContainer, colors.neutralAccentContainer)
        "math" in lower || "quant" in lower -> SubjectVisual(Icons.Rounded.Functions, colors.onCobaltContainer, colors.cobaltContainer)
        else -> SubjectVisual(Icons.Rounded.MenuBook, colors.onEmeraldContainer, colors.emeraldContainer)
    }
}
