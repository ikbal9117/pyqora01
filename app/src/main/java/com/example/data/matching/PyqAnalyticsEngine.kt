package com.example.data.matching

import com.example.data.model.Exam
import com.example.data.model.ExamPaper
import com.example.data.model.Question
import com.example.data.model.TopicAnalytics
import com.example.data.model.YearFrequency

/**
 * Deterministic PYQ Intelligence Analytics Engine.
 * Calculates all topic frequencies, year distributions, difficulty splits, and dataset coverage
 * strictly from verified database records — never from LLM guesses.
 */
object PyqAnalyticsEngine {

    fun computeTopicAnalytics(
        exam: Exam,
        topicName: String,
        allVerifiedQuestions: List<Question>,
        allVerifiedPapers: List<ExamPaper>
    ): TopicAnalytics {
        val examQuestions = allVerifiedQuestions.filter { it.examId == exam.id }
        val examPapers = allVerifiedPapers.filter { it.examId == exam.id }

        val coveredYears = (examPapers.map { it.year } + examQuestions.map { it.year })
            .distinct()
            .sorted()

        val topicQuestions = examQuestions.filter {
            it.topicName.equals(topicName, ignoreCase = true)
        }

        val subjectName = topicQuestions.firstOrNull()?.subjectName ?: exam.subjects.firstOrNull().orEmpty()

        val yearCountsMap = topicQuestions.groupingBy { it.year }.eachCount()
        val yearWise = coveredYears.map { yr ->
            YearFrequency(year = yr, count = yearCountsMap[yr] ?: 0)
        }

        val lastRecordedYear = topicQuestions.maxOfOrNull { it.year }
        val yearsWithout = yearWise.filter { it.count == 0 }.map { it.year }

        val difficultyDist = mapOf(
            "Easy" to topicQuestions.count { it.difficulty.equals("Easy", ignoreCase = true) },
            "Medium" to topicQuestions.count { it.difficulty.equals("Medium", ignoreCase = true) },
            "Hard" to topicQuestions.count { it.difficulty.equals("Hard", ignoreCase = true) }
        )

        val repeatedConcepts = topicQuestions
            .flatMap { it.conceptTags }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(6)
            .map { it.key to it.value }

        val paperCount = examPapers.size.coerceAtLeast(
            examQuestions.map { it.paperId }.distinct().size
        )

        val coverageNote = if (paperCount == 0) {
            "Historical analysis is unavailable because this dataset does not contain verified papers for ${exam.shortName} yet."
        } else {
            val yearSpan = if (coveredYears.size >= 2) {
                "${coveredYears.first()}–${coveredYears.last()}"
            } else {
                coveredYears.firstOrNull()?.toString() ?: "N/A"
            }
            "Based on $paperCount verified paper(s) across $yearSpan in the current dataset. Historical frequency reflects recorded papers only and is not a guaranteed future exam prediction."
        }

        return TopicAnalytics(
            examId = exam.id,
            examShortName = exam.shortName,
            subjectName = subjectName,
            topicName = topicName,
            totalRecordedPyqs = topicQuestions.size,
            availablePapersCount = paperCount,
            coveredYears = coveredYears,
            yearWiseFrequencies = yearWise,
            lastRecordedYear = lastRecordedYear,
            yearsWithoutRecordedQuestions = yearsWithout,
            difficultyDistribution = difficultyDist,
            repeatedConcepts = repeatedConcepts,
            relatedClusterQuestions = topicQuestions.sortedByDescending { it.year },
            coverageNote = coverageNote
        )
    }

    fun getTopicsForExam(examId: String, questions: List<Question>): List<Pair<String, Int>> {
        return questions
            .filter { it.examId == examId }
            .groupingBy { it.topicName }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key to it.value }
    }
}
