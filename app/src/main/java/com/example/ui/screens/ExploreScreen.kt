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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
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
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Attempt
import com.example.data.model.Exam
import com.example.data.model.ExamCatalogHelper
import com.example.data.model.PracticeConfig
import com.example.data.model.Question
import com.example.data.seed.VerifiedCatalogSeed
import com.example.ui.components.CategoryFilterStrip
import com.example.ui.components.CategorySectionHeader
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GraphicalBranchPickerDialog
import com.example.ui.components.GraphicalExamCard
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
    onSelectExamDirectly: (examId: String, branch: String?) -> Unit,
    onBrowseAllExams: () -> Unit,
    onOpenQuestion: (Question, List<Question>) -> Unit,
    onStartChapterPractice: (PracticeConfig) -> Unit,
    onOpenTopicIntelligence: (examId: String, topicName: String) -> Unit
) {
    val pyqColors = LocalPyqColors.current

    val catalogExams = remember(exams) {
        val base = if (exams.isNotEmpty()) exams else VerifiedCatalogSeed.buildExams()
        val ids = base.map { it.id }.toSet()
        val extras = VerifiedCatalogSeed.buildExams().filter { it.id in setOf("class_11_entrance", "class_9_entrance") && it.id !in ids }
        base + extras
    }

    val activeExam = remember(catalogExams, activeExamId) {
        val pid = activeExamId?.trim()
        if (pid.isNullOrBlank()) null else catalogExams.firstOrNull { it.id == pid }
    }

    var branchDialogExam by remember { mutableStateOf<Exam?>(null) }

    // ALL EXAMS CATALOG BROWSER (when user skipped exam selection or clicked "All Exams")
    if (activeExam == null) {
        var selectedCategoryId by rememberSaveable { mutableStateOf<String?>(null) }
        var searchQuery by rememberSaveable { mutableStateOf("") }
        val selectedCategory = remember(selectedCategoryId) {
            ExamCatalogHelper.canonicalCategories.firstOrNull { it.id == selectedCategoryId }
        }
        val availableCategories = remember(catalogExams) {
            ExamCatalogHelper.canonicalCategories.filter { cat ->
                catalogExams.any { ExamCatalogHelper.categoryGroupFor(it) == cat }
            }
        }
        val filteredExams = remember(catalogExams, selectedCategory, searchQuery) {
            val q = searchQuery.trim().lowercase()
            catalogExams.filter { exam ->
                val catOk = selectedCategory == null || ExamCatalogHelper.categoryGroupFor(exam) == selectedCategory
                val qOk = q.isBlank() ||
                    exam.name.lowercase().contains(q) ||
                    exam.shortName.lowercase().contains(q) ||
                    exam.category.lowercase().contains(q)
                catOk && qOk
            }
        }
        val groupedExams = remember(filteredExams) {
            ExamCatalogHelper.canonicalCategories.mapNotNull { cat ->
                val list = filteredExams.filter { ExamCatalogHelper.categoryGroupFor(it) == cat }
                if (list.isEmpty()) null else cat to list
            }
        }
        val questionCountByExam = remember(questions) { questions.groupingBy { it.examId }.eachCount() }

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Explore All Exams",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Browse by category and open any exam archive",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search exam name or category...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    CategoryFilterStrip(
                        categories = availableCategories,
                        selectedCategory = selectedCategory,
                        onSelectCategory = { selectedCategoryId = it?.id }
                    )
                }

                Spacer(Modifier.height(6.dp))

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    groupedExams.forEach { (category, catExams) ->
                        item(key = "exp_cat_hdr_${category.id}") {
                            CategorySectionHeader(group = category, examCount = catExams.size)
                        }
                        catExams.chunked(2).forEachIndexed { rowIdx, pair ->
                            item(key = "exp_cat_row_${category.id}_$rowIdx") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    pair.forEach { exam ->
                                        GraphicalExamCard(
                                            exam = exam,
                                            selected = false,
                                            liveQuestionCount = questionCountByExam[exam.id] ?: exam.verifiedQuestionCount,
                                            onClick = {
                                                val branches = ExamCatalogHelper.resolvedSubBranches(exam)
                                                if (branches.isNotEmpty()) branchDialogExam = exam
                                                else onSelectExamDirectly(exam.id, null)
                                            },
                                            modifier = Modifier.weight(1f),
                                            testTag = "explore_catalog_exam_${exam.id}"
                                        )
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(14.dp)) }
                }
            }
        }

        branchDialogExam?.let { exam ->
            GraphicalBranchPickerDialog(
                exam = exam,
                initialBranch = null,
                onConfirm = { chosenBranch ->
                    branchDialogExam = null
                    onSelectExamDirectly(exam.id, chosenBranch)
                },
                onDismiss = { branchDialogExam = null }
            )
        }
        return
    }

    // FOCUSED EXAM ARCHIVE VIEW
    val examId = activeExam.id
    val resolvedBranches = remember(activeExam) { ExamCatalogHelper.resolvedSubBranches(activeExam) }
    val validBranch = remember(activeSubBranch, resolvedBranches) {
        activeSubBranch?.takeIf { b ->
            b.isNotBlank() && resolvedBranches.any { it.equals(b, ignoreCase = true) }
        }?.let { b -> resolvedBranches.firstOrNull { it.equals(b, ignoreCase = true) } ?: b }
    }
    val examTitle = if (!validBranch.isNullOrBlank()) {
        "${activeExam.shortName} • $validBranch"
    } else {
        activeExam.shortName
    }

    val examQuestions = remember(questions, examId, validBranch) {
        questions.filter { q -> ExamCatalogHelper.matchesExamAndBranch(q, examId, validBranch) }
    }
    val solvedIds = remember(attempts, examId) {
        attempts.filter { it.examId == examId }.map { it.questionId }.toSet()
    }

    // Branch-aware subject list: immediately reflects active exam + active sub-branch with zero duplicates!
    val subjects = remember(activeExam, validBranch, examQuestions) {
        val baseSubjects = ExamCatalogHelper.resolvedSubjects(activeExam, validBranch)
        val qSubjects = examQuestions.map { it.subjectName }
        ExamCatalogHelper.deduplicateSubjects(baseSubjects + qSubjects)
    }

    var selectedTab by rememberSaveable(examId, validBranch) { mutableIntStateOf(0) }
    var openedSubject by rememberSaveable(examId, validBranch, initialSubjectFilter) {
        mutableStateOf(
            initialSubjectFilter
                ?.let { s -> subjects.firstOrNull { ExamCatalogHelper.subjectsMatch(it, s) } }
        )
    }

    // Keep openedSubject synced when navigating from Home subject cards or when Exam/Branch changes
    LaunchedEffect(examId, validBranch, subjects, initialSubjectFilter) {
        val preferred = initialSubjectFilter
            ?.let { s -> subjects.firstOrNull { ExamCatalogHelper.subjectsMatch(it, s) } }
        when {
            preferred != null -> openedSubject = preferred
            openedSubject != null && subjects.none { ExamCatalogHelper.subjectsMatch(it, openedSubject) } ->
                openedSubject = null
        }
    }

    var selectedYearFilter by rememberSaveable(examId, validBranch) { mutableStateOf<Int?>(null) }
    var searchVisible by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    // DIRECT SUBJECT CHAPTERS DRILL-DOWN SCREEN
    val activeOpenedSubject = openedSubject
    if (activeOpenedSubject != null) {
        BackHandler { openedSubject = null }
        val subjectQuestions = remember(examQuestions, activeOpenedSubject) {
            examQuestions.filter { ExamCatalogHelper.subjectsMatch(it.subjectName, activeOpenedSubject) }
        }
        val subjectChapters = remember(activeExam, activeOpenedSubject, subjectQuestions, solvedIds) {
            val chapterNames = ExamCatalogHelper.resolvedChapters(activeExam, activeOpenedSubject, subjectQuestions)
            chapterNames.map { chapterName ->
                val list = subjectQuestions.filter { ExamCatalogHelper.chaptersMatch(it.topicName, chapterName) }
                ExploreChapterSummary(
                    topicName = chapterName,
                    subjectName = activeOpenedSubject,
                    totalCount = list.size,
                    solvedCount = list.count { it.id in solvedIds },
                    questions = list
                )
            }.sortedWith(compareByDescending<ExploreChapterSummary> { it.totalCount }.thenBy { it.topicName.lowercase() })
        }
        val subjectIndex = remember(subjects, activeOpenedSubject) {
            subjects.indexOfFirst { ExamCatalogHelper.subjectsMatch(it, activeOpenedSubject) }.coerceAtLeast(0)
        }
        SubjectChaptersDetailView(
            examId = examId,
            examTitle = examTitle,
            validBranch = validBranch,
            subjectName = activeOpenedSubject,
            subjectIndex = subjectIndex,
            subjectQuestions = subjectQuestions,
            chapters = subjectChapters,
            solvedIds = solvedIds,
            onBack = { openedSubject = null },
            onOpenQuestion = onOpenQuestion,
            onStartPractice = onStartChapterPractice,
            onOpenTopicIntelligence = onOpenTopicIntelligence
        )
        return
    }

    val allExamChapters = remember(activeExam, subjects, examQuestions, solvedIds) {
        subjects.flatMap { subject ->
            val subQuestions = examQuestions.filter { ExamCatalogHelper.subjectsMatch(it.subjectName, subject) }
            val chapterNames = ExamCatalogHelper.resolvedChapters(activeExam, subject, subQuestions)
            chapterNames.map { chapterName ->
                val list = subQuestions.filter { ExamCatalogHelper.chaptersMatch(it.topicName, chapterName) }
                ExploreChapterSummary(
                    topicName = chapterName,
                    subjectName = subject,
                    totalCount = list.size,
                    solvedCount = list.count { it.id in solvedIds },
                    questions = list
                )
            }
        }.sortedWith(compareByDescending<ExploreChapterSummary> { it.totalCount }.thenBy { it.topicName.lowercase() })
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
            // Top bar: Centered active exam title (managed in Profile) + Search toggle on right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Spacer(Modifier.size(48.dp))

                Text(
                    text = examTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("explore_active_exam_title")
                )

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

            TabRow(selectedTabIndex = selectedTab) {
                listOf("Subjects", "Years", "Chapters").forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = {
                            selectedTab = idx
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

                when (selectedTab) {
                    // TAB 0: SUBJECTS — Tap any subject to open all its chapters + mixed/chapter practice directly
                    0 -> {
                        if (subjects.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Rounded.FolderOpen,
                                    title = "No Subjects Configured for $examTitle",
                                    subtitle = "Subjects will appear here once configured. You can switch your Exam or Branch anytime from Profile."
                                )
                            }
                        } else {
                            itemsIndexed(subjects, key = { _, subj -> "${examId}_${validBranch.orEmpty()}_${ExamCatalogHelper.canonicalSubjectKey(subj)}" }) { index, subj ->
                                val subjQs = examQuestions.filter { ExamCatalogHelper.subjectsMatch(it.subjectName, subj) }
                                val subjChaptersCount = ExamCatalogHelper.resolvedChapters(activeExam, subj, subjQs).size
                                val subjSolved = subjQs.count { it.id in solvedIds }
                                val ratio = if (subjQs.isNotEmpty()) subjSolved.toFloat() / subjQs.size.toFloat() else 0f
                                val style = exploreSubjectStyle(subj, index, pyqColors)

                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { openedSubject = subj }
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
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = if (subjQs.isNotEmpty()) "${(ratio * 100).toInt()}%" else "0 PYQs",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (subjQs.isNotEmpty()) style.tint else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = "$subjChaptersCount Chapters • ${subjQs.size} PYQs • $subjSolved solved",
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
                                            contentDescription = "Open $subj chapters",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // TAB 1: YEARS
                    1 -> {
                        if (examQuestions.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Rounded.FolderOpen,
                                    title = "$examTitle — Papers Pending Import",
                                    subtitle = "Verified year-wise papers for $examTitle will appear here once imported. Switch your Exam or Branch anytime from Profile."
                                )
                            }
                        } else if (selectedYearFilter != null) {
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
                        if (allExamChapters.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Rounded.FolderOpen,
                                    title = "$examTitle — Chapters Pending Import",
                                    subtitle = "Chapter-wise PYQs for $examTitle will appear here once imported. Switch your Exam or Branch anytime from Profile."
                                )
                            }
                        } else {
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
                }

                item { Spacer(Modifier.height(14.dp)) }
            }
        }
    }
}

