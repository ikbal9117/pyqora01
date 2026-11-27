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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Dataset
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
    onImportPdfPaper: (pdfUri: Uri, fileName: String, exam: Exam, subBranch: String?, year: Int, shift: String, maxPages: Int) -> Unit,
    onStageQuestion: (Question) -> Unit,
    onBulkImportJson: (exam: Exam, subBranch: String?, jsonPayload: String, sourceName: String) -> Unit,
    onBulkImportNormalText: (exam: Exam, subBranch: String?, year: Int, subject: String, topic: String, rawText: String, sourceName: String) -> Unit,
    onSaveCustomExam: (examId: String?, name: String, shortName: String, category: String, description: String, subjects: List<String>, subBranches: List<String>, language: String) -> Unit,
    onUpdateExamSubBranches: (examId: String, subBranches: List<String>) -> Unit,
    onDeleteExam: (examId: String) -> Unit,
    onSetVerificationStatus: (questionId: String, status: String) -> Unit,
    onApproveAllPending: () -> Unit,
    onResolveReport: (reportId: String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val pyqColors = LocalPyqColors.current
    var selectedTab by rememberSaveable { mutableIntStateOf(1) } // 0=Review, 1=Import, 2=Exams, 3=Coverage
    var statusFilter by rememberSaveable { mutableStateOf("pending_review") }

    // Import tab shared Target Exam + Sub-Branch + Mode state
    var selectedExamId by rememberSaveable(exams.size) { mutableStateOf(exams.firstOrNull()?.id ?: "jee_main") }
    val targetExam = exams.firstOrNull { it.id == selectedExamId }
    var selectedSubBranch by rememberSaveable(selectedExamId) {
        mutableStateOf(targetExam?.subBranches?.firstOrNull().orEmpty())
    }
    var importMode by rememberSaveable { mutableIntStateOf(0) } // 0=Normal Text, 1=JSON, 2=PDF, 3=Single

    // Normal Text Importer state
    var textYear by rememberSaveable { mutableStateOf("2024") }
    var textSubject by rememberSaveable(selectedExamId) {
        mutableStateOf(targetExam?.subjects?.firstOrNull() ?: "General")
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
                pdfMaxPages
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
    var manualSubject by rememberSaveable(selectedExamId) {
        mutableStateOf(targetExam?.subjects?.firstOrNull() ?: "Physics")
    }
    var manualTopic by rememberSaveable { mutableStateOf("Mechanics") }
    var manualStem by rememberSaveable { mutableStateOf("") }
    var manualOptions by rememberSaveable { mutableStateOf("A) \nB) \nC) \nD) ") }
    var manualAnswer by rememberSaveable { mutableStateOf("A") }
    var manualSolution by rememberSaveable { mutableStateOf("") }
    var manualSource by rememberSaveable { mutableStateOf("Official Examination Paper") }

    // Exams & Sub-Branches Manager state
    var newExamName by rememberSaveable { mutableStateOf("") }
    var newExamShortName by rememberSaveable { mutableStateOf("") }
    var newExamCategory by rememberSaveable { mutableStateOf("State PSC") }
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
                    // TAB 0: REVIEW QUEUE + 1-TAP APPROVE ALL
                    0 -> {
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(listOf("pending_review", "verified", "draft", "rejected"), key = { it }) { status ->
                                    val count = allQuestions.count { it.verificationStatus == status }
                                    FilterChip(
                                        selected = statusFilter == status,
                                        onClick = { statusFilter = status },
                                        label = { Text("$status ($count)") },
                                        modifier = Modifier.testTag("admin_filter_$status")
                                    )
                                }
                            }
                        }

                        val filtered = allQuestions.filter { it.verificationStatus == statusFilter }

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
                                        .height(50.dp)
                                        .testTag("admin_approve_all_button")
                                ) {
                                    Icon(Icons.Rounded.DoneAll, contentDescription = "Approve all pending")
                                    Spacer(Modifier.width(8.dp))
                                    Text("Approve & Publish All (${filtered.size} Questions)", fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        if (filtered.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Rounded.Dataset,
                                    title = "No Questions in '$statusFilter'",
                                    subtitle = "Import questions via Normal Text, JSON, PDF, or Single Form in the Import tab."
                                )
                            }
                        } else {
                            items(filtered, key = { it.id }) { q ->
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            val branchSuffix = if (!q.subBranch.isNullOrBlank()) " (${q.subBranch})" else ""
                                            Text(
                                                text = "${q.examShortName}$branchSuffix ${q.year} • ${q.subjectName} • ${q.topicName}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = q.verificationStatus.uppercase(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = when (q.verificationStatus) {
                                                    "verified" -> VerifiedEmerald
                                                    "rejected" -> ErrorCoral
                                                    else -> WarningAmber
                                                },
                                                fontWeight = FontWeight.Bold
                                            )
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
                                            selectedSubBranch = exam.subBranches.firstOrNull().orEmpty()
                                            textSubject = exam.subjects.firstOrNull() ?: "General"
                                            manualSubject = exam.subjects.firstOrNull() ?: "General"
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

                        if (targetExam != null && targetExam.subBranches.isNotEmpty()) {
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
                                    items(targetExam.subBranches, key = { it }) { branch ->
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
                                                            textSource.trim().ifBlank { "Normal Text Import" }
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
                                                Text("Parse & Stage Normal Text", fontWeight = FontWeight.Bold)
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
                                                Surface(
                                                    color = pyqColors.emeraldContainer,
                                                    shape = RoundedCornerShape(10.dp),
                                                    border = BorderStroke(1.dp, pyqColors.emeraldAccent.copy(alpha = 0.35f)),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 12.dp, vertical = 10.dp),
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
                                                                text = "$selectedJsonQuestionCount valid question(s) ready to upload",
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

                                            Button(
                                                onClick = {
                                                    val payload = selectedJsonContent
                                                    if (targetExam != null && !payload.isNullOrBlank()) {
                                                        onBulkImportJson(
                                                            targetExam,
                                                            selectedSubBranch.takeIf { it.isNotBlank() },
                                                            payload,
                                                            importSource.ifBlank { selectedJsonFileName ?: "JSON File Import" }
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
                                                        "Upload & Stage $selectedJsonQuestionCount Question(s)"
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
                                            OutlinedTextField(
                                                value = manualTopic,
                                                onValueChange = { manualTopic = it },
                                                label = { Text("Topic / Chapter") },
                                                singleLine = true,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            OutlinedTextField(
                                                value = manualStem,
                                                onValueChange = { manualStem = it },
                                                label = { Text("Question Statement (English or हिंदी)") },
                                                minLines = 3,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            OutlinedTextField(
                                                value = manualOptions,
                                                onValueChange = { manualOptions = it },
                                                label = { Text("Options (one per line)") },
                                                minLines = 4,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                OutlinedTextField(
                                                    value = manualAnswer,
                                                    onValueChange = { manualAnswer = it },
                                                    label = { Text("Official Key") },
                                                    singleLine = true,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                OutlinedTextField(
                                                    value = manualSource,
                                                    onValueChange = { manualSource = it },
                                                    label = { Text("Source Ref") },
                                                    singleLine = true,
                                                    modifier = Modifier.weight(2f)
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
                                                        val parsedOpts = manualOptions.lines().map { it.trim() }.filter { it.isNotEmpty() }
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
                                                                questionType = if (parsedOpts.isEmpty()) "NUMERICAL" else "MCQ",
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
                                                Text("Stage Single Question", fontWeight = FontWeight.Bold)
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
                                    OutlinedTextField(
                                        value = newExamCategory,
                                        onValueChange = { newExamCategory = it },
                                        label = { Text("Category (e.g. Engineering, State PSC, SSC)") },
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
                                text = "Manage Exams & Sub-Branches (${exams.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }

                        items(exams, key = { it.id }) { exam ->
                            ExamBranchAdminCard(
                                exam = exam,
                                isBusy = isBusy,
                                onUpdateSubBranches = { updated -> onUpdateExamSubBranches(exam.id, updated) },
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExamBranchAdminCard(
    exam: Exam,
    isBusy: Boolean,
    onUpdateSubBranches: (List<String>) -> Unit,
    onRequestDelete: () -> Unit
) {
    val pyqColors = LocalPyqColors.current
    var newBranchText by rememberSaveable(exam.id) { mutableStateOf("") }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                        text = if (exam.subBranches.isEmpty()) {
                            "Direct open (no sub-branches)"
                        } else {
                            "${exam.subBranches.size} sub-branches"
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

            if (exam.subBranches.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    exam.subBranches.forEach { branch ->
                        InputChip(
                            selected = false,
                            onClick = {
                                onUpdateSubBranches(exam.subBranches.filterNot { it == branch })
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
                    placeholder = { Text("Add sub-branch (e.g. CSE, ECE)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val clean = newBranchText.trim()
                        if (clean.isNotEmpty()) {
                            val merged = (exam.subBranches + clean).distinct()
                            onUpdateSubBranches(merged)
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
