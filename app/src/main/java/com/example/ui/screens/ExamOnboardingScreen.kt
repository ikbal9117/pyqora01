package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Exam
import com.example.data.model.ExamCatalogHelper
import com.example.data.model.ExamCategoryGroup
import com.example.data.model.UserProfile
import com.example.data.seed.VerifiedCatalogSeed
import com.example.ui.components.CategoryFilterStrip
import com.example.ui.components.CategorySectionHeader
import com.example.ui.components.GraphicalExamCard
import com.example.ui.theme.LocalPyqColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExamOnboardingScreen(
    exams: List<Exam>,
    existingProfile: UserProfile?,
    onSaveSelection: (primaryExamId: String?, primarySubBranch: String?, selectedIds: List<String>, targetDate: String?) -> Unit,
    onCancel: (() -> Unit)? = null
) {
    val pyqColors = LocalPyqColors.current
    if (onCancel != null) {
        BackHandler(onBack = onCancel)
    }

    // Ensure canonical categories (including 11th & 9th entrance) are always visible even before re-seed
    val catalogExams = remember(exams) {
        val base = if (exams.isNotEmpty()) exams else VerifiedCatalogSeed.buildExams()
        val ids = base.map { it.id }.toSet()
        val extras = VerifiedCatalogSeed.buildExams().filter { it.id in setOf("class_11_entrance", "class_9_entrance") && it.id !in ids }
        base + extras
    }

    var selectedExamId by rememberSaveable {
        mutableStateOf<String?>(
            existingProfile?.primaryExamId?.takeIf { id -> catalogExams.any { it.id == id } }
        )
    }
    var selectedSubBranch by rememberSaveable {
        mutableStateOf(existingProfile?.primarySubBranch)
    }
    var selectedCategoryId by rememberSaveable { mutableStateOf<String?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val targetDate = existingProfile?.targetExamDate ?: "2027"

    val selectedCategory = remember(selectedCategoryId) {
        ExamCatalogHelper.canonicalCategories.firstOrNull { it.id == selectedCategoryId }
    }

    val chosenExam = remember(catalogExams, selectedExamId) {
        catalogExams.firstOrNull { it.id == selectedExamId }
    }
    val chosenExamBranches = remember(chosenExam) {
        ExamCatalogHelper.resolvedSubBranches(chosenExam)
    }

    // Keep sub-branch synchronized whenever user picks a different exam
    LaunchedEffect(chosenExam?.id, chosenExamBranches) {
        selectedSubBranch = when {
            chosenExam == null || chosenExamBranches.isEmpty() -> null
            selectedSubBranch in chosenExamBranches -> selectedSubBranch
            else -> chosenExamBranches.first()
        }
    }

    val filteredExams = remember(catalogExams, selectedCategory, searchQuery) {
        val q = searchQuery.trim().lowercase()
        catalogExams.filter { exam ->
            val catOk = selectedCategory == null || ExamCatalogHelper.categoryGroupFor(exam) == selectedCategory
            val qOk = q.isBlank() ||
                exam.name.lowercase().contains(q) ||
                exam.shortName.lowercase().contains(q) ||
                exam.category.lowercase().contains(q) ||
                exam.description.lowercase().contains(q) ||
                ExamCatalogHelper.resolvedSubBranches(exam).any { it.lowercase().contains(q) }
            catOk && qOk
        }
    }

    val groupedExams = remember(filteredExams) {
        ExamCatalogHelper.canonicalCategories.mapNotNull { cat ->
            val list = filteredExams.filter { ExamCatalogHelper.categoryGroupFor(it) == cat }
            if (list.isEmpty()) null else cat to list
        }
    }

    val availableCategories = remember(catalogExams) {
        ExamCatalogHelper.canonicalCategories.filter { cat ->
            catalogExams.any { ExamCatalogHelper.categoryGroupFor(it) == cat }
        }
    }

    val handleExamTap: (Exam) -> Unit = { exam ->
        selectedExamId = exam.id
        val branches = ExamCatalogHelper.resolvedSubBranches(exam)
        selectedSubBranch = when {
            branches.isEmpty() -> null
            selectedSubBranch in branches -> selectedSubBranch
            else -> branches.first()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onCancel != null) {
                    IconButton(
                        onClick = onCancel,
                        modifier = Modifier.testTag("onboarding_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                } else {
                    Spacer(Modifier.size(48.dp))
                }

                // True Skip / Browse All Exams button: opens app with ALL exams shown by category!
                TextButton(
                    onClick = {
                        onSaveSelection(null, null, emptyList(), targetDate)
                    },
                    modifier = Modifier.testTag("onboarding_skip_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Apps,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (onCancel != null) "Show All Exams" else "Skip (Browse All)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Header & Search
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(
                    text = if (onCancel != null) "Switch Exam & Branch" else "Choose Your Exam",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Pick an exam to personalize subjects & PYQs, or tap Skip to explore all categories inside.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search JEE, GATE, NEET, UPSC, 11th, 9th...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_exam_search")
                )

                Spacer(Modifier.height(10.dp))

                CategoryFilterStrip(
                    categories = availableCategories,
                    selectedCategory = selectedCategory,
                    onSelectCategory = { selectedCategoryId = it?.id }
                )
            }

            Spacer(Modifier.height(8.dp))

            // Graphical Categorized 2-Column Exam Cards (PW Skills / Udemy style)
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Live Branch Selector pinned at top of list whenever selected exam has sub-branches (e.g. GATE)
                if (chosenExam != null && chosenExamBranches.isNotEmpty()) {
                    item(key = "active_branch_picker_${chosenExam.id}") {
                        SubBranchSelectorCard(
                            exam = chosenExam,
                            branches = chosenExamBranches,
                            selectedBranch = selectedSubBranch,
                            onSelectBranch = { selectedSubBranch = it }
                        )
                    }
                }

                groupedExams.forEach { (category, catExams) ->
                    item(key = "header_${category.id}") {
                        CategorySectionHeader(
                            group = category,
                            examCount = catExams.size
                        )
                    }

                    val rows = catExams.chunked(2)
                    rows.forEachIndexed { rowIdx, pair ->
                        item(key = "row_${category.id}_$rowIdx") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                pair.forEach { exam ->
                                    val isSelected = selectedExamId == exam.id
                                    GraphicalExamCard(
                                        exam = exam,
                                        selected = isSelected,
                                        selectedBranchLabel = if (isSelected) selectedSubBranch else null,
                                        onClick = { handleExamTap(exam) },
                                        modifier = Modifier.weight(1f),
                                        testTag = "exam_card_${exam.id}"
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(8.dp)) }
            }

            // Sticky Bottom Action Bar with Selected Thumbnail Preview
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AnimatedVisibility(visible = chosenExam != null) {
                        chosenExam?.let { exam ->
                            val previewSubjects = remember(exam, selectedSubBranch) {
                                ExamCatalogHelper.resolvedSubjects(exam, selectedSubBranch)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Image(
                                    painter = painterResource(id = ExamCatalogHelper.thumbnailFor(exam)),
                                    contentDescription = exam.shortName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = buildString {
                                            append(exam.shortName)
                                            if (!selectedSubBranch.isNullOrBlank()) append(" • $selectedSubBranch")
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${previewSubjects.size} subjects: ${previewSubjects.take(3).joinToString(", ")}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (chosenExam == null) {
                            OutlinedButton(
                                onClick = {
                                    onSaveSelection(null, null, emptyList(), targetDate)
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("save_onboarding_button")
                            ) {
                                Text(
                                    text = "Explore All Exams by Category",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        } else {
                            val continueLabel = if (chosenExamBranches.isNotEmpty() && !selectedSubBranch.isNullOrBlank()) {
                                "Continue with ${chosenExam.shortName} ($selectedSubBranch)"
                            } else {
                                "Continue with ${chosenExam.shortName}"
                            }
                            Button(
                                onClick = {
                                    val branch = chosenExamBranches.takeIf { it.isNotEmpty() }?.let {
                                        selectedSubBranch ?: it.first()
                                    }
                                    onSaveSelection(chosenExam.id, branch, listOf(chosenExam.id), targetDate)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("save_onboarding_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            ) {
                                Text(
                                    text = continueLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubBranchSelectorCard(
    exam: Exam,
    branches: List<String>,
    selectedBranch: String?,
    onSelectBranch: (String) -> Unit
) {
    val pyqColors = LocalPyqColors.current
    val branchSubjects = remember(exam, selectedBranch) {
        ExamCatalogHelper.resolvedSubjects(exam, selectedBranch)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = pyqColors.selectedCardBg,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sub_branch_selector")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Select ${exam.shortName} Branch",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                branches.forEach { branch ->
                    val chosen = branch == selectedBranch
                    FilterChip(
                        selected = chosen,
                        onClick = { onSelectBranch(branch) },
                        label = {
                            Text(
                                text = branch,
                                fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("sub_branch_chip_${branch.lowercase().replace(" ", "_")}")
                    )
                }
            }
            if (branchSubjects.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "${selectedBranch ?: exam.shortName} Subjects (${branchSubjects.size})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = branchSubjects.joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