@Composable
private fun SubjectChaptersDetailView(
    examId: String,
    examTitle: String,
    validBranch: String?,
    subjectName: String,
    subjectIndex: Int,
    subjectQuestions: List<Question>,
    chapters: List<ExploreChapterSummary>,
    solvedIds: Set<String>,
    onBack: () -> Unit,
    onOpenQuestion: (Question, List<Question>) -> Unit,
    onStartPractice: (PracticeConfig) -> Unit,
    onOpenTopicIntelligence: (examId: String, topicName: String) -> Unit
) {
    val pyqColors = LocalPyqColors.current
    val style = exploreSubjectStyle(subjectName, subjectIndex, pyqColors)
    var searchVisible by rememberSaveable(subjectName) { mutableStateOf(false) }
    var chapterQuery by rememberSaveable(subjectName) { mutableStateOf("") }

    val subjectSolvedCount = remember(subjectQuestions, solvedIds) {
        subjectQuestions.count { it.id in solvedIds }
    }
    val subjectTotalCount = subjectQuestions.size
    val subjectRatio = if (subjectTotalCount > 0) subjectSolvedCount.toFloat() / subjectTotalCount.toFloat() else 0f
    val subjectPercent = (subjectRatio * 100).toInt()

    val filteredChapters = remember(chapters, chapterQuery) {
        val q = chapterQuery.trim().lowercase()
        if (q.isBlank()) chapters
        else chapters.filter { it.topicName.lowercase().contains(q) }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
        ) {
            // Top bar with Back, Subject Title, and Chapter Search toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("explore_subject_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to Subjects",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = subjectName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$examTitle • ${chapters.size} Chapters",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = {
                        searchVisible = !searchVisible
                        if (!searchVisible) chapterQuery = ""
                    },
                    modifier = Modifier.testTag("explore_subject_search_toggle")
                ) {
                    Icon(
                        imageVector = if (searchVisible) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = "Search chapters",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            if (searchVisible) {
                OutlinedTextField(
                    value = chapterQuery,
                    onValueChange = { chapterQuery = it },
                    placeholder = { Text("Search chapters in $subjectName...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("explore_subject_search_input")
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // TOP OVERALL MIXED ALL-CHAPTERS PRACTICE CARD
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(style.bg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = style.icon,
                                        contentDescription = subjectName,
                                        tint = style.tint,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "All Chapters Mixed Practice",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "$subjectSolvedCount/$subjectTotalCount PYQs completed across ${chapters.size} chapter(s)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    color = style.bg,
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = "$subjectPercent%",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = style.tint,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            LinearProgressIndicator(
                                progress = { subjectRatio.coerceIn(0f, 1f) },
                                color = style.tint,
                                trackColor = pyqColors.progressTrack,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )

                            Button(
                                onClick = {
                                    onStartPractice(
                                        PracticeConfig(
                                            examId = examId,
                                            subBranch = validBranch,
                                            subjectName = subjectName,
                                            topicName = "All chapters",
                                            questionCount = 0,
                                            immediateFeedback = true
                                        )
                                    )
                                },
                                enabled = subjectTotalCount > 0,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("subject_practice_all_mixed_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shuffle,
                                    contentDescription = "Practice All Chapters Mixed",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Practice All Chapters (Mixed)",
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                // CHAPTER-WISE LIST HEADER
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Chapter-wise Practice (${filteredChapters.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Practice or Study PYQs",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (filteredChapters.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.FolderOpen,
                            title = if (chapterQuery.isNotBlank()) {
                                "No Matching Chapters"
                            } else {
                                "No PYQs Yet for $subjectName"
                            },
                            subtitle = if (chapterQuery.isNotBlank()) {
                                "Try a different keyword to find a chapter in $subjectName."
                            } else {
                                "Chapters and verified PYQs for $subjectName will appear here once uploaded."
                            }
                        )
                    }
                } else {
                    itemsIndexed(filteredChapters, key = { _, ch -> "${ch.subjectName}_${ch.topicName}" }) { idx, ch ->
                        val ratio = if (ch.totalCount > 0) ch.solvedCount.toFloat() / ch.totalCount.toFloat() else 0f
                        val pct = (ratio * 100).toInt()
                        val isComplete = ch.totalCount > 0 && ch.solvedCount >= ch.totalCount

                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("subject_chapter_card_${idx + 1}")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${idx + 1}. ${ch.topicName}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = "${ch.solvedCount} of ${ch.totalCount} PYQs practiced",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Surface(
                                            color = if (isComplete) pyqColors.emeraldContainer else pyqColors.cobaltContainer,
                                            shape = RoundedCornerShape(999.dp)
                                        ) {
                                            Text(
                                                text = "$pct%",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isComplete) pyqColors.onEmeraldContainer else pyqColors.onCobaltContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { onOpenTopicIntelligence(examId, ch.topicName) },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.BarChart,
                                                contentDescription = "Chapter trends",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                // Chapter Completion Progress Bar
                                LinearProgressIndicator(
                                    progress = { ratio.coerceIn(0f, 1f) },
                                    color = if (isComplete) pyqColors.emeraldAccent else MaterialTheme.colorScheme.primary,
                                    trackColor = pyqColors.progressTrack,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                )

                                // Two Learning Options: Chapter-wise Practice + Study PYQs
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            onStartPractice(
                                                PracticeConfig(
                                                    examId = examId,
                                                    subBranch = validBranch,
                                                    subjectName = ch.subjectName,
                                                    topicName = ch.topicName,
                                                    questionCount = 0,
                                                    immediateFeedback = true
                                                )
                                            )
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .testTag("subject_chapter_practice_${idx + 1}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = "Practice chapter",
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Practice", fontWeight = FontWeight.SemiBold)
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            ch.questions.firstOrNull()?.let { firstQ ->
                                                onOpenQuestion(firstQ, ch.questions)
                                            }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .testTag("subject_chapter_study_${idx + 1}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MenuBook,
                                            contentDescription = "Study chapter PYQs",
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Study PYQs", fontWeight = FontWeight.SemiBold)
                                    }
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
        "phys" in lower || "electric" in lower || "power" in lower || "circuit" in lower ->
            ExploreSubjectStyle(Icons.Rounded.Bolt, colors.onCobaltContainer, colors.cobaltContainer)
        "chem" in lower ->
            ExploreSubjectStyle(Icons.Rounded.Science, colors.onNeutralAccentContainer, colors.neutralAccentContainer)
        "math" in lower || "quant" in lower || "algo" in lower ->
            ExploreSubjectStyle(Icons.Rounded.Functions, colors.onAmberContainer, colors.amberContainer)
        "bio" in lower ->
            ExploreSubjectStyle(Icons.Rounded.Science, colors.onEmeraldContainer, colors.emeraldContainer)
        else -> when (index % 3) {
            0 -> ExploreSubjectStyle(Icons.Rounded.MenuBook, colors.onCobaltContainer, colors.cobaltContainer)
            1 -> ExploreSubjectStyle(Icons.Rounded.Science, colors.onNeutralAccentContainer, colors.neutralAccentContainer)
            else -> ExploreSubjectStyle(Icons.Rounded.Functions, colors.onEmeraldContainer, colors.emeraldContainer)
        }
    }
}
