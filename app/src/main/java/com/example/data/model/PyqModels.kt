package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val avatarUrl: String? = null,
    val primaryExamId: String? = null,
    val primarySubBranch: String? = null,
    val selectedExamIds: List<String> = emptyList(),
    val targetExamDate: String? = null,
    val onboardingCompleted: Boolean = false,
    val planTier: String = "free",
    val aiCallsToday: Int = 0,
    val lastAiResetDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Exam(
    @DocumentId val id: String = "",
    val name: String = "",
    val shortName: String = "",
    val category: String = "",
    val description: String = "",
    val active: Boolean = true,
    val subjects: List<String> = emptyList(),
    val subBranches: List<String> = emptyList(),
    val branchSubjects: Map<String, List<String>> = emptyMap(),
    val subjectChapters: Map<String, List<String>> = emptyMap(),
    val language: String = "English",
    val yearsAvailable: List<Int> = emptyList(),
    val verifiedPaperCount: Int = 0,
    val verifiedQuestionCount: Int = 0,
    val displayOrder: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExamPaper(
    @DocumentId val id: String = "",
    val examId: String = "",
    val examShortName: String = "",
    val year: Int = 2024,
    val shift: String = "",
    val paperCode: String = "",
    val sourceName: String = "",
    val licenceInfo: String = "",
    val questionCount: Int = 0,
    val verificationStatus: String = "verified",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Question(
    @DocumentId val id: String = "",
    val examId: String = "",
    val examShortName: String = "",
    val paperId: String = "",
    val year: Int = 2024,
    val shift: String = "",
    val subBranch: String? = null,
    val subjectName: String = "",
    val topicName: String = "",
    val questionNumber: Int = 1,
    val questionText: String = "",
    val normalizedText: String = "",
    val questionType: String = "MCQ", // MCQ, MSQ, NUMERICAL, TEXT
    val difficulty: String = "Medium", // Easy, Medium, Hard
    val options: List<String> = emptyList(),
    val officialAnswer: String = "",
    val verifiedSolution: String = "",
    val conceptTags: List<String> = emptyList(),
    val importantFormulas: List<String> = emptyList(),
    val verificationStatus: String = "verified", // verified, pending_review, draft, rejected
    val sourceReference: String = "",
    val imageUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminImport(
    @DocumentId val id: String = "",
    val adminUid: String = "",
    val sourceName: String = "",
    val format: String = "JSON", // JSON, CSV, MANUAL, OCR_REVIEW, SEED
    val examId: String = "",
    val totalRecords: Int = 0,
    val importedCount: Int = 0,
    val duplicateSkippedCount: Int = 0,
    val status: String = "completed",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuestionReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val questionId: String = "",
    val examShortName: String = "",
    val reason: String = "",
    val details: String = "",
    val status: String = "open", // open, reviewed, resolved
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Attempt(
    @DocumentId val id: String = "",
    val questionId: String = "",
    val examId: String = "",
    val examShortName: String = "",
    val subjectName: String = "",
    val topicName: String = "",
    val selectedAnswer: String = "",
    val correct: Boolean = false,
    val timeTakenSeconds: Int = 0,
    val practiceMode: String = "viewer", // viewer, untimed, timed, retry
    val sessionId: String? = null,
    @ServerTimestamp val attemptedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Bookmark(
    @DocumentId val id: String = "",
    val questionId: String = "",
    val examId: String = "",
    val examShortName: String = "",
    val subjectName: String = "",
    val topicName: String = "",
    val year: Int = 2024,
    val questionSnippet: String = "",
    val folderTag: String = "General",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyNote(
    @DocumentId val id: String = "",
    val questionId: String? = null,
    val examShortName: String? = null,
    val topicName: String? = null,
    val title: String = "",
    val noteText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatSession(
    @DocumentId val id: String = "",
    val questionId: String? = null,
    val examShortName: String? = null,
    val title: String = "",
    val questionSnapshot: String? = null,
    val lastMessagePreview: String = "",
    val messageCount: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val role: String = "user", // user, assistant
    val content: String = "",
    val hasImage: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

// --- AI, MATCHING & ANALYTICS DOMAIN MODELS ---

enum class MatchStatus(val wireValue: String, val label: String) {
    EXACT("exact", "Exact Historical PYQ Match"),
    NEAR("near", "Near Match (Possible PYQ Variant)"),
    CONCEPT("concept", "Conceptually Similar PYQs"),
    NONE("none", "No Exact Historical Match");

    companion object {
        fun fromWire(value: String?): MatchStatus =
            entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: NONE
    }
}

data class MatchedPyq(
    val question: Question,
    val matchStatus: MatchStatus,
    val confidencePercent: Int,
    val reason: String
)

data class VisionExtractionResult(
    val extractedText: String,
    val detectedOptions: List<String>,
    val equations: List<String>,
    val diagramDescription: String,
    val confidencePercent: Int,
    val warnings: List<String>
)

data class AiExplanationResult(
    val matchStatus: MatchStatus,
    val questionId: String?,
    val exam: String?,
    val year: Int?,
    val subject: String?,
    val topic: String?,
    val confidence: Int,
    val answer: String,
    val isOfficialAnswerVerified: Boolean,
    val solutionSteps: List<String>,
    val conceptExplanation: String,
    val importantFormulas: List<String>,
    val shortcutMethod: String,
    val incorrectOptionsAnalysis: List<String>,
    val relatedQuestionIds: List<String>,
    val warnings: List<String>
)

data class IdentificationPipelineResult(
    val inputQuery: String,
    val visionExtraction: VisionExtractionResult?,
    val topMatchStatus: MatchStatus,
    val exactMatches: List<MatchedPyq>,
    val possibleMatches: List<MatchedPyq>,
    val conceptualMatches: List<MatchedPyq>,
    val aiExplanation: AiExplanationResult?
)

data class YearFrequency(
    val year: Int,
    val count: Int
)

data class TopicAnalytics(
    val examId: String,
    val examShortName: String,
    val subjectName: String,
    val topicName: String,
    val totalRecordedPyqs: Int,
    val availablePapersCount: Int,
    val coveredYears: List<Int>,
    val yearWiseFrequencies: List<YearFrequency>,
    val lastRecordedYear: Int?,
    val yearsWithoutRecordedQuestions: List<Int>,
    val difficultyDistribution: Map<String, Int>,
    val repeatedConcepts: List<Pair<String, Int>>,
    val relatedClusterQuestions: List<Question>,
    val coverageNote: String
)

data class PracticeConfig(
    val examId: String = "",
    val subBranch: String? = null,
    val subjectName: String = "All subjects",
    val topicName: String = "All chapters",
    val yearFilter: Int? = null,
    val difficultyFilter: String = "All",
    val questionTypeFilter: String = "All types",
    val statusFilter: String = "All status",
    val questionCount: Int = 5,
    val timedMode: Boolean = false,
    val durationMinutes: Int = 10,
    val immediateFeedback: Boolean = true,
    val aiGeneratedMode: Boolean = false
)

data class PracticeSessionState(
    val sessionId: String,
    val config: PracticeConfig,
    val questions: List<Question>,
    val isAiGeneratedPractice: Boolean = false,
    val currentIndex: Int = 0,
    val answers: Map<String, String> = emptyMap(),
    val submittedQuestionIds: Set<String> = emptySet(),
    val elapsedSeconds: Int = 0,
    val finished: Boolean = false
)
