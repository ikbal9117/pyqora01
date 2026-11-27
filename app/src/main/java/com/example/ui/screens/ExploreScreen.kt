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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Attempt
import com.example.data.model.Exam
import com.example.data.model.PracticeConfig
import com.example.data.model.Question
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.LocalPyqColors
import com.example.ui.theme.PyqSemanticColors

@Composable
fun ExploreScreen(
    exams: List<Exam>,
    questions: List<Question>,
    attempts: List<Attempt>,
    activeExamId: String?,
    activeSubBranch: String? = null,
    initialSubjectFilter: String? = null,
    onChangeExam: () -> Unit,
    onOpenQuestion: (Question, List<Question>) -> Unit,
    onStartChapterPractice: (PracticeConfig) -> Unit,
    onOpenTopicIntelligence: (examId: String, topicName: String) -> Unit
) {
    val pyqColors = LocalPyqColors.current
    val activeExam = remember(exams, activeExamId) {
        exams.firstOrNull { it.id == activeExamId } ?: exams.firstOrNull()
    }
    val examId = activeExam?.id.orEmpty()
    val validBranch = activeSubBranch?.takeIf { b ->
        b.isNotBlank() && (activeExam?.subBranches?.contains(b) == true)
    }
    val examTitle = if (!validBranch.isNullOrBlank()) {
        "${activeExam?.shortName ?: "Exam"} • $validBranch"
    } else {
        activeExam?.shortName ?: "Exam"
    }

    // Strictly scoped to the user's selected exam & sub-branch
    val examQuestions = remember(questions, examId, validBranch) {
        questions.filter { q ->
            val matchExam = examId.isBlank() || q.examId == examId
            val matchBranch = validBranch.isNullOrBlank() ||
                q.subBranch.isNullOrBlank() ||
                q.subBranch.equals(validBranch, ignoreCase = true)
            matchExam && matchBranch
        }
    }
    val solvedIds = remember(attempts, examId) {
        attempts.filter { examId.isBlank() || it.examId == examId }.map { it.questionId }.toSet()
    }

    val subjects = remember(activeExam, examQuestions) {
        (activeExam?.subjects.orEmpty() + examQuestions.map { it.subjectName })
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
    }

    var selectedTab by rememberSaveable(examId) { mutableIntStateOf(0) } // 0 = Subjects, 1 = Years, 2 = Chapters
    var selectedSubject by rememberSaveable(examId, initialSubjectFilter) {
        mutableStateOf(
            initialSubjectFilter?.takeIf { s -> subjects.any { it.equals(s, ignoreCase = true) } }
                ?: subjects.firstOrNull().orEmpty()
        )
    }
    var showAllSubjects by rememberSaveable(examId) { mutableStateOf(false) }
    val visibleSubjects = remember(subjects, showAllSubjects) {
        if (showAllSubjects || subjects.size <= 3) subjects else subjects.take(3)
    }

    var selectedChapterFilter by rememberSaveable(examId) { mutableStateOf<String?>(null) }
    var selectedYearFilter by rememberSaveable(examId) { mutableStateOf<Int?>(null) }
    var searchVisible by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val subjectPopularChapters = remember(examQuestions, selectedSubject, solvedIds) {
        examQuestions
            .filter { selectedSubject.isBlank() || it.subjectName.equals(selectedSubject, ignoreCase = true) }
            .groupBy { it.topicName }
            .map { (topic, list) ->
                ExploreChapterSummary(
                    topicName = topic,
                    subjectName = list.first().subjectName,
                    totalCount = list.size,
                    solvedCount = list.count { it.id in solvedIds },
                    questions = list
                )
            }
            .sortedByDescending { it.totalCount }
    }

    val allExamChapters = remember(examQuestions, solvedIds) {
        examQuestions
            .groupBy { it.topicName }
            .map { (topic, list) ->
                ExploreChapterSummary(
                    topicName = topic,
                    subjectName = list.first().subjectName,
                    totalCount = list.size,
                    solvedCount = list.count { it.id in solvedIds },
                    questions = list
                )
            }
            .sortedByDescending { it.totalCount }
    }

    val yearGroups = remember(examQuestions, solvedIds) {
        examQuestions
            .groupBy { it.year }
            .toSortedMap(compareByDescending { it })
            .map { (yr, list) ->
                YearGroupSummary(
                    year = yr,
                    totalCount = list.size,
                    solvedCount = list.count { it.id in solvedIds },
                    questions = list
                )
            }
    }

    val searchFilteredQuestions = remember(examQuestions, searchQuery) {
        val qLower = searchQuery.trim().lowercase()
        if (qLower.isBlank()) emptyList()
        else examQuestions.filter { q ->
            q.questionText.lowercase().contains(qLower) ||
                q.topicName.lowercase().contains(qLower) ||
                q.subjectName.lowercase().contains(qLower) ||
                q.conceptTags.any { it.lowercase().contains(qLower) } ||
                q.year.toString().contains(qLower)
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
        ) {
            // Top bar: active exam + branch switcher centered, Search icon on right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Spacer(Modifier.size(40.dp))

                Surface(
                    color = Color.Transparent,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onChangeExam)
                        .testTag("explore_change_exam_header")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = examTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Change Exam",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }

                IconButton(
                    onClick = {
                        searchVisible = !searchVisible
                        if (!searchVisible) searchQuery = ""
                    },
                    modifier = Modifier.testTag("explore_search_toggle")
                ) {
                    Icon(
                        imageVector = if (searchVisible) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = "Search PYQs",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            if (searchVisible) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search $examTitle PYQs, chapters, formulas...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("explore_search_input")
                )
            }

            // 3 Clean Tabs: Subjects | Years | Chapters
            TabRow(selectedTabIndex = selectedTab) {
                listOf("Subjects", "Years", "Chapters").forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = {
                            selectedTab = idx
                            selectedChapterFilter = null
                            selectedYearFilter = null
                        },
                        text = { Text(title, fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium) },
                        modifier = Modifier.testTag("explore_tab_$idx")
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Search Results override
                if (searchQuery.isNotBlank()) {
                    item {
                        Text(
                            text = "Matching $examTitle PYQs (${searchFilteredQuestions.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    if (searchFilteredQuestions.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.Search,
                                title = "No matching PYQs",
                                subtitle = "Try a different keyword, formula, or year for $examTitle."
                            )
                        }
                    } else {
                        items(searchFilteredQuestions, key = { it.id }) { q ->
                            ExploreQuestionCard(
                                question = q,
                                solved = q.id in solvedIds,
                                onClick = { onOpenQuestion(q, searchFilteredQuestions) }
                            )
                        }
                    }
                    return@LazyColumn
                }

                if (examQuestions.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.FolderOpen,
                            title = "${activeExam?.name ?: "Exam"} — Dataset Pending Import",
                            subtitle = "Your app is focused on $examTitle (${subjects.take(4).joinToString(", ")}). Verified historical PYQs will appear here as soon as an admin imports official papers.",
                            actionLabel = "Change Exam",
                            onAction = onChangeExam
                        )
                    }
                    return@LazyColumn
                }

                when (selectedTab) {
                    // TAB 0: SUBJECTS (max 3 shown by default, rest behind "See more") + POPULAR CHAPTERS
                    0 -> {
                        itemsIndexed(visibleSubjects, key = { _, subj -> subj }) { index, subj ->
                            val subjQs = examQuestions.filter { it.subjectName.equals(subj, ignoreCase = true) }
                            val subjSolved = subjQs.count { it.id in solvedIds }
                            val ratio = if (subjQs.isNotEmpty()) subjSolved.toFloat() / subjQs.size.toFloat() else 0f
                            val isChosen = subj.equals(selectedSubject, ignoreCase = true)
                            val style = exploreSubjectStyle(subj, index, pyqColors)

                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isChosen) pyqColors.selectedCardBg else MaterialTheme.colorScheme.surface
                                ),
                                border = BorderStroke(
                                    width = if (isChosen) 1.5.dp else 1.dp,
                                    color = if (isChosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        selectedSubject = subj
                                        selectedChapterFilter = null
                                    }
                                    .testTag("explore_subject_card_${subj.lowercase().replace(" ", "_")}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(style.bg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = style.icon,
                                            contentDescription = subj,
                                            tint = style.tint,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = subj,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "${(ratio * 100).toInt()}%",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = style.tint
                                            )
                                        }
                                        Text(
                                            text = "${subjQs.size} Verified PYQs • $subjSolved solved",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        LinearProgressIndicator(
                                            progress = { ratio.coerceIn(0f, 1f) },
                                            color = style.tint,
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
                                        contentDescription = "Select subject",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (subjects.size > 3) {
                            item {
                                OutlinedButton(
                                    onClick = { showAllSubjects = !showAllSubjects },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("explore_subjects_see_more")
                                ) {
                                    Text(
                                        text = if (showAllSubjects) {
                                            "Show fewer subjects"
                                        } else {
                                            "See more (${subjects.size - 3} more subjects)"
                                        },
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Icon(
                                        imageVector = if (showAllSubjects) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        // Popular Chapters section
                        item {
                            Spacer(Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Popular Chapters (${selectedSubject.ifBlank { examTitle }})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { selectedTab = 2 }) {
                                    Text("See All", color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }

                        itemsIndexed(subjectPopularChapters, key = { _, ch -> "${ch.subjectName}_${ch.topicName}" }) { idx, ch ->
                            val highlighted = selectedChapterFilter == ch.topicName
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (highlighted) pyqColors.selectedCardBg else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        selectedChapterFilter = if (highlighted) null else ch.topicName
                                        ch.questions.firstOrNull()?.let { firstQ ->
                                            onOpenQuestion(firstQ, ch.questions)
                                        }
                                    }
                                    .testTag("popular_chapter_${idx + 1}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${idx + 1}. ${ch.topicName}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (highlighted) pyqColors.onCobaltContainer else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${ch.totalCount} PYQs • ${ch.solvedCount} solved",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = { onOpenTopicIntelligence(examId, ch.topicName) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.BarChart,
                                            contentDescription = "Topic intelligence",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = "Open chapter PYQs",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // TAB 1: YEARS
                    1 -> {
                        if (selectedYearFilter != null) {
                            val yrQuestions = examQuestions.filter { it.year == selectedYearFilter }
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "$examTitle $selectedYearFilter (${yrQuestions.size} PYQs)",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    TextButton(onClick = { selectedYearFilter = null }) {
                                        Text("All Years", color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                            items(yrQuestions, key = { it.id }) { q ->
                                ExploreQuestionCard(
                                    question = q,
                                    solved = q.id in solvedIds,
                                    onClick = { onOpenQuestion(q, yrQuestions) }
                                )
                            }
                        } else {
                            items(yearGroups, key = { it.year }) { grp ->
                                val ratio = if (grp.totalCount > 0) grp.solvedCount.toFloat() / grp.totalCount.toFloat() else 0f
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { selectedYearFilter = grp.year }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(pyqColors.cobaltContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = pyqColors.onCobaltContainer)
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "$examTitle ${grp.year} Paper",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "${grp.totalCount} Verified PYQs • ${grp.solvedCount} solved",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(Modifier.height(6.dp))
                                            LinearProgressIndicator(
                                                progress = { ratio.coerceIn(0f, 1f) },
                                                color = pyqColors.emeraldAccent,
                                                trackColor = pyqColors.progressTrack,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(6.dp)
                                                    .clip(RoundedCornerShape(999.dp))
                                            )
                                        }
                                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Open year", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }

                    // TAB 2: ALL CHAPTERS
                    2 -> {
                        itemsIndexed(allExamChapters, key = { _, ch -> "${ch.subjectName}_${ch.topicName}" }) { idx, ch ->
                            val ratio = if (ch.totalCount > 0) ch.solvedCount.toFloat() / ch.totalCount.toFloat() else 0f
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        ch.questions.firstOrNull()?.let { q -> onOpenQuestion(q, ch.questions) }
                                    }
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${idx + 1}. ${ch.topicName}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "${ch.subjectName} • ${ch.solvedCount}/${ch.totalCount} solved",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            IconButton(
                                                onClick = { onOpenTopicIntelligence(examId, ch.topicName) },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(Icons.Rounded.BarChart, contentDescription = "Trends", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                            }
                                            Surface(
                                                color = MaterialTheme.colorScheme.primary,
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable {
                                                        onStartChapterPractice(
                                                            PracticeConfig(
                                                                examId = examId,
                                                                subBranch = validBranch,
                                                                subjectName = ch.subjectName,
                                                                topicName = ch.topicName,
                                                                questionCount = ch.totalCount.coerceIn(1, 10)
                                                            )
                                                        )
                                                    }
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                                ) {
                                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(14.dp))
                                                    Text("Practice", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary)
                                                }
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    LinearProgressIndicator(
                                        progress = { ratio.coerceIn(0f, 1f) },
                                        color = MaterialTheme.colorScheme.primary,
                                        trackColor = pyqColors.progressTrack,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                    )
                                }
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(14.dp)) }
            }
        }
    }
}

@Composable
private fun ExploreQuestionCard(
    question: Question,
    solved: Boolean,
    onClick: () -> Unit
) {
    val pyqColors = LocalPyqColors.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("pyq_item_${question.id}"),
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
                Surface(
                    color = pyqColors.cobaltContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "${question.examShortName} ${question.year} • ${question.subjectName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = pyqColors.onCobaltContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                if (solved) {
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = "Solved",
                        tint = pyqColors.emeraldAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = question.questionText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "${question.topicName} • ${question.questionType} • ${question.difficulty}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private data class ExploreChapterSummary(
    val topicName: String,
    val subjectName: String,
    val totalCount: Int,
    val solvedCount: Int,
    val questions: List<Question>
)

private data class YearGroupSummary(
    val year: Int,
    val totalCount: Int,
    val solvedCount: Int,
    val questions: List<Question>
)

private data class ExploreSubjectStyle(
    val icon: ImageVector,
    val tint: Color,
    val bg: Color
)

private fun exploreSubjectStyle(subject: String, index: Int, colors: PyqSemanticColors): ExploreSubjectStyle {
    val lower = subject.lowercase()
    return when {
        "phys" in lower -> ExploreSubjectStyle(Icons.Rounded.Bolt, colors.onCobaltContainer, colors.cobaltContainer)
        "chem" in lower -> ExploreSubjectStyle(Icons.Rounded.Science, colors.onNeutralAccentContainer, colors.neutralAccentContainer)
        "math" in lower || "quant" in lower -> ExploreSubjectStyle(Icons.Rounded.Functions, colors.onAmberContainer, colors.amberContainer)
        "bio" in lower -> ExploreSubjectStyle(Icons.Rounded.Science, colors.onEmeraldContainer, colors.emeraldContainer)
        else -> when (index % 3) {
            0 -> ExploreSubjectStyle(Icons.Rounded.MenuBook, colors.onCobaltContainer, colors.cobaltContainer)
            1 -> ExploreSubjectStyle(Icons.Rounded.Science, colors.onNeutralAccentContainer, colors.neutralAccentContainer)
            else -> ExploreSubjectStyle(Icons.Rounded.Functions, colors.onEmeraldContainer, colors.emeraldContainer)
        }
    }
}
