package com.example.data.ai

import android.graphics.Bitmap
import com.example.data.model.AiExplanationResult
import com.example.data.model.ChatMessage
import com.example.data.model.Exam
import com.example.data.model.MatchedPyq
import com.example.data.model.Question
import com.example.data.model.VisionExtractionResult
import kotlinx.coroutines.flow.Flow

/**
 * Modular AI engine contract for PyQ Copilot.
 * Allows swapping or adding providers (e.g., Firebase AI Logic / Gemini or a custom backend proxy)
 * without changing UI or domain logic.
 */
interface AiEngineProvider {
    val providerName: String

    suspend fun extractQuestionFromImage(bitmap: Bitmap): VisionExtractionResult

    suspend fun extractQuestionsFromPdfPages(
        exam: Exam,
        defaultYear: Int,
        defaultShift: String,
        sourceName: String,
        pageBitmaps: List<Bitmap>,
        pageRangeLabel: String
    ): List<Question>

    suspend fun explainQuestion(
        queryText: String,
        primaryMatch: MatchedPyq?,
        similarMatches: List<MatchedPyq>
    ): AiExplanationResult

    fun streamQuestionChat(
        questionContext: Question?,
        fallbackSnapshot: String?,
        history: List<ChatMessage>,
        userPrompt: String,
        attachedImage: Bitmap? = null
    ): Flow<String>

    suspend fun generatePracticeQuestions(
        examName: String,
        subjectName: String,
        topicName: String,
        difficulty: String,
        count: Int
    ): List<Question>
}
