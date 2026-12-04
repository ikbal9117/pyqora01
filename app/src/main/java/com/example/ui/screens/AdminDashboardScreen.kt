package com.example.ui.screens

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Dataset
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminImport
import com.example.data.model.Exam
import com.example.data.model.ExamCatalogHelper
import com.example.data.model.Question
import com.example.data.model.QuestionReport
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.LocalPyqColors
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.WarningAmber
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminDashboardScreen(
    isAdmin: Boolean,
    isBusy: Boolean,
    pdfImportProgress: String?,
    exams: List<Exam>,
    allQuestions: List<Question>,
    imports: List<AdminImport>,
    reports: List<QuestionReport>,
    onSeedCatalog: () -> Unit,
    onImportPdfPaper: (pdfUri: Uri, fileName: String, exam: Exam, subBranch: String?, year: Int, shift: String, maxPages: Int, questionTypeOverride: String?) -> Unit,
    onStageQuestion: (Question) -> Unit,
    onBulkImportJson: (exam: Exam, subBranch: String?, jsonPayload: String, sourceName: String, questionTypeOverride: String?) -> Unit,
    onBulkImportNormalText: (exam: Exam, subBranch: String?, year: Int, subject: String, topic: String, rawText: String, sourceName: String, questionTypeOverride: String?) -> Unit,
    onSaveCustomExam: (examId: String?, name: String, shortName: String, category: String, description: String, subjects: List<String>, subBranches: List<String>, language: String) -> Unit,
    onUpdateExamSubBranches: (examId: String, subBranches: List<String>) -> Unit,
    onUpdateExamSubjects: (exam: Exam, branch: String?, subjects: List<String>) -> Unit,
    onUpdateExamSubjectChapters: (exam: Exam, subjectName: String, chapters: List<String>) -> Unit,
    onDeleteExam: (examId: String) -> Unit,
    onSetVerificationStatus: (questionId: String, status: String) -> Unit,
    onUpdateQuestionType: (questionId: String, newType: String) -> Unit,
    onApproveAllPending: () -> Unit,
    onDeleteQuestionsBulk: (questionIds: List<String>) -> Unit,
    onResolveReport: (reportId: String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val pyqColors = LocalPyqColors.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0=Review & Manage, 1=Import, 2=Exams, 3=Coverage
    var statusFilter by rememberSaveable { mutableStateOf("all") }
    var reviewExamIdFilter by rememberSaveable { mutableStateOf("") } // "" = All Exams
    var reviewSubjectFilter by rememberSaveable { mutableStateOf("All Subjects") }
    var reviewYearFilter by rememberSaveable { mutableStateOf("All Years") }
    var reviewChapterFilter by rememberSaveable { mutableStateOf("All Chapters") }
    var reviewBadFormatOnly by rememberSaveable { mutableStateOf(false) }
    var reviewSearchQuery by rememberSaveable { mutableStateOf("") }
    var selectedQuestionIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var confirmBulkDeleteIds by remember { mutableStateOf<List<String>?>(null) }

    // Import tab shared Target Exam + Sub-Branch + Mode state
    var selectedExamId by rememberSaveable(exams.size) { mutableStateOf(exams.firstOrNull()?.id ?: "jee_main") }
    val targetExam = exams.firstOrNull { it.id == selectedExamId }
    val targetBranches = remember(targetExam) { ExamCatalogHelper.resolvedSubBranches(targetExam) }
    var selectedSubBranch by rememberSaveable(selectedExamId) {
        mutableStateOf(targetBranches.firstOrNull().orEmpty())
    }
    val targetResolvedSubjects = remember(targetExam, selectedSubBranch) {
        ExamCatalogHelper.resolvedSubjects(targetExam, selectedSubBranch.takeIf { it.isNotBlank() })
    }
    var importMode by rememberSaveable { mutableIntStateOf(0) } // 0=Normal Text, 1=JSON, 2=PDF, 3=Single

    // Normal Text Importer state
    var textYear by rememberSaveable { mutableStateOf("2024") }
    var textSubject by rememberSaveable(selectedExamId, selectedSubBranch) {
        mutableStateOf(targetResolvedSubjects.firstOrNull() ?: "General")
    }
    var textTopic by rememberSaveable { mutableStateOf("General") }
    var textSource by rememberSaveable { mutableStateOf("PYQ Normal Text Paste") }
    var rawNormalText by rememberSaveable {
        mutableStateOf(
            """Q1. Which data structure uses LIFO (Last In First Out) order?
A) Queue
B) Stack
C) Linked List
D) Heap
Ans: B
Exp: A stack pushes and pops elements from the top (LIFO).

प्रश्न 2. भारत का संविधान कब लागू हुआ था?
A) 15 अगस्त 1947
B) 26 नवम्बर 1949
C) 26 जनवरी 1950
D) 2 अक्टूबर 1950
उत्तर: C
व्याख्या: भारत का संविधान 26 जनवरी 1950 को पूर्ण रूप से लागू हुआ।"""
        )
    }

    // PDF Upload state
    var pdfYear by rememberSaveable { mutableStateOf("2024") }
    var pdfShift by rememberSaveable { mutableStateOf("Official Paper") }
    var pdfMaxPages by rememberSaveable { mutableIntStateOf(15) }

    // Upload Question Type selection ("AUTO", "MCQ", "MSQ", "NUMERICAL" [NAT], "TEXT")
    var uploadQuestionType by rememberSaveable { mutableStateOf("AUTO") }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null && targetExam != null) {
            val fileName = resolveFileName(context, uri) ?: "${targetExam.shortName}_${pdfYear}_PYQ.pdf"
            onImportPdfPaper(
                uri,
                fileName,
                targetExam,
                selectedSubBranch.takeIf { it.isNotBlank() },
                pdfYear.toIntOrNull() ?: 2024,
                pdfShift.trim().ifBlank { "Official Paper" },
                pdfMaxPages,
                uploadQuestionType.takeIf { it != "AUTO" }
            )
        }
    }

    // Full JSON File Upload state
    var importSource by rememberSaveable { mutableStateOf("Official Exam Paper JSON") }
    var selectedJsonFileName by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedJsonContent by remember { mutableStateOf<String?>(null) }
    var selectedJsonQuestionCount by rememberSaveable { mutableIntStateOf(0) }
    var jsonFileError by rememberSaveable { mutableStateOf<String?>(null) }

    val jsonFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val fileName = resolveFileName(context, uri) ?: "questions.json"
            selectedJsonFileName = fileName
            jsonFileError = null
            try {
                val raw = context.contentResolver.openInputStream(uri)
                    ?.bufferedReader()
                    ?.use { it.readText() }
                    .orEmpty()
                if (raw.isBlank()) {
                    selectedJsonContent = null
                    selectedJsonQuestionCount = 0
                    jsonFileError = "The selected JSON file is empty."
                } else {
                    val root = JSONTokener(raw.trim()).nextValue()
                    val arr = when (root) {
                        is JSONArray -> root
                        is JSONObject -> root.optJSONArray("questions")
                            ?: root.optJSONArray("data")
                            ?: root.optJSONArray("items")
                            ?: throw IllegalArgumentException("JSON object must contain a \"questions\" array.")
                        else -> throw IllegalArgumentException("JSON file must contain an array [...] or {\"questions\": [...]}.")
                    }
                    var validCount = 0
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val stem = obj.optString("questionText", obj.optString("question", "")).trim()
                        if (stem.length >= 6) validCount++
                    }
                    if (validCount == 0) {
                        selectedJsonContent = null
                        selectedJsonQuestionCount = 0
                        jsonFileError = "No valid questions found in this JSON file."
                    } else {
                        selectedJsonContent = raw
                        selectedJsonQuestionCount = validCount
                        if (importSource == "Official Exam Paper JSON" || importSource.isBlank()) {
                            importSource = fileName.removeSuffix(".json").removeSuffix(".JSON")
                        }
                    }
                }
            } catch (e: Exception) {
                selectedJsonContent = null
                selectedJsonQuestionCount = 0
                jsonFileError = e.localizedMessage ?: "Could not parse the selected JSON file."
            }
        }
    }

    // Manual Single Question state
    var manualYear by rememberSaveable { mutableStateOf("2024") }
    var manualSubject by rememberSaveable(selectedExamId, selectedSubBranch) {
        mutableStateOf(targetResolvedSubjects.firstOrNull() ?: "Physics")
    }
    LaunchedEffect(selectedExamId, selectedSubBranch, targetResolvedSubjects) {
        val firstSubj = targetResolvedSubjects.firstOrNull()
        if (!firstSubj.isNullOrBlank()) {
            if (targetResolvedSubjects.none { it.equals(textSubject, ignoreCase = true) }) {
                textSubject = firstSubj
            }
            if (targetResolvedSubjects.none { it.equals(manualSubject, ignoreCase = true) }) {
                manualSubject = firstSubj
            }
        }
    }
    var manualTopic by rememberSaveable { mutableStateOf("Mechanics") }
    var manualQuestionType by rememberSaveable { mutableStateOf("MCQ") } // MCQ, MSQ, NUMERICAL (NAT), TEXT
    var manualStem by rememberSaveable { mutableStateOf("") }
    var manualOptions by rememberSaveable { mutableStateOf("A) \nB) \nC) \nD) ") }
    var manualAnswer by rememberSaveable { mutableStateOf("A") }
    var manualSolution by rememberSaveable { mutableStateOf("") }
    var manualSource by rememberSaveable { mutableStateOf("Official Examination Paper") }

    // Exams & Sub-Branches Manager state
    var newExamName by rememberSaveable { mutableStateOf("") }
    var newExamShortName by rememberSaveable { mutableStateOf("") }
    var newExamCategory by rememberSaveable { mutableStateOf("Engineering") }
    var newExamLanguage by rememberSaveable { mutableStateOf("English") } // English | Hindi | Bilingual
    var newExamDescription by rememberSaveable { mutableStateOf("") }
    var newExamSubjectsCsv by rememberSaveable { mutableStateOf("General Studies, Reasoning, Mathematics") }
    var newExamSubBranchesCsv by rememberSaveable { mutableStateOf("") }
    var examPendingDelete by remember { mutableStateOf<Exam?>(null) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxSize()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Spacer(Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "PYQora Admin Panel",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Manage exams, Hindi papers, sub-branches, Normal Text/JSON/PDF imports.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!isAdmin) {
                Box(modifier = Modifier.padding(16.dp)) {
                    EmptyStateCard(
                        icon = Icons.Rounded.Security,
                        title = "Admin Role Required",
                        subtitle = "This console is restricted by Firestore security rules to verified platform administrators."
                    )
                }
                return@Column
            }

            val pendingTotal = allQuestions.count { it.verificationStatus == "pending_review" }
            TabRow(selectedTabIndex = selectedTab) {
                listOf(
                    if (pendingTotal > 0) "Review ($pendingTotal)" else "Review",
                    "Import",
                    "Exams",
                    "Coverage"
                ).forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(label, maxLines = 1, style = MaterialTheme.typography.labelLarge) },
                        modifier = Modifier.testTag("admin_tab_$idx")
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (selectedTab) {
                    // TAB 0: REVIEW, FILTER & BULK REMOVE QUESTIONS
                    0 -> {
                        val examScopedForFilters = if (reviewExamIdFilter.isBlank()) allQuestions
                        else allQuestions.filter { it.examId == reviewExamIdFilter }

                        val reviewExamObj = exams.firstOrNull { it.id == reviewExamIdFilter }
                        val reviewSubjectOptions = listOf("All Subjects") + ExamCatalogHelper.deduplicateSubjects(
                            (if (reviewExamObj != null) ExamCatalogHelper.resolvedSubjects(reviewExamObj, null) else emptyList()) +
                                examScopedForFilters.map { it.subjectName }
                        )
                        val activeSubjectFilter = if (reviewSubjectFilter != "All Subjects" &&
                            reviewSubjectOptions.any { ExamCatalogHelper.subjectsMatch(it, reviewSubjectFilter) }
                        ) reviewSubjectFilter else "All Subjects"

                        val subjectScopedForFilters = if (activeSubjectFilter == "All Subjects") examScopedForFilters
                        else examScopedForFilters.filter { ExamCatalogHelper.subjectsMatch(it.subjectName, activeSubjectFilter) }

                        val reviewYearOptions = listOf("All Years") + subjectScopedForFilters
                            .map { it.year }
                            .distinct()
                            .sortedDescending()
                            .map { it.toString() }
                        val activeYearFilter = if (reviewYearFilter in reviewYearOptions) reviewYearFilter else "All Years"

                        val reviewChapterOptions = listOf("All Chapters") + ExamCatalogHelper.deduplicateChapters(
                            (if (reviewExamObj != null) {
                                ExamCatalogHelper.resolvedChapters(
                                    reviewExamObj,
                                    activeSubjectFilter.takeIf { it != "All Subjects" },
                                    subjectScopedForFilters
                                )
                            } else {
                                subjectScopedForFilters.map { it.topicName }
                            })
                        ).sorted()
                        val activeChapterFilter = if (reviewChapterFilter != "All Chapters" &&
                            reviewChapterOptions.any { ExamCatalogHelper.chaptersMatch(it, reviewChapterFilter) }
                        ) reviewChapterFilter else "All Chapters"

                        val baseFiltered = allQuestions.filter { q ->
                            val statusOk = statusFilter == "all" || q.verificationStatus == statusFilter
                            val examOk = reviewExamIdFilter.isBlank() || q.examId == reviewExamIdFilter
                            val subjectOk = activeSubjectFilter == "All Subjects" ||
                                ExamCatalogHelper.subjectsMatch(q.subjectName, activeSubjectFilter)
                            val yearOk = activeYearFilter == "All Years" || q.year.toString() == activeYearFilter
                            val chapterOk = activeChapterFilter == "All Chapters" ||
                                ExamCatalogHelper.chaptersMatch(q.topicName, activeChapterFilter)
                            val searchOk = reviewSearchQuery.isBlank() ||
                                q.questionText.contains(reviewSearchQuery.trim(), ignoreCase = true) ||
                                q.topicName.contains(reviewSearchQuery.trim(), ignoreCase = true) ||
                                q.subjectName.contains(reviewSearchQuery.trim(), ignoreCase = true)
                            statusOk && examOk && subjectOk && yearOk && chapterOk && searchOk
                        }
                        val badFormatCountInBase = baseFiltered.count { ExamCatalogHelper.formatIssueReason(it) != null }
                        val filtered = if (reviewBadFormatOnly) {
                            baseFiltered.filter { ExamCatalogHelper.formatIssueReason(it) != null }
                        } else baseFiltered

                        val existingIdsSet = allQuestions.map { it.id }.toSet()
                        val validSelectedIds = selectedQuestionIds.intersect(existingIdsSet)
                        val selectedInFilteredCount = filtered.count { it.id in validSelectedIds }

                        // Status Filter Row
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(listOf("all", "pending_review", "verified", "draft", "rejected"), key = { it }) { status ->
                                    val count = if (status == "all") allQuestions.size
                                    else allQuestions.count { it.verificationStatus == status }
                                    val labelText = if (status == "all") "All ($count)" else "$status ($count)"
                                    FilterChip(
                                        selected = statusFilter == status,
                                        onClick = { statusFilter = status },
                                        label = { Text(labelText) },
                                        modifier = Modifier.testTag("admin_filter_$status")
                                    )
                                }
                            }
                        }

                        // Multi-Filter Card (Exam, Subject, Year, Chapter, Bad Format)
                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Rounded.FilterList,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = "Filter by Exam, Subject, Year & Chapter",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        if (reviewExamIdFilter.isNotBlank() || activeSubjectFilter != "All Subjects" ||
                                            activeYearFilter != "All Years" || activeChapterFilter != "All Chapters" ||
                                            reviewBadFormatOnly || reviewSearchQuery.isNotBlank()
                                        ) {
                                            TextButton(
                                                onClick = {
                                                    reviewExamIdFilter = ""
                                                    reviewSubjectFilter = "All Subjects"
                                                    reviewYearFilter = "All Years"
                                                    reviewChapterFilter = "All Chapters"
                                                    reviewBadFormatOnly = false
                                                    reviewSearchQuery = ""
                                                }
                                            ) {
                                                Text("Reset")
                                            }
                                        }
                                    }

                                    // Row 1: Exam + Subject dropdowns
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        val examDisplayOptions = listOf("All Exams") + exams.map { it.shortName }
                                        val currentExamLabel = reviewExamObj?.shortName ?: "All Exams"
                                        AdminFilterDropdown(
                                            label = "Exam",
                                            selected = currentExamLabel,
                                            options = examDisplayOptions,
                                            onSelect = { chosen ->
                                                reviewExamIdFilter = if (chosen == "All Exams") ""
                                                else exams.firstOrNull { it.shortName == chosen }?.id.orEmpty()
                                                reviewSubjectFilter = "All Subjects"
                                                reviewYearFilter = "All Years"
                                                reviewChapterFilter = "All Chapters"
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("admin_review_exam_filter")
                                        )
                                        AdminFilterDropdown(
                                            label = "Subject",
                                            selected = activeSubjectFilter,
                                            options = reviewSubjectOptions,
                                            onSelect = { chosen ->
                                                reviewSubjectFilter = chosen
                                                reviewChapterFilter = "All Chapters"
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("admin_review_subject_filter")
                                        )
                                    }

                                    // Row 2: Year + Chapter dropdowns
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        AdminFilterDropdown(
                                            label = "Year",
                                            selected = activeYearFilter,
                                            options = reviewYearOptions,
                                            onSelect = { reviewYearFilter = it },
                                            modifier = Modifier
                                                .weight(0.85f)
                                                .testTag("admin_review_year_filter")
                                        )
                                        AdminFilterDropdown(
                                            label = "Chapter",
                                            selected = activeChapterFilter,
                                            options = reviewChapterOptions,
                                            onSelect = { reviewChapterFilter = it },
                                            modifier = Modifier
                                                .weight(1.15f)
                                                .testTag("admin_review_chapter_filter")
                                        )
                                    }

                                    // Row 3: Search + Bad Format Only toggle
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedTextField(
                                            value = reviewSearchQuery,
                                            onValueChange = { reviewSearchQuery = it },
                                            placeholder = { Text("Search text...") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("admin_review_search_input")
                                        )
                                        FilterChip(
                                            selected = reviewBadFormatOnly,
                                            onClick = { reviewBadFormatOnly = !reviewBadFormatOnly },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Rounded.WarningAmber,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            label = { Text("Bad Format ($badFormatCountInBase)") },
                                            modifier = Modifier.testTag("admin_review_bad_format_filter")
                                        )
                                    }
                                }
                            }
                        }

                        // Multi-Select Bulk Delete Toolbar
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (validSelectedIds.isNotEmpty()) pyqColors.coralContainer else pyqColors.subtleSurface,
                                border = BorderStroke(
                                    1.dp,
                                    if (validSelectedIds.isNotEmpty()) ErrorCoral.copy(alpha = 0.5f)
                                    else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Showing ${filtered.size} matching • ${validSelectedIds.size} selected",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (validSelectedIds.isNotEmpty()) {
                                            TextButton(
                                                onClick = { selectedQuestionIds = emptySet() },
                                                modifier = Modifier.testTag("admin_clear_selection_btn")
                                            ) {
                                                Text("Clear")
                                            }
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        val allFilteredSelected = filtered.isNotEmpty() && selectedInFilteredCount == filtered.size
                                        OutlinedButton(
                                            onClick = {
                                                selectedQuestionIds = if (allFilteredSelected) {
                                                    validSelectedIds - filtered.map { it.id }.toSet()
                                                } else {
                                                    validSelectedIds + filtered.map { it.id }
                                                }
                                            },
                                            enabled = filtered.isNotEmpty() && !isBusy,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("admin_select_all_filtered_btn")
                                        ) {
                                            Icon(Icons.Rounded.SelectAll, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = if (allFilteredSelected) "Deselect (${filtered.size})" else "Select All (${filtered.size})",
                                                maxLines = 1
                                            )
                                        }
                                        Button(
                                            onClick = { confirmBulkDeleteIds = validSelectedIds.toList() },
                                            enabled = validSelectedIds.isNotEmpty() && !isBusy,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = ErrorCoral,
                                                contentColor = Color.White
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("admin_delete_selected_btn")
                                        ) {
                                            Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Delete (${validSelectedIds.size})", fontWeight = FontWeight.Bold, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }

                        if (statusFilter == "pending_review" && filtered.isNotEmpty()) {
                            item {
                                Button(
                                    onClick = onApproveAllPending,
                                    enabled = !isBusy,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = VerifiedEmerald,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("admin_approve_all_button")
                                ) {
                                    Icon(Icons.Rounded.DoneAll, contentDescription = "Approve all pending")
                                    Spacer(Modifier.width(8.dp))
                                    Text("Approve & Publish All Pending", fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        if (filtered.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Rounded.Dataset,
                                    title = "No Matching Questions",
                                    subtitle = "Adjust the Exam, Subject, Year, Chapter, or Status filters above."
                                )
                            }
                        } else {
                            items(filtered, key = { it.id }) { q ->
                                val isChecked = q.id in validSelectedIds
                                val formatIssue = ExamCatalogHelper.formatIssueReason(q)
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(
                                        width = if (isChecked) 1.5.dp else 1.dp,
                                        color = if (isChecked) ErrorCoral else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Checkbox(
                                                checked = isChecked,
                                                onCheckedChange = { checked ->
                                                    selectedQuestionIds = if (checked) validSelectedIds + q.id
                                                    else validSelectedIds - q.id
                                                },
                                                modifier = Modifier.testTag("admin_select_q_${q.id}")
                                            )
                                            val branchSuffix = if (!q.subBranch.isNullOrBlank()) " (${q.subBranch})" else ""
                                            val qTypeLabel = if (q.questionType == "NUMERICAL") "NAT" else q.questionType
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${q.examShortName}$branchSuffix ${q.year} • ${q.subjectName} • ${q.topicName}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = "${q.verificationStatus.uppercase()} • $qTypeLabel",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = when (q.verificationStatus) {
                                                        "verified" -> VerifiedEmerald
                                                        "rejected" -> ErrorCoral
                                                        else -> WarningAmber
                                                    },
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            IconButton(
                                                onClick = { confirmBulkDeleteIds = listOf(q.id) },
                                                enabled = !isBusy,
                                                modifier = Modifier.testTag("admin_delete_q_${q.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Delete question",
                                                    tint = ErrorCoral
                                                )
                                            }
                                        }
                                        if (formatIssue != null) {
                                            Surface(
                                                color = pyqColors.amberContainer,
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.WarningAmber,
                                                        contentDescription = null,
                                                        tint = pyqColors.onAmberContainer,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Text(
                                                        text = "Format Issue: $formatIssue",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = pyqColors.onAmberContainer
                                                    )
                                                }
                                            }
                                        }
                                        Text(q.questionText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                        if (q.options.isNotEmpty()) {
                                            Text(
                                                text = q.options.joinToString("  |  "),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = "Key: ${q.officialAnswer} • Source: ${q.sourceReference.ifBlank { "Unspecified" }}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        // 1-tap Question Type switcher so admin can fix MCQ / MSQ / NAT / Text anytime
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            listOf(
                                                "MCQ" to "MCQ",
                                                "MSQ" to "MSQ",
                                                "NUMERICAL" to "NAT",
                                                "TEXT" to "Text"
                                            ).forEach { (typeCode, typeLabel) ->
                                                FilterChip(
                                                    selected = q.questionType == typeCode,
                                                    onClick = {
                                                        if (q.questionType != typeCode) {
                                                            onUpdateQuestionType(q.id, typeCode)
                                                        }
                                                    },
                                                    enabled = !isBusy,
                                                    label = { Text(typeLabel, style = MaterialTheme.typography.labelSmall) },
                                                    modifier = Modifier.testTag("admin_qtype_${q.id}_${typeCode.lowercase()}")
                                                )
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (q.verificationStatus != "verified") {
                                                Button(
                                                    onClick = { onSetVerificationStatus(q.id, "verified") },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = VerifiedEmerald,
                                                        contentColor = Color.White
                                                    ),
                                                    modifier = Modifier.testTag("admin_approve_${q.id}")
                                                ) {
                                                    Icon(Icons.Rounded.Check, contentDescription = "Approve", modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Approve")
                                                }
                                            }
                                            if (q.verificationStatus != "rejected") {
                                                OutlinedButton(
                                                    onClick = { onSetVerificationStatus(q.id, "rejected") },
                                                    modifier = Modifier.testTag("admin_reject_${q.id}")
                                                ) {
                                                    Icon(Icons.Rounded.Close, contentDescription = "Reject", modifier = Modifier.size(16.dp), tint = ErrorCoral)
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Reject", color = ErrorCoral)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // TAB 1: MULTIPLE IMPORT OPTIONS (Normal Text | JSON | PDF | Single)
                    1 -> {
                        item {
                            Text(
                                text = "1. Select Target Examination",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(exams, key = { it.id }) { exam ->
                                    FilterChip(
                                        selected = exam.id == selectedExamId,
                                        onClick = {
                                            selectedExamId = exam.id
                                            val branches = ExamCatalogHelper.resolvedSubBranches(exam)
                                            val firstBranch = branches.firstOrNull().orEmpty()
                                            selectedSubBranch = firstBranch
                                            val firstSubject = ExamCatalogHelper.resolvedSubjects(
                                                exam,
                                                firstBranch.takeIf { it.isNotBlank() }
                                            ).firstOrNull() ?: "General"
                                            textSubject = firstSubject
                                            manualSubject = firstSubject
                                        },
                                        label = {
                                            Text(
                                                if (exam.language == "Hindi") "${exam.shortName} (हिंदी)"
                                                else exam.shortName
                                            )
                                        }
                                    )
                                }
                            }
                        }

                        if (targetExam != null && targetBranches.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Sub-Branch for ${targetExam.shortName}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Spacer(Modifier.height(6.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    item {
                                        FilterChip(
                                            selected = selectedSubBranch.isBlank(),
                                            onClick = { selectedSubBranch = "" },
                                            label = { Text("All / Common") }
                                        )
                                    }
                                    items(targetBranches, key = { it }) { branch ->
                                        FilterChip(
                                            selected = selectedSubBranch == branch,
                                            onClick = { selectedSubBranch = branch },
                                            label = { Text(branch) }
                                        )
                                    }
                                }
                            }
                        }

                        // Import Method Selector
                        item {
                            Text(
                                text = "2. Choose Upload Method",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Normal Text", "JSON File", "PDF Auto-Extract", "Single Question").forEachIndexed { idx, label ->
                                    item(key = idx) {
                                        FilterChip(
                                            selected = importMode == idx,
                                            onClick = { importMode = idx },
                                            label = { Text(label) },
                                            modifier = Modifier.testTag("admin_import_mode_$idx")
                                        )
                                    }
                                }
                            }
                        }

                        when (importMode) {
                            // MODE 0: NORMAL TEXT BULK PASTE (Supports English & Hindi)
                            0 -> {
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
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Rounded.TextFields, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = "Normal Text Bulk Importer (English / हिंदी)",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                            Text(
                                                text = "Paste multiple questions separated by blank lines using Q1. / प्रश्न 1., A)-D), Ans:/उत्तर:, Exp:/व्याख्या:.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                OutlinedTextField(
                                                    value = textYear,
                                                    onValueChange = { textYear = it.filter { c -> c.isDigit() }.take(4) },
                                                    label = { Text("Year") },
                                                    singleLine = true,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                OutlinedTextField(
                                                    value = textSubject,
                                                    onValueChange = { textSubject = it },
                                                    label = { Text("Subject") },
                                                    singleLine = true,
                                                    modifier = Modifier.weight(1.6f)
                                                )
                                            }
                                            if (targetResolvedSubjects.isNotEmpty()) {
                                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    items(targetResolvedSubjects, key = { "txt_$it" }) { subj ->
                                                        AssistChip(
                                                            onClick = { textSubject = subj },
                                                            label = { Text(subj) }
                                                        )
                                                    }
                                                }
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                OutlinedTextField(
                                                    value = textTopic,
                                                    onValueChange = { textTopic = it },
                                                    label = { Text("Chapter / Topic") },
                                                    singleLine = true,
                                                    modifier = Modifier.weight(1.2f)
                                                )
                                                OutlinedTextField(
                                                    value = textSource,
                                                    onValueChange = { textSource = it },
                                                    label = { Text("Source Label") },
                                                    singleLine = true,
                                                    modifier = Modifier.weight(1.4f)
                                                )
                                            }
                                            QuestionTypeUploadSelector(
                                                selectedType = uploadQuestionType,
                                                includeAuto = true,
                                                onSelectType = { uploadQuestionType = it },
                                                tagPrefix = "admin_text_qtype"
                                            )
                                            OutlinedTextField(
                                                value = rawNormalText,
                                                onValueChange = { rawNormalText = it },
                                                label = { Text("Paste Questions (Normal Text)") },
                                                minLines = 6,
                                                maxLines = 12,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("admin_normal_text_input")
                                            )
                                            Button(
                                                onClick = {
                                                    if (targetExam != null && rawNormalText.isNotBlank()) {
                                                        onBulkImportNormalText(
                                                            targetExam,
                                                            selectedSubBranch.takeIf { it.isNotBlank() },
                                                            textYear.toIntOrNull() ?: 2024,
                                                            textSubject.trim().ifBlank { "General" },
                                                            textTopic.trim().ifBlank { "General" },
                                                            rawNormalText,
                                                            textSource.trim().ifBlank { "Normal Text Import" },
                                                            uploadQuestionType.takeIf { it != "AUTO" }
                                                        )
                                                    }
                                                },
                                                enabled = targetExam != null && rawNormalText.isNotBlank() && !isBusy,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = MaterialTheme.colorScheme.primary,
                                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                                ),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(50.dp)
                                                    .testTag("admin_import_text_button")
                                            ) {
                                                Icon(Icons.Rounded.CloudUpload, contentDescription = null)
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = if (uploadQuestionType == "AUTO") {
                                                        "Parse & Stage Normal Text"
                                                    } else {
                                                        "Parse & Stage as ${questionTypeDisplayLabel(uploadQuestionType)}"
                                                    },
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // MODE 1: FULL JSON FILE UPLOADER
                            1 -> {
                                item {
                                    Card(
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Text(
                                                text = "Full JSON File Upload",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "Select a .json file containing an array of questions ([...]) or a {\"questions\": [...]} object. Supports large files and automatic deduplication.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            OutlinedTextField(
                                                value = importSource,
                                                onValueChange = { importSource = it },
                                                label = { Text("Source Document / Paper Name") },
                                                singleLine = true,
                                                modifier = Modifier.fillMaxWidth()
                                            )

                                            QuestionTypeUploadSelector(
                                                selectedType = uploadQuestionType,
                                                includeAuto = true,
                                                onSelectType = { uploadQuestionType = it },
                                                tagPrefix = "admin_json_qtype"
                                            )

                                            OutlinedButton(
                                                onClick = {
                                                    jsonFilePickerLauncher.launch(
                                                        arrayOf("application/json", "text/plain", "*/*")
                                                    )
                                                },
                                                enabled = !isBusy,
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(50.dp)
                                                    .testTag("admin_select_json_file_button")
                                            ) {
                                                Icon(Icons.Rounded.Dataset, contentDescription = null)
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = if (selectedJsonFileName != null) "Choose Another .json File" else "Select .json File from Device",
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }

                                            if (!jsonFileError.isNullOrBlank()) {
                                                Surface(
                                                    color = pyqColors.coralContainer,
                                                    shape = RoundedCornerShape(10.dp),
                                                    border = BorderStroke(1.dp, pyqColors.coralAccent.copy(alpha = 0.35f)),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Text(
                                                        text = jsonFileError!!,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = pyqColors.onCoralContainer,
                                                        modifier = Modifier.padding(12.dp)
                                                    )
                                                }
                                            }

                                            if (selectedJsonContent != null && selectedJsonQuestionCount > 0) {
                                                val jsonSummary = remember(selectedJsonContent, uploadQuestionType) {
                                                    analyzeJsonUploadPreview(selectedJsonContent!!, uploadQuestionType)
                                                }
                                                Surface(
                                                    color = pyqColors.emeraldContainer,
                                                    shape = RoundedCornerShape(10.dp),
                                                    border = BorderStroke(1.dp, pyqColors.emeraldAccent.copy(alpha = 0.35f)),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text(
                                                                    text = selectedJsonFileName ?: "questions.json",
                                                                    style = MaterialTheme.typography.labelLarge,
                                                                    fontWeight = FontWeight.SemiBold,
                                                                    color = pyqColors.onEmeraldContainer
                                                                )
                                                                Text(
                                                                    text = "$selectedJsonQuestionCount valid question(s) • ${jsonSummary.breakdownText}",
                                                                    style = MaterialTheme.typography.bodySmall,
                                                                    color = pyqColors.onEmeraldContainer
                                                                )
                                                            }
                                                            TextButton(
                                                                onClick = {
                                                                    selectedJsonFileName = null
                                                                    selectedJsonContent = null
                                                                    selectedJsonQuestionCount = 0
                                                                    jsonFileError = null
                                                                }
                                                            ) {
                                                                Text("Clear")
                                                            }
                                                        }
                                                    }
                                                }
                                                if (!jsonSummary.warningText.isNullOrBlank()) {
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
                                                                Icons.Rounded.WarningAmber,
                                                                contentDescription = null,
                                                                tint = pyqColors.onAmberContainer,
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                            Text(
                                                                text = jsonSummary.warningText,
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = pyqColors.onAmberContainer
                                                            )
                                                        }
                                                    }
                                                }
                                            }

                                            Button(
                                                onClick = {
                                                    val payload = selectedJsonContent
                                                    if (targetExam != null && !payload.isNullOrBlank()) {
                                                        onBulkImportJson(
                                                            targetExam,
                                                            selectedSubBranch.takeIf { it.isNotBlank() },
                                                            payload,
                                                            importSource.ifBlank { selectedJsonFileName ?: "JSON File Import" },
                                                            uploadQuestionType.takeIf { it != "AUTO" }
                                                        )
                                                        selectedJsonFileName = null
                                                        selectedJsonContent = null
                                                        selectedJsonQuestionCount = 0
                                                    }
                                                },
                                                enabled = targetExam != null && selectedJsonContent != null && selectedJsonQuestionCount > 0 && !isBusy,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = MaterialTheme.colorScheme.primary,
                                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                                ),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(50.dp)
                                                    .testTag("admin_import_json_button")
                                            ) {
                                                Icon(Icons.Rounded.CloudUpload, contentDescription = "Upload JSON file")
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = if (selectedJsonQuestionCount > 0) {
                                                        val typeTag = if (uploadQuestionType == "AUTO") "" else "${questionTypeDisplayLabel(uploadQuestionType)} "
                                                        "Upload & Stage $selectedJsonQuestionCount ${typeTag}Question(s)"
                                                    } else {
                                                        "Select a .json File to Upload"
                                                    },
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // MODE 2: PDF AUTO-EXTRACT
                            2 -> {
                                item {
                                    Card(
                                        shape = RoundedCornerShape(20.dp),
                                        colors = CardDefaults.cardColors(containerColor = pyqColors.cobaltContainer),
                                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PictureAsPdf,
                                                    contentDescription = "PDF Upload",
                                                    tint = pyqColors.onCobaltContainer,
                                                    modifier = Modifier.size(26.dp)
                                                )
                                                Spacer(Modifier.width(10.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "Upload PYQ PDF Paper (Auto-Extract)",
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = pyqColors.onCobaltContainer
                                                    )
                                                    Text(
                                                        text = "AI reads each PDF page and stages extracted questions in Review Queue.",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = pyqColors.onCobaltContainer.copy(alpha = 0.85f)
                                                    )
                                                }
                                            }

                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                OutlinedTextField(
                                                    value = pdfYear,
                                                    onValueChange = { pdfYear = it.filter { c -> c.isDigit() }.take(4) },
                                                    label = { Text("Exam Year") },
                                                    singleLine = true,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                OutlinedTextField(
                                                    value = pdfShift,
                                                    onValueChange = { pdfShift = it },
                                                    label = { Text("Shift / Paper Code") },
                                                    singleLine = true,
                                                    modifier = Modifier.weight(1.8f)
                                                )
                                            }

                                            Text(
                                                text = "Pages to Scan",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = pyqColors.onCobaltContainer
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                listOf(10 to "First 10", 25 to "First 25", 60 to "Up to 60").forEach { (limit, label) ->
                                                    FilterChip(
                                                        selected = pdfMaxPages == limit,
                                                        onClick = { pdfMaxPages = limit },
                                                        label = { Text(label) }
                                                    )
                                                }
                                            }

                                            QuestionTypeUploadSelector(
                                                selectedType = uploadQuestionType,
                                                includeAuto = true,
                                                onSelectType = { uploadQuestionType = it },
                                                tagPrefix = "admin_pdf_qtype"
                                            )

                                            if (!pdfImportProgress.isNullOrBlank()) {
                                                Surface(
                                                    color = MaterialTheme.colorScheme.surface,
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(12.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp)
                                                        Spacer(Modifier.width(12.dp))
                                                        Text(
                                                            text = pdfImportProgress,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                    }
                                                }
                                            }

                                            Button(
                                                onClick = { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
                                                enabled = targetExam != null && !isBusy,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = MaterialTheme.colorScheme.primary,
                                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                                ),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(50.dp)
                                                    .testTag("admin_upload_pdf_button")
                                            ) {
                                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = "Pick PYQ PDF")
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = if (isBusy && pdfImportProgress != null) {
                                                        "Extracting PDF Pages..."
                                                    } else {
                                                        "Select ${targetExam?.shortName ?: ""} PYQ PDF File"
                                                    },
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // MODE 3: SINGLE QUESTION FORM
                            else -> {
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
                                                text = "Add Single Question Manually",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                OutlinedTextField(
                                                    value = manualYear,
                                                    onValueChange = { manualYear = it.filter { ch -> ch.isDigit() }.take(4) },
                                                    label = { Text("Year") },
                                                    singleLine = true,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                OutlinedTextField(
                                                    value = manualSubject,
                                                    onValueChange = { manualSubject = it },
                                                    label = { Text("Subject") },
                                                    singleLine = true,
                                                    modifier = Modifier.weight(1.5f)
                                                )
                                            }
                                            if (targetResolvedSubjects.isNotEmpty()) {
                                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    items(targetResolvedSubjects, key = { "man_$it" }) { subj ->
                                                        AssistChip(
                                                            onClick = { manualSubject = subj },
                                                            label = { Text(subj) }
                                                        )
                                                    }
                                                }
                                            }
                                            OutlinedTextField(
                                                value = manualTopic,
                                                onValueChange = { manualTopic = it },
                                                label = { Text("Topic / Chapter") },
                                                singleLine = true,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            QuestionTypeUploadSelector(
                                                selectedType = manualQuestionType,
                                                includeAuto = false,
                                                onSelectType = { manualQuestionType = it },
                                                tagPrefix = "admin_manual_qtype"
                                            )
                                            OutlinedTextField(
                                                value = manualStem,
                                                onValueChange = { manualStem = it },
                                                label = { Text("Question Statement (English or हिंदी)") },
                                                minLines = 3,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            if (manualQuestionType == "MCQ" || manualQuestionType == "MSQ") {
                                                OutlinedTextField(
                                                    value = manualOptions,
                                                    onValueChange = { manualOptions = it },
                                                    label = { Text("Options (one per line)") },
                                                    minLines = 4,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                OutlinedTextField(
                                                    value = manualAnswer,
                                                    onValueChange = { manualAnswer = it },
                                                    label = {
                                                        Text(
                                                            when (manualQuestionType) {
                                                                "MSQ" -> "Official Keys (e.g. A, C)"
                                                                "NUMERICAL" -> "Numerical Answer (NAT)"
                                                                "TEXT" -> "Expected Answer"
                                                                else -> "Official Key (A/B/C/D)"
                                                            }
                                                        )
                                                    },
                                                    singleLine = true,
                                                    modifier = Modifier.weight(1.2f)
                                                )
                                                OutlinedTextField(
                                                    value = manualSource,
                                                    onValueChange = { manualSource = it },
                                                    label = { Text("Source Ref") },
                                                    singleLine = true,
                                                    modifier = Modifier.weight(1.8f)
                                                )
                                            }
                                            OutlinedTextField(
                                                value = manualSolution,
                                                onValueChange = { manualSolution = it },
                                                label = { Text("Verified Solution") },
                                                minLines = 2,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            Button(
                                                onClick = {
                                                    if (targetExam != null && manualStem.isNotBlank()) {
                                                        val parsedOpts = if (manualQuestionType == "NUMERICAL" || manualQuestionType == "TEXT") {
                                                            emptyList()
                                                        } else {
                                                            manualOptions.lines().map { it.trim() }.filter { it.isNotEmpty() }
                                                        }
                                                        onStageQuestion(
                                                            Question(
                                                                examId = targetExam.id,
                                                                examShortName = targetExam.shortName,
                                                                subBranch = selectedSubBranch.takeIf { it.isNotBlank() },
                                                                paperId = "${targetExam.id}_${manualYear.toIntOrNull() ?: 2024}_manual",
                                                                year = manualYear.toIntOrNull() ?: 2024,
                                                                subjectName = manualSubject.trim().ifBlank { "General" },
                                                                topicName = manualTopic.trim().ifBlank { "General" },
                                                                questionText = manualStem.trim(),
                                                                questionType = manualQuestionType,
                                                                difficulty = "Medium",
                                                                options = parsedOpts,
                                                                officialAnswer = manualAnswer.trim(),
                                                                verifiedSolution = manualSolution.trim(),
                                                                sourceReference = manualSource.trim()
                                                            )
                                                        )
                                                        manualStem = ""
                                                        manualSolution = ""
                                                    }
                                                },
                                                enabled = targetExam != null && manualStem.isNotBlank() && !isBusy,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = MaterialTheme.colorScheme.primary,
                                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                                ),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(50.dp)
                                                    .testTag("admin_stage_manual_button")
                                            ) {
                                                Text(
                                                    text = "Stage ${questionTypeDisplayLabel(manualQuestionType)} Question",
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 1-tap Starter Catalog Refresh
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = pyqColors.emeraldContainer),
                                border = BorderStroke(1.dp, VerifiedEmerald.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Initialize 15-Exam Starter Catalog",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = pyqColors.onEmeraldContainer
                                    )
                                    Text(
                                        text = "Seeds starter exams (with GATE sub-branches) and verified sample PYQs.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = pyqColors.onEmeraldContainer.copy(alpha = 0.85f)
                                    )
                                    OutlinedButton(
                                        onClick = onSeedCatalog,
                                        enabled = !isBusy,
                                        modifier = Modifier.testTag("admin_seed_catalog_button")
                                    ) {
                                        Text("Seed / Refresh Starter Catalog")
                                    }
                                }
                            }
                        }
                    }

                    // TAB 2: EXAMS & SUB-BRANCHES MANAGER (Add/Remove Extra & Hindi Exams + Branches)
                    2 -> {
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
                                        text = "Add Extra Exam (English / हिंदी)",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    // 1-tap Hindi Exam Presets
                                    Text(
                                        text = "Quick-fill Hindi Exam Presets:",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        item {
                                            AssistChip(
                                                onClick = {
                                                    newExamName = "UPPSC PCS (हिंदी माध्यम)"
                                                    newExamShortName = "UPPSC हिंदी"
                                                    newExamCategory = "State PSC"
                                                    newExamLanguage = "Hindi"
                                                    newExamDescription = "उत्तर प्रदेश लोक सेवा आयोग पिछले वर्षों के प्रश्न पत्र"
                                                    newExamSubjectsCsv = "सामान्य अध्ययन, भारतीय राजव्यवस्था, इतिहास, भूगोल, विज्ञान"
                                                    newExamSubBranchesCsv = ""
                                                },
                                                label = { Text("UPPSC (हिंदी)") }
                                            )
                                        }
                                        item {
                                            AssistChip(
                                                onClick = {
                                                    newExamName = "SSC GD कांस्टेबल (हिंदी)"
                                                    newExamShortName = "SSC GD हिंदी"
                                                    newExamCategory = "Government"
                                                    newExamLanguage = "Hindi"
                                                    newExamDescription = "कर्मचारी चयन आयोग GD पिछले वर्षों के प्रश्न"
                                                    newExamSubjectsCsv = "सामान्य हिंदी, गणित, तार्किक क्षमता, सामान्य ज्ञान"
                                                    newExamSubBranchesCsv = ""
                                                },
                                                label = { Text("SSC GD (हिंदी)") }
                                            )
                                        }
                                        item {
                                            AssistChip(
                                                onClick = {
                                                    newExamName = "रेलवे RRB NTPC (हिंदी)"
                                                    newExamShortName = "RRB हिंदी"
                                                    newExamCategory = "Railways"
                                                    newExamLanguage = "Hindi"
                                                    newExamDescription = "रेलवे भर्ती बोर्ड NTPC एवं Group D के पुराने प्रश्न"
                                                    newExamSubjectsCsv = "गणित, सामान्य बुद्धिमत्ता, सामान्य जागरूकता, विज्ञान"
                                                    newExamSubBranchesCsv = "CBT-1, CBT-2"
                                                },
                                                label = { Text("रेलवे NTPC (हिंदी)") }
                                            )
                                        }
                                    }

                                    // Language selector
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf("English", "Hindi", "Bilingual").forEach { lang ->
                                            FilterChip(
                                                selected = newExamLanguage == lang,
                                                onClick = { newExamLanguage = lang },
                                                label = { Text(if (lang == "Hindi") "Hindi (हिंदी)" else lang) }
                                            )
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = newExamName,
                                            onValueChange = { newExamName = it },
                                            label = { Text("Exam Full Name") },
                                            singleLine = true,
                                            modifier = Modifier
                                                .weight(1.6f)
                                                .testTag("admin_new_exam_name")
                                        )
                                        OutlinedTextField(
                                            value = newExamShortName,
                                            onValueChange = { newExamShortName = it },
                                            label = { Text("Short Name") },
                                            singleLine = true,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("admin_new_exam_short")
                                        )
                                    }
                                    Text(
                                        text = "Category",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(ExamCatalogHelper.adminCategoryOptions, key = { it }) { catOption ->
                                            FilterChip(
                                                selected = newExamCategory.equals(catOption, ignoreCase = true),
                                                onClick = { newExamCategory = catOption },
                                                label = { Text(catOption) }
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = newExamCategory,
                                        onValueChange = { newExamCategory = it },
                                        label = { Text("Category (or type custom)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = newExamSubjectsCsv,
                                        onValueChange = { newExamSubjectsCsv = it },
                                        label = { Text("Subjects (comma separated)") },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = newExamSubBranchesCsv,
                                        onValueChange = { newExamSubBranchesCsv = it },
                                        label = { Text("Sub-Branches (optional, e.g. CSE, ECE — blank opens directly)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = newExamDescription,
                                        onValueChange = { newExamDescription = it },
                                        label = { Text("Short Description") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    Button(
                                        onClick = {
                                            val subjectsList = newExamSubjectsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                                            val branchesList = newExamSubBranchesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                                            onSaveCustomExam(
                                                null,
                                                newExamName.trim(),
                                                newExamShortName.trim().ifBlank { newExamName.trim().take(16) },
                                                newExamCategory.trim().ifBlank { "Competitive" },
                                                newExamDescription.trim(),
                                                subjectsList,
                                                branchesList,
                                                newExamLanguage
                                            )
                                            newExamName = ""
                                            newExamShortName = ""
                                            newExamDescription = ""
                                            newExamSubBranchesCsv = ""
                                        },
                                        enabled = newExamName.isNotBlank() && !isBusy,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("admin_add_exam_button")
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Add Exam to Catalog", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        item {
                            Text(
                                text = "Manage Exams, Branches, Subjects & Chapters (${exams.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }

                        items(exams, key = { it.id }) { exam ->
                            val examQs = allQuestions.filter { it.examId == exam.id }
                            ExamBranchAdminCard(
                                exam = exam,
                                examQuestions = examQs,
                                isBusy = isBusy,
                                onUpdateSubBranches = { updated -> onUpdateExamSubBranches(exam.id, updated) },
                                onUpdateSubjects = { branch, updatedSubjects ->
                                    onUpdateExamSubjects(exam, branch, updatedSubjects)
                                },
                                onUpdateSubjectChapters = { subjectName, updatedChapters ->
                                    onUpdateExamSubjectChapters(exam, subjectName, updatedChapters)
                                },
                                onRequestDelete = { examPendingDelete = exam }
                            )
                        }
                    }

                    // TAB 3: COVERAGE, REPORTS & IMPORT AUDIT LOG
                    3 -> {
                        item {
                            Text(
                                text = "Dataset Coverage (${exams.size} Exams)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        items(exams, key = { it.id }) { exam ->
                            val verifiedCount = allQuestions.count { it.examId == exam.id && it.verificationStatus == "verified" }
                            val pendingCount = allQuestions.count { it.examId == exam.id && it.verificationStatus == "pending_review" }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(exam.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                        Text(
                                            text = "Verified: $verifiedCount • Pending: $pendingCount • ${exam.language}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = if (verifiedCount > 0) "Active" else "Empty",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (verifiedCount > 0) VerifiedEmerald else WarningAmber,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        item {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Reported Questions Queue (${reports.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        if (reports.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Rounded.Flag,
                                    title = "No Student Reports",
                                    subtitle = "Reported answer-key or typo issues from students will appear here."
                                )
                            }
                        } else {
                            items(reports, key = { it.id }) { rep ->
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${rep.examShortName} • ${rep.reason}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                            Text(rep.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("Status: ${rep.status}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                        if (rep.status != "resolved") {
                                            Button(
                                                onClick = { onResolveReport(rep.id) },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = MaterialTheme.colorScheme.primary,
                                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                                )
                                            ) {
                                                Text("Resolve")
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Import Audit Log (${imports.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        items(imports.take(15), key = { it.id }) { imp ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = pyqColors.subtleSurface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("${imp.format} • ${imp.sourceName}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                    Text(
                                        text = "Imported: ${imp.importedCount}/${imp.totalRecords} • Duplicates skipped: ${imp.duplicateSkippedCount} • Status: ${imp.status}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }

    confirmBulkDeleteIds?.let { idsToDelete ->
        AlertDialog(
            onDismissRequest = { confirmBulkDeleteIds = null },
            title = {
                Text(
                    if (idsToDelete.size == 1) "Delete Question?"
                    else "Delete ${idsToDelete.size} Selected Questions?"
                )
            },
            text = {
                Text("This will permanently delete ${idsToDelete.size} question(s) from Firestore. This action cannot be undone.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteQuestionsBulk(idsToDelete)
                        selectedQuestionIds = selectedQuestionIds - idsToDelete.toSet()
                        confirmBulkDeleteIds = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorCoral, contentColor = Color.White),
                    modifier = Modifier.testTag("admin_confirm_bulk_delete_btn")
                ) {
                    Text("Delete Permanently")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmBulkDeleteIds = null }) { Text("Cancel") }
            }
        )
    }

    examPendingDelete?.let { exam ->
        AlertDialog(
            onDismissRequest = { examPendingDelete = null },
            title = { Text("Remove ${exam.shortName}?") },
            text = {
                Text("This will remove \"${exam.name}\" from the exam catalog. Existing questions remain safely archived in Firestore.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteExam(exam.id)
                        examPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorCoral, contentColor = Color.White)
                ) {
                    Text("Remove Exam")
                }
            },
            dismissButton = {
                TextButton(onClick = { examPendingDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AdminFilterDropdown(
    label: String,
    selected: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        OutlinedButton(
            onClick = { expanded = true },
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    text = selected,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }
            Icon(
                imageVector = Icons.Rounded.ArrowDropDown,
                contentDescription = "Choose $label",
                modifier = Modifier.size(18.dp)
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { opt ->
                DropdownMenuItem(
                    text = { Text(opt) },
                    onClick = {
                        expanded = false
                        onSelect(opt)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExamBranchAdminCard(
    exam: Exam,
    examQuestions: List<Question>,
    isBusy: Boolean,
    onUpdateSubBranches: (List<String>) -> Unit,
    onUpdateSubjects: (branch: String?, subjects: List<String>) -> Unit,
    onUpdateSubjectChapters: (subjectName: String, chapters: List<String>) -> Unit,
    onRequestDelete: () -> Unit
) {
    val pyqColors = LocalPyqColors.current
    val resolvedBranches = remember(exam) { ExamCatalogHelper.resolvedSubBranches(exam) }
    var newBranchText by rememberSaveable(exam.id) { mutableStateOf("") }
    var editingBranchScope by rememberSaveable(exam.id, resolvedBranches.size) {
        mutableStateOf(resolvedBranches.firstOrNull().orEmpty())
    }
    var newSubjectText by rememberSaveable(exam.id, editingBranchScope) { mutableStateOf("") }

    LaunchedEffect(resolvedBranches) {
        if (editingBranchScope.isNotBlank() && resolvedBranches.none { it.equals(editingBranchScope, ignoreCase = true) }) {
            editingBranchScope = resolvedBranches.firstOrNull().orEmpty()
        }
    }

    val activeBranchForSubjects = editingBranchScope.takeIf { it.isNotBlank() }
    val currentSubjects = remember(exam, activeBranchForSubjects) {
        ExamCatalogHelper.resolvedSubjects(exam, activeBranchForSubjects)
    }
    val rawStoredSubjects = remember(exam, activeBranchForSubjects) {
        if (activeBranchForSubjects != null) {
            exam.branchSubjects.entries
                .firstOrNull { it.key.equals(activeBranchForSubjects, ignoreCase = true) }
                ?.value
                .orEmpty()
        } else {
            exam.subjects
        }
    }
    val hasRawDuplicateSubjects = remember(rawStoredSubjects, currentSubjects) {
        rawStoredSubjects.size > currentSubjects.size
    }

    var selectedChapterSubject by rememberSaveable(exam.id, editingBranchScope) {
        mutableStateOf(currentSubjects.firstOrNull().orEmpty())
    }
    var newChapterText by rememberSaveable(exam.id, selectedChapterSubject) { mutableStateOf("") }

    LaunchedEffect(currentSubjects) {
        if (selectedChapterSubject.isBlank() ||
            currentSubjects.none { ExamCatalogHelper.subjectsMatch(it, selectedChapterSubject) }
        ) {
            selectedChapterSubject = currentSubjects.firstOrNull().orEmpty()
        }
    }

    val configuredChapters = remember(exam, selectedChapterSubject) {
        ExamCatalogHelper.configuredChaptersForSubject(exam, selectedChapterSubject)
    }
    val allSubjectChapters = remember(exam, selectedChapterSubject, examQuestions) {
        if (selectedChapterSubject.isBlank()) emptyList()
        else ExamCatalogHelper.resolvedChapters(exam, selectedChapterSubject, examQuestions)
    }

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
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = exam.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (exam.language != "English") {
                            Surface(color = pyqColors.amberContainer, shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = if (exam.language == "Hindi") "हिंदी" else exam.language,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = pyqColors.onAmberContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = buildString {
                            append(ExamCatalogHelper.categoryGroupFor(exam).shortLabel)
                            append(" • ")
                            append(
                                if (resolvedBranches.isEmpty()) "Direct exam"
                                else "${resolvedBranches.size} branches"
                            )
                            append(" • ${currentSubjects.size} subjects")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onRequestDelete,
                    enabled = !isBusy,
                    modifier = Modifier.testTag("admin_delete_exam_${exam.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete exam",
                        tint = ErrorCoral
                    )
                }
            }

            // Sub-Branches Manager
            Text(
                text = "Sub-Branches",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (resolvedBranches.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    resolvedBranches.forEach { branch ->
                        InputChip(
                            selected = false,
                            onClick = {
                                onUpdateSubBranches(resolvedBranches.filterNot { it.equals(branch, ignoreCase = true) })
                            },
                            label = { Text(branch) },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove $branch",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newBranchText,
                    onValueChange = { newBranchText = it },
                    placeholder = { Text("Add sub-branch (e.g. CSE, ECE, EEE)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val clean = ExamCatalogHelper.cleanLabel(newBranchText)
                        if (clean.isNotEmpty()) {
                            val merged = (resolvedBranches + clean).distinctBy { it.lowercase() }
                            onUpdateSubBranches(merged)
                            editingBranchScope = clean
                            newBranchText = ""
                        }
                    },
                    enabled = newBranchText.isNotBlank() && !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add sub-branch", modifier = Modifier.size(18.dp))
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Subjects Manager (Per Exam OR Per Sub-Branch — Strictly Deduplicated)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (activeBranchForSubjects != null) {
                        "Subjects for ${exam.shortName} • $activeBranchForSubjects (${currentSubjects.size})"
                    } else {
                        "Subjects for ${exam.shortName} (${currentSubjects.size})"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (hasRawDuplicateSubjects) {
                    TextButton(
                        onClick = { onUpdateSubjects(activeBranchForSubjects, currentSubjects) },
                        enabled = !isBusy
                    ) {
                        Text("Clean Duplicates", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            if (resolvedBranches.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = editingBranchScope.isBlank(),
                            onClick = { editingBranchScope = "" },
                            label = { Text("Default") }
                        )
                    }
                    items(resolvedBranches, key = { "scope_$it" }) { branch ->
                        FilterChip(
                            selected = editingBranchScope.equals(branch, ignoreCase = true),
                            onClick = { editingBranchScope = branch },
                            label = { Text(branch) }
                        )
                    }
                }
            }

            if (currentSubjects.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    currentSubjects.forEach { subj ->
                        InputChip(
                            selected = false,
                            onClick = {
                                val updated = currentSubjects.filterNot { ExamCatalogHelper.subjectsMatch(it, subj) }
                                onUpdateSubjects(activeBranchForSubjects, updated)
                            },
                            label = { Text(subj) },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove $subj",
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.testTag("admin_remove_subject_${exam.id}_${ExamCatalogHelper.canonicalSubjectKey(subj)}")
                        )
                    }
                }
            } else {
                Text(
                    text = "No subjects configured yet. Add one below.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newSubjectText,
                    onValueChange = { newSubjectText = it },
                    placeholder = { Text("Add subject(s), comma separated") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_add_subject_input_${exam.id}")
                )
                Button(
                    onClick = {
                        val parts = newSubjectText.split(",").map { ExamCatalogHelper.cleanLabel(it) }.filter { it.isNotEmpty() }
                        if (parts.isNotEmpty()) {
                            val merged = ExamCatalogHelper.deduplicateSubjects(currentSubjects + parts)
                            onUpdateSubjects(activeBranchForSubjects, merged)
                            selectedChapterSubject = parts.first()
                            newSubjectText = ""
                        }
                    },
                    enabled = newSubjectText.isNotBlank() && !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("admin_add_subject_btn_${exam.id}")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add subject", modifier = Modifier.size(18.dp))
                }
            }

            // Chapters Manager (Per Subject — Add & Remove)
            if (currentSubjects.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "Chapters for ${selectedChapterSubject.ifBlank { currentSubjects.first() }} (${allSubjectChapters.size})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(currentSubjects, key = { "chap_subj_${exam.id}_${ExamCatalogHelper.canonicalSubjectKey(it)}" }) { subj ->
                        FilterChip(
                            selected = ExamCatalogHelper.subjectsMatch(selectedChapterSubject, subj),
                            onClick = { selectedChapterSubject = subj },
                            label = { Text(subj) }
                        )
                    }
                }

                if (allSubjectChapters.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        allSubjectChapters.forEach { chapter ->
                            val qCount = examQuestions.count {
                                ExamCatalogHelper.subjectsMatch(it.subjectName, selectedChapterSubject) &&
                                    ExamCatalogHelper.chaptersMatch(it.topicName, chapter)
                            }
                            val isConfigured = configuredChapters.any { ExamCatalogHelper.chaptersMatch(it, chapter) }
                            InputChip(
                                selected = false,
                                onClick = {
                                    if (isConfigured) {
                                        val updated = configuredChapters.filterNot { ExamCatalogHelper.chaptersMatch(it, chapter) }
                                        onUpdateSubjectChapters(selectedChapterSubject, updated)
                                    } else {
                                        // Persist remaining chapters without this one
                                        val updated = allSubjectChapters.filterNot { ExamCatalogHelper.chaptersMatch(it, chapter) }
                                        onUpdateSubjectChapters(selectedChapterSubject, updated)
                                    }
                                },
                                label = {
                                    Text(if (qCount > 0) "$chapter ($qCount)" else chapter)
                                },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Remove chapter $chapter",
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier.testTag("admin_remove_chapter_${exam.id}_${ExamCatalogHelper.canonicalChapterKey(chapter)}")
                            )
                        }
                    }
                } else {
                    Text(
                        text = "No chapters added for $selectedChapterSubject yet. Add chapters below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newChapterText,
                        onValueChange = { newChapterText = it },
                        placeholder = { Text("Add chapter(s), comma separated") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_add_chapter_input_${exam.id}")
                    )
                    Button(
                        onClick = {
                            val parts = newChapterText.split(",").map { ExamCatalogHelper.cleanLabel(it) }.filter { it.isNotEmpty() }
                            if (parts.isNotEmpty() && selectedChapterSubject.isNotBlank()) {
                                val merged = ExamCatalogHelper.deduplicateChapters(configuredChapters + parts)
                                onUpdateSubjectChapters(selectedChapterSubject, merged)
                                newChapterText = ""
                            }
                        },
                        enabled = newChapterText.isNotBlank() && selectedChapterSubject.isNotBlank() && !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("admin_add_chapter_btn_${exam.id}")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add chapter", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

private data class JsonUploadPreviewSummary(
    val breakdownText: String,
    val warningText: String?
)

private fun analyzeJsonUploadPreview(rawJson: String, selectedType: String): JsonUploadPreviewSummary {
    return try {
        val root = JSONTokener(rawJson.trim()).nextValue()
        val arr = when (root) {
            is JSONArray -> root
            is JSONObject -> root.optJSONArray("questions")
                ?: root.optJSONArray("data")
                ?: root.optJSONArray("items")
                ?: JSONArray()
            else -> JSONArray()
        }
        var total = 0
        var mcq = 0
        var msq = 0
        var nat = 0
        var text = 0
        var missingOptions = 0
        var hasOptions = 0
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val stem = obj.optString("questionText", obj.optString("question", "")).trim()
            if (stem.length < 6) continue
            total++
            val optsArr = obj.optJSONArray("options")
            val optCount = if (optsArr != null) {
                (0 until optsArr.length()).count { optsArr.optString(it, "").trim().isNotEmpty() }
            } else 0
            if (optCount < 2) missingOptions++ else hasOptions++

            val ansRaw = obj.opt("officialAnswer") ?: obj.opt("answer") ?: ""
            val ansStr = when (ansRaw) {
                is JSONArray -> (0 until ansRaw.length()).map { ansRaw.optString(it, "").trim() }.filter { it.isNotEmpty() }.joinToString(", ")
                else -> ansRaw.toString().trim()
            }
            val rawType = (if (selectedType != "AUTO") selectedType else obj.optString("questionType", obj.optString("type", "")))
                .trim().uppercase()
            val resolved = when (rawType) {
                "MCQ", "SINGLE", "SINGLE_CHOICE" -> "MCQ"
                "MSQ", "MULTI", "MULTIPLE", "MULTI_SELECT" -> "MSQ"
                "NAT", "NUMERICAL", "NUMERIC", "INTEGER", "NUM" -> "NUMERICAL"
                "TEXT", "SUBJECTIVE", "DESCRIPTIVE" -> "TEXT"
                else -> when {
                    optCount == 0 -> "NUMERICAL"
                    Regex("^[A-F](\\s*[,;/]\\s*[A-F])+$", RegexOption.IGNORE_CASE).matches(ansStr) -> "MSQ"
                    else -> "MCQ"
                }
            }
            when (resolved) {
                "MCQ" -> mcq++
                "MSQ" -> msq++
                "NUMERICAL" -> nat++
                else -> text++
            }
        }
        val parts = buildList {
            if (mcq > 0) add("MCQ: $mcq")
            if (msq > 0) add("MSQ: $msq")
            if (nat > 0) add("NAT: $nat")
            if (text > 0) add("Text: $text")
        }
        val breakdown = if (selectedType == "AUTO") {
            "Auto (${parts.joinToString(" • ").ifEmpty { "$total Qs" }})"
        } else {
            "Manual lock: ALL $total → ${questionTypeDisplayLabel(selectedType)}"
        }
        val warning = when {
            (selectedType == "MCQ" || selectedType == "MSQ") && missingOptions > 0 ->
                "$missingOptions question(s) in this file have fewer than 2 options. Switch to NAT or Auto if this file contains numerical questions."
            selectedType == "NUMERICAL" && hasOptions > 0 ->
                "NAT is manually selected: options on $hasOptions question(s) will be cleared so students get a numerical input box."
            else -> null
        }
        JsonUploadPreviewSummary(breakdown, warning)
    } catch (_: Exception) {
        JsonUploadPreviewSummary(questionTypeDisplayLabel(selectedType), null)
    }
}

private fun questionTypeDisplayLabel(type: String): String = when (type.uppercase()) {
    "AUTO" -> "Auto"
    "MCQ" -> "MCQ"
    "MSQ" -> "MSQ"
    "NUMERICAL", "NAT" -> "NAT"
    "TEXT" -> "Text"
    else -> type
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuestionTypeUploadSelector(
    selectedType: String,
    includeAuto: Boolean,
    onSelectType: (String) -> Unit,
    tagPrefix: String
) {
    val options = remember(includeAuto) {
        buildList {
            if (includeAuto) add("AUTO" to "Auto")
            add("MCQ" to "MCQ")
            add("MSQ" to "MSQ")
            add("NUMERICAL" to "NAT")
            add("TEXT" to "Text")
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = if (includeAuto) "Question Type (Auto or Manual)" else "Question Type (Manual)",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEach { (value, label) ->
                FilterChip(
                    selected = selectedType == value,
                    onClick = { onSelectType(value) },
                    label = { Text(label) },
                    modifier = Modifier.testTag("${tagPrefix}_${value.lowercase()}")
                )
            }
        }
        val helperText = when (selectedType) {
            "AUTO" -> "Auto: detects MCQ, MSQ, NAT, or Text per question from the file."
            "MCQ" -> "Manual MCQ: locks every uploaded question as Single-Choice MCQ."
            "MSQ" -> "Manual MSQ: locks every uploaded question as Multi-Select MSQ (e.g. A, C)."
            "NUMERICAL" -> "Manual NAT: locks every uploaded question as Numerical Answer Type (clears stray options)."
            "TEXT" -> "Manual Text: locks every uploaded question as Text / Subjective."
            else -> ""
        }
        if (helperText.isNotEmpty()) {
            Text(
                text = helperText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun resolveFileName(context: Context, uri: Uri): String? {
    return try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx) else null
            } else null
        }
    } catch (_: Exception) {
        null
    }
}


