package com.example.data.matching

import com.example.data.model.MatchStatus
import com.example.data.model.MatchedPyq
import com.example.data.model.Question
import kotlin.math.sqrt

/**
 * Multi-stage deterministic PYQ matching & similarity engine:
 * 1. Text normalization & stop-word filtering
 * 2. Exact normalized fingerprint match
 * 3. Token Jaccard & cosine similarity for near/variant matches
 * 4. Concept/topic/formula overlap for conceptual & similar PYQ retrieval
 *
 * Never labels a conceptually similar question as an exact duplicate.
 */
object PyqMatcher {

    private val stopWords = setOf(
        "the", "is", "are", "was", "were", "a", "an", "of", "in", "to", "for",
        "on", "at", "by", "with", "from", "as", "that", "this", "which", "what",
        "be", "has", "have", "it", "or", "and", "if", "then", "than", "into",
        "find", "value", "following", "given", "question", "option", "correct"
    )

    fun normalizeText(input: String): String {
        return input
            .lowercase()
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun tokenize(normalized: String): Set<String> {
        return normalized
            .split(" ")
            .filter { it.length >= 2 && it !in stopWords }
            .toSet()
    }

    private fun tokenFrequency(normalized: String): Map<String, Double> {
        val counts = mutableMapOf<String, Double>()
        normalized.split(" ")
            .filter { it.length >= 2 && it !in stopWords }
            .forEach { token -> counts[token] = (counts[token] ?: 0.0) + 1.0 }
        return counts
    }

    private fun cosineSimilarity(a: Map<String, Double>, b: Map<String, Double>): Double {
        if (a.isEmpty() || b.isEmpty()) return 0.0
        var dot = 0.0
        var magA = 0.0
        var magB = 0.0
        for ((k, v) in a) {
            magA += v * v
            b[k]?.let { dot += v * it }
        }
        for ((_, v) in b) {
            magB += v * v
        }
        val denom = sqrt(magA) * sqrt(magB)
        return if (denom == 0.0) 0.0 else dot / denom
    }

    fun matchQueryAgainstCatalog(
        queryText: String,
        catalog: List<Question>,
        examFilterId: String? = null
    ): List<MatchedPyq> {
        val normQuery = normalizeText(queryText)
        if (normQuery.length < 4 || catalog.isEmpty()) return emptyList()

        val queryTokens = tokenize(normQuery)
        val queryVec = tokenFrequency(normQuery)
        val filtered = if (!examFilterId.isNullOrBlank()) {
            catalog.filter { it.examId == examFilterId }
        } else {
            catalog
        }

        val scored = filtered.mapNotNull { question ->
            val normQ = question.normalizedText.ifBlank { normalizeText(question.questionText) }
            val qTokens = tokenize(normQ)
            val qVec = tokenFrequency(normQ)

            // Stage 1: Exact or substring fingerprint match
            if (normQ == normQuery || (normQuery.length >= 28 && normQ.contains(normQuery)) || (normQ.length >= 28 && normQuery.contains(normQ))) {
                return@mapNotNull MatchedPyq(
                    question = question,
                    matchStatus = MatchStatus.EXACT,
                    confidencePercent = 98,
                    reason = "Exact text fingerprint match with verified ${question.examShortName} ${question.year} paper."
                )
            }

            // Stage 2: Token Jaccard + Cosine similarity
            val intersection = queryTokens.intersect(qTokens).size
            val union = queryTokens.union(qTokens).size
            val jaccard = if (union == 0) 0.0 else intersection.toDouble() / union.toDouble()
            val cosine = cosineSimilarity(queryVec, qVec)

            // Stage 3: Concept/Topic overlap
            val conceptBag = (question.conceptTags + listOf(question.topicName, question.subjectName))
                .flatMap { tokenize(normalizeText(it)) }
                .toSet()
            val conceptOverlap = queryTokens.intersect(conceptBag).size
            val conceptBoost = (conceptOverlap * 0.08).coerceAtMost(0.24)

            val combined = (cosine * 0.65) + (jaccard * 0.35)

            when {
                combined >= 0.78 -> MatchedPyq(
                    question = question,
                    matchStatus = MatchStatus.EXACT,
                    confidencePercent = (combined * 100).toInt().coerceIn(85, 97),
                    reason = "High lexical & structural alignment with ${question.examShortName} ${question.year}."
                )
                combined >= 0.42 -> MatchedPyq(
                    question = question,
                    matchStatus = MatchStatus.NEAR,
                    confidencePercent = (combined * 100).toInt().coerceIn(55, 84),
                    reason = "Near match — similar wording or numerical variation in ${question.topicName}."
                )
                (combined + conceptBoost) >= 0.22 || conceptOverlap >= 2 -> MatchedPyq(
                    question = question,
                    matchStatus = MatchStatus.CONCEPT,
                    confidencePercent = ((combined + conceptBoost) * 100).toInt().coerceIn(30, 68),
                    reason = "Conceptually related in ${question.subjectName} → ${question.topicName}."
                )
                else -> null
            }
        }

        return scored.sortedWith(
            compareBy<MatchedPyq> {
                when (it.matchStatus) {
                    MatchStatus.EXACT -> 0
                    MatchStatus.NEAR -> 1
                    MatchStatus.CONCEPT -> 2
                    MatchStatus.NONE -> 3
                }
            }.thenByDescending { it.confidencePercent }
        )
    }

    fun findSimilarQuestions(
        source: Question,
        catalog: List<Question>,
        limit: Int = 6
    ): List<MatchedPyq> {
        val sourceNorm = source.normalizedText.ifBlank { normalizeText(source.questionText) }
        val sourceVec = tokenFrequency(sourceNorm)
        val sourceTags = source.conceptTags.map { it.lowercase() }.toSet()

        return catalog
            .asSequence()
            .filter { it.id != source.id }
            .mapNotNull { candidate ->
                val sameTopic = candidate.topicName.equals(source.topicName, ignoreCase = true)
                val sameSubject = candidate.subjectName.equals(source.subjectName, ignoreCase = true)
                val tagOverlap = candidate.conceptTags.map { it.lowercase() }.toSet().intersect(sourceTags)
                val candVec = tokenFrequency(candidate.normalizedText.ifBlank { normalizeText(candidate.questionText) })
                val cosine = cosineSimilarity(sourceVec, candVec)

                val score = (if (sameTopic) 0.45 else 0.0) +
                    (if (sameSubject) 0.15 else 0.0) +
                    (tagOverlap.size * 0.14).coerceAtMost(0.28) +
                    (cosine * 0.40)

                if (score < 0.25) return@mapNotNull null

                val status = if (cosine >= 0.55) MatchStatus.NEAR else MatchStatus.CONCEPT
                val reason = buildString {
                    if (sameTopic) append("Same topic (${candidate.topicName})")
                    else if (sameSubject) append("Same subject (${candidate.subjectName})")
                    if (tagOverlap.isNotEmpty()) {
                        if (isNotEmpty()) append(" • ")
                        append("Shared concept: ${tagOverlap.first()}")
                    }
                    if (isEmpty()) append("Semantic structure similarity")
                }

                MatchedPyq(
                    question = candidate,
                    matchStatus = status,
                    confidencePercent = (score * 100).toInt().coerceIn(35, 92),
                    reason = reason
                )
            }
            .sortedByDescending { it.confidencePercent }
            .take(limit)
            .toList()
    }
}
