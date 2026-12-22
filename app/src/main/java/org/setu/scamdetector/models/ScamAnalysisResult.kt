package org.setu.scamdetector.models

// holds the output from the Naive Bayes classifier after analysing a message
data class ScamAnalysisResult(
    val isScam: Boolean,           // true if the model thinks it is a scam
    val score: Int,                // confidence as a percentage 0–100
    val reasons: List<String>,     // short explanation shown to the user
    val flaggedWords: List<String> = emptyList() // words that pushed the score up
)