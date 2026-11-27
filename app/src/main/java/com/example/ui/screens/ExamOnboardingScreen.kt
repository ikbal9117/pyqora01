package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Exam
import com.example.data.model.UserProfile
import com.example.data.seed.VerifiedCatalogSeed
import com.example.ui.theme.LocalPyqColors
import com.example.ui.theme.PyqSemanticColors

private val PrimaryFeaturedExamIds = listOf("jee_main", "gate_cse", "upsc_cse", "ssc_cgl", "neet_ug")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExamOnboardingScreen(
    exams: List<Exam>,
    existingProfile: UserProfile?,
    onSaveSelection: (primaryExamId: String, primarySubBranch: String?, selectedIds: List<String>, targetDate: String?) -> Unit,
    onCancel: (() -> Unit)? = null
) {
    val pyqColors = LocalPyqColors.current
    if (onCancel != null) {
        BackHandler(onBack = onCancel)
    }

    val catalogExams = remember(exams) {
        if (exams.isNotEmpty()) exams else VerifiedCatalogSeed.buildExams()
    }

    val featuredExams = remember(catalogExams) {
        PrimaryFeaturedExamIds.mapNotNull { id -> catalogExams.firstOrNull { it.id == id } }
    }
    val otherExams = remember(catalogExams) {
        catalogExams.filter { it.id !in PrimaryFeaturedExamIds }
    }

    var selectedExamId by rememberSaveable {
        mutableStateOf(
            existingProfile?.primaryExamId?.takeIf { id -> catalogExams.any { it.id == id } }
                ?: catalogExams.firstOrNull()?.id
                ?: "jee_main"
        )
    }
    var selectedSubBranch by rememberSaveable {
        mutableStateOf(existingProfile?.primarySubBranch)
    }
    var showOtherExams by rememberSaveable {
        mutableStateOf(selectedExamId !in PrimaryFeaturedExamIds)
    }
    val targetDate = existingProfile?.targetExamDate ?: "2027"

    val chosenExam = remember(catalogExams, selectedExamId) {
        catalogExams.firstOrNull { it.id == selectedExamId }
    }

    // Keep sub-branch synchronized whenever user picks a different exam
    LaunchedEffect(chosenExam?.id, chosenExam?.subBranches) {
        val branches = chosenExam?.subBranches.orEmpty()
        selectedSubBranch = when {
            branches.isEmpty() -> null
            selectedSubBranch in branches -> selectedSubBranch
            else -> branches.first()
        }
    }

    val handleExamTap: (Exam) -> Unit = { exam ->
        selectedExamId = exam.id
        if (exam.subBranches.isEmpty()) {
            selectedSubBranch = null
            // If no sub-branches exist for this exam, open directly when already tapped or on Continue
        } else if (selectedSubBranch !in exam.subBranches) {
            selectedSubBranch = exam.subBranches.first()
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
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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

                TextButton(
                    onClick = {
                        val branch = chosenExam?.subBranches?.takeIf { it.isNotEmpty() }?.let {
                            selectedSubBranch ?: it.first()
                        }
                        onSaveSelection(selectedExamId, branch, listOf(selectedExamId), targetDate)
                    },
                    modifier = Modifier.testTag("onboarding_skip_button")
                ) {
                    Text(
                        text = if (onCancel != null) "Cancel" else "Skip",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            Text(
                text = "What do you prepare for?",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Choose your exam (and sub-branch if available). PYQora will personalize everything for it.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(16.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(featuredExams, key = { it.id }) { exam ->
                    val style = examVisualStyle(exam.id, pyqColors)
                    val isSelected = selectedExamId == exam.id
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OnboardingExamRowCard(
                            title = if (exam.id == "jee_main") "JEE (Main + Advanced)" else exam.shortName,
                            subtitle = buildExamSubtitle(exam),
                            languageBadge = exam.language.takeIf { it != "English" },
                            icon = style.icon,
                            iconTint = style.iconTint,
                            iconBg = style.iconBg,
                            selected = isSelected,
                            onClick = { handleExamTap(exam) },
                            testTag = "exam_card_${exam.id}"
                        )
                        // Show sub-branch selector right below the selected exam ONLY when subBranches exist
                        AnimatedVisibility(visible = isSelected && exam.subBranches.isNotEmpty()) {
                            SubBranchSelectorCard(
                                examShortName = exam.shortName,
                                branches = exam.subBranches,
                                selectedBranch = selectedSubBranch,
                                onSelectBranch = { selectedSubBranch = it }
                            )
                        }
                    }
                }

                // Other / Custom / Hindi Exams expandable section
                if (otherExams.isNotEmpty()) {
                    item {
                        val isOtherSelected = selectedExamId in otherExams.map { it.id }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isOtherSelected) pyqColors.selectedCardBg else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (isOtherSelected) 1.5.dp else 1.dp,
                                color = if (isOtherSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { showOtherExams = !showOtherExams }
                                .testTag("exam_card_other_toggle")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(pyqColors.subtleSurface),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreHoriz,
                                        contentDescription = "Other Exams",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Other & Regional Exams (${otherExams.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Banking, Railway, CAT, CUET, Hindi & Custom Exams",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = if (showOtherExams) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = "Toggle other exams",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (showOtherExams) {
                        items(otherExams, key = { it.id }) { exam ->
                            val style = examVisualStyle(exam.id, pyqColors)
                            val isSelected = selectedExamId == exam.id
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OnboardingExamRowCard(
                                    title = exam.name,
                                    subtitle = buildExamSubtitle(exam),
                                    languageBadge = exam.language.takeIf { it != "English" },
                                    icon = style.icon,
                                    iconTint = style.iconTint,
                                    iconBg = style.iconBg,
                                    selected = isSelected,
                                    onClick = { handleExamTap(exam) },
                                    testTag = "exam_card_${exam.id}"
                                )
                                AnimatedVisibility(visible = isSelected && exam.subBranches.isNotEmpty()) {
                                    SubBranchSelectorCard(
                                        examShortName = exam.shortName,
                                        branches = exam.subBranches,
                                        selectedBranch = selectedSubBranch,
                                        onSelectBranch = { selectedSubBranch = it }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            val continueLabel = when {
                chosenExam == null -> "Continue"
                chosenExam.subBranches.isNotEmpty() && !selectedSubBranch.isNullOrBlank() ->
                    "Continue with ${chosenExam.shortName} ($selectedSubBranch)"
                else -> "Continue with ${chosenExam.shortName}"
            }

            Button(
                onClick = {
                    val branch = chosenExam?.subBranches?.takeIf { it.isNotEmpty() }?.let {
                        selectedSubBranch ?: it.first()
                    }
                    onSaveSelection(selectedExamId, branch, listOf(selectedExamId), targetDate)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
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
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubBranchSelectorCard(
    examShortName: String,
    branches: List<String>,
    selectedBranch: String?,
    onSelectBranch: (String) -> Unit
) {
    val pyqColors = LocalPyqColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = pyqColors.subtleSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp)
            .testTag("sub_branch_selector")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "Select $examShortName Sub-Branch",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(8.dp))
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
        }
    }
}

private fun buildExamSubtitle(exam: Exam): String {
    val parts = mutableListOf<String>()
    if (exam.subBranches.isNotEmpty()) {
        parts.add("Branches: ${exam.subBranches.take(4).joinToString(", ")}")
    } else if (exam.subjects.isNotEmpty()) {
        parts.add(exam.subjects.take(3).joinToString(" • "))
    }
    if (exam.verifiedQuestionCount > 0) {
        parts.add("${exam.verifiedQuestionCount} PYQs")
    }
    return parts.joinToString(" • ").ifBlank { exam.name }
}

@Composable
private fun OnboardingExamRowCard(
    title: String,
    subtitle: String,
    languageBadge: String?,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val pyqColors = LocalPyqColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) pyqColors.selectedCardBg else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!languageBadge.isNullOrBlank()) {
                        Surface(
                            color = pyqColors.amberContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = languageBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = pyqColors.onAmberContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Select",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

private data class ExamVisualStyle(
    val icon: ImageVector,
    val iconTint: Color,
    val iconBg: Color
)

private fun examVisualStyle(examId: String, colors: PyqSemanticColors): ExamVisualStyle = when (examId) {
    "jee_main" -> ExamVisualStyle(Icons.Rounded.School, colors.onAmberContainer, colors.amberContainer)
    "gate_cse" -> ExamVisualStyle(Icons.Rounded.Settings, colors.onNeutralAccentContainer, colors.neutralAccentContainer)
    "upsc_cse" -> ExamVisualStyle(Icons.Rounded.AccountBalance, colors.onCobaltContainer, colors.cobaltContainer)
    "ssc_cgl" -> ExamVisualStyle(Icons.Rounded.Description, colors.onEmeraldContainer, colors.emeraldContainer)
    "neet_ug" -> ExamVisualStyle(Icons.Rounded.MedicalServices, colors.onCoralContainer, colors.coralContainer)
    else -> ExamVisualStyle(Icons.Rounded.School, colors.onCobaltContainer, colors.cobaltContainer)
}
