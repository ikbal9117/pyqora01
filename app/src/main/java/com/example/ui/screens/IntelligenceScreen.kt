package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.matching.PyqAnalyticsEngine
import com.example.data.model.Exam
import com.example.data.model.PracticeConfig
import com.example.data.model.Question
import com.example.data.model.TopicAnalytics
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatMetricCard
import com.example.ui.components.VerificationBadge
import com.example.ui.components.YearlyFrequencyBarChart
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.LocalPyqColors
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.WarningAmber

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IntelligenceScreen(
    exams: List<Exam>,
    questions: List<Question>,
    initialExamId: String?,
    initialTopicName: String?,
    computeAnalytics: (Exam, String) -> TopicAnalytics,
    onOpenQuestion: (Question, List<Question>) -> Unit,
    onPracticeTopic: (PracticeConfig) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val pyqColors = LocalPyqColors.current

    val selectedExam = exams.firstOrNull { it.id == initialExamId }
        ?: exams.firstOrNull { it.verifiedQuestionCount > 0 }
        ?: exams.firstOrNull()

    val topicsForExam = remember(selectedExam?.id, questions) {
        if (selectedExam == null) emptyList()
        else PyqAnalyticsEngine.getTopicsForExam(selectedExam.id, questions)
    }

    var selectedTopic by rememberSaveable(selectedExam?.id, initialTopicName, topicsForExam.size) {
        mutableStateOf(
            initialTopicName?.takeIf { t -> topicsForExam.any { it.first.equals(t, ignoreCase = true) } }
                ?: topicsForExam.firstOrNull()?.first.orEmpty()
        )
    }

    val analytics = remember(selectedExam?.id, selectedTopic, questions) {
        if (selectedExam != null && selectedTopic.isNotBlank()) {
            computeAnalytics(selectedExam, selectedTopic)
        } else null
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("intelligence_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Spacer(Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${selectedExam?.shortName ?: "Exam"} Topic Trends",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Year-wise frequency from verified ${selectedExam?.shortName ?: ""} papers",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {

                // Topic selector chips
                if (topicsForExam.isNotEmpty()) {
                    item {
                        Text(
                            text = "Select Topic (${topicsForExam.size} recorded)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(topicsForExam, key = { it.first }) { (topic, count) ->
                                FilterChip(
                                    selected = topic.equals(selectedTopic, ignoreCase = true),
                                    onClick = { selectedTopic = topic },
                                    label = { Text("$topic ($count)") },
                                    modifier = Modifier.testTag("intel_topic_chip_${topic.lowercase().replace(" ", "_")}")
                                )
                            }
                        }
                    }
                }

                if (selectedExam == null || topicsForExam.isEmpty() || analytics == null) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Analytics,
                            title = "No Verified Historical Papers Yet",
                            subtitle = if (selectedExam != null) {
                                "Historical analysis is unavailable because this dataset does not yet contain verified papers for ${selectedExam.shortName}. Select JEE, GATE, NEET, UPSC, or SSC to inspect verified historical trends."
                            } else {
                                "Select an examination with verified papers to explore deterministic historical trends."
                            }
                        )
                    }
                } else {
                    // Transparent dataset coverage disclaimer
                    item {
                        Surface(
                            color = pyqColors.cobaltContainer,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = "Dataset coverage notice",
                                    tint = pyqColors.onCobaltContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = analytics.coverageNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = pyqColors.onCobaltContainer
                                )
                            }
                        }
                    }

                    // KPI metric row
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatMetricCard(
                                title = "Recorded PYQs",
                                value = analytics.totalRecordedPyqs.toString(),
                                subtitle = "${analytics.availablePapersCount} verified papers",
                                icon = Icons.Rounded.Quiz,
                                accentColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            StatMetricCard(
                                title = "Last Recorded",
                                value = analytics.lastRecordedYear?.toString() ?: "—",
                                subtitle = if (analytics.yearsWithoutRecordedQuestions.isEmpty()) {
                                    "Present in all covered yrs"
                                } else {
                                    "${analytics.yearsWithoutRecordedQuestions.size} yr(s) absent"
                                },
                                icon = Icons.Rounded.CalendarMonth,
                                accentColor = pyqColors.emeraldAccent,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Year-wise frequency bar chart
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.Timeline,
                                        contentDescription = "Year-wise frequency",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Year-wise Recorded Frequency",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "${analytics.examShortName} • ${analytics.subjectName} • ${analytics.topicName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(10.dp))
                                YearlyFrequencyBarChart(frequencies = analytics.yearWiseFrequencies)

                                if (analytics.yearsWithoutRecordedQuestions.isNotEmpty()) {
                                    Spacer(Modifier.height(10.dp))
                                    Surface(
                                        color = pyqColors.amberContainer,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Covered years with 0 recorded questions: ${analytics.yearsWithoutRecordedQuestions.joinToString(", ")}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = pyqColors.onAmberContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Difficulty distribution
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Difficulty Breakdown",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                val total = analytics.totalRecordedPyqs.coerceAtLeast(1)
                                listOf(
                                    Triple("Easy", analytics.difficultyDistribution["Easy"] ?: 0, VerifiedEmerald),
                                    Triple("Medium", analytics.difficultyDistribution["Medium"] ?: 0, WarningAmber),
                                    Triple("Hard", analytics.difficultyDistribution["Hard"] ?: 0, ErrorCoral)
                                ).forEach { (label, count, color) ->
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(label, style = MaterialTheme.typography.labelLarge)
                                            Text(
                                                "$count (${(count * 100) / total}%)",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        LinearProgressIndicator(
                                            progress = { count.toFloat() / total.toFloat() },
                                            color = color,
                                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(8.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Repeated concept tags
                    if (analytics.repeatedConcepts.isNotEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = "Frequently Tested Concepts",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        analytics.repeatedConcepts.forEach { (concept, count) ->
                                            Surface(
                                                color = pyqColors.cobaltContainer,
                                                shape = RoundedCornerShape(999.dp)
                                            ) {
                                                Text(
                                                    text = "$concept • $count",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = pyqColors.onCobaltContainer,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Practice this topic CTA
                    item {
                        Button(
                            onClick = {
                                onPracticeTopic(
                                    PracticeConfig(
                                        examId = analytics.examId,
                                        subjectName = analytics.subjectName.ifBlank { "All Subjects" },
                                        topicName = analytics.topicName,
                                        questionCount = analytics.totalRecordedPyqs.coerceIn(1, 10),
                                        timedMode = false,
                                        immediateFeedback = true,
                                        aiGeneratedMode = false
                                    )
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("intelligence_practice_topic_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Practice topic")
                            Spacer(Modifier.width(8.dp))
                            Text("Practice Verified ${analytics.topicName} PYQs")
                        }
                    }

                    // Related historical questions list
                    item {
                        Text(
                            text = "Recorded Historical Questions (${analytics.relatedClusterQuestions.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    items(analytics.relatedClusterQuestions, key = { it.id }) { q ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("intel_question_${q.id}")
                                .clickable { onOpenQuestion(q, analytics.relatedClusterQuestions) }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        VerificationBadge(
                                            isOfficialVerified = true,
                                            label = "${q.examShortName} ${q.year}"
                                        )
                                        Text(
                                            text = "${q.questionType} • ${q.difficulty}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = q.questionText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    Icons.Rounded.ChevronRight,
                                    contentDescription = "Open question",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }
}
