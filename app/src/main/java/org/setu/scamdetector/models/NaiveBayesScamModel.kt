package org.setu.scamdetector.models

import android.content.Context
import android.util.Log
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.BufferedReader
import java.io.InputStreamReader

/*
 * Naive Bayes classifier - loads a model trained with sklearn and runs predictions
 * - sklearn MultinomialNB docs (where class_log_prior and feature_log_prob come from):
 *   https://scikit-learn.org/stable/modules/generated/sklearn.naive_bayes.MultinomialNB.html
 * - bag of words explanation (why mark words as present/absent):
 *   https://scikit-learn.org/stable/modules/feature_extraction.html#text-feature-extraction
 */
class NaiveBayesScamModel(private val context: Context) {

    private var vocab: Map<String, Int>? = null
    private var classLogPrior: FloatArray? = null
    private var featureLogProb: Array<FloatArray>? = null

    // loads the vocab and model weights from assets — skips if already loaded
    fun loadIfNeeded() {
        if (vocab != null && classLogPrior != null) return

        // read the word-to-index mapping from vocab.json
        val vocabJson = context.assets.open("vocab.json").use { input ->
            BufferedReader(InputStreamReader(input)).readText()
        }
        val jsonObj = Json.parseToJsonElement(vocabJson).jsonObject
        vocab = jsonObj.mapValues { it.value.jsonPrimitive.content.toInt() }

        Log.d("NBModel", "Loaded vocab size=${vocab!!.size}")

        // load npz model file
        val entries = NpzReader.readEntriesFromAssets(context, "nb_model.npz")

        classLogPrior = NpyParser.parseFloatArray(entries["class_log_prior.npy"]!!)
        Log.d("NBModel", "classLogPrior size=${classLogPrior!!.size}")

        // word probabilities for each class
        val flatProbs = NpyParser.parseFloatArray(entries["feature_log_prob.npy"]!!)
        val numClasses = classLogPrior!!.size
        val numFeatures = flatProbs.size / numClasses
        featureLogProb = Array(numClasses) { c ->
            FloatArray(numFeatures) { f -> flatProbs[c * numFeatures + f] }
        }
        Log.d("NBModel", "featureLogProb classes=$numClasses features=$numFeatures")
    }

    fun predict(text: String): ScamAnalysisResult {
        loadIfNeeded()

        val v = vocab!!
        val prior = classLogPrior!!
        val logProb = featureLogProb!!

        // split the message into words
        val tokens = text.lowercase().split(Regex("\\s+"))

        // check which words from the message are in the vocab
        val features = IntArray(v.size)
        for (token in tokens) {
            val idx = v[token]
            if (idx != null) features[idx] = 1
        }
        // also check pairs of words
        for (i in 0 until tokens.size - 1) {
            val bigram = "${tokens[i]} ${tokens[i + 1]}"
            val idx = v[bigram]
            if (idx != null) features[idx] = 1
        }

        // score each class 0 = safe 1 = scam
        val scores = FloatArray(prior.size)
        for (c in prior.indices) {
            scores[c] = prior[c]
            for (f in features.indices) {
                if (features[f] > 0) scores[c] += logProb[c][f]
            }
        }

        val isScam = scores[1] > scores[0]

        // convert score difference into a percentage
        val diff = scores[1] - scores[0]
        val rawScore = (50 + (diff * 10)).toInt().coerceIn(0, 100)

        val reasons = mutableListOf<String>()
        if (isScam) reasons.add("We flagged this as a scam")
        else reasons.add("We thinks this looks safe")

        val minWordLen = 5
        val flaggedWords = mutableListOf<String>()

        val minScamDiff = 1.0f
        for (token in tokens) {
            if (token.length < minWordLen) continue
            val idx = v[token] ?: continue
            val diff = logProb[1][idx] - logProb[0][idx]
            if (features[idx] > 0 && diff >= minScamDiff) {
                flaggedWords.add(token)
            }
        }
        // also check two-word phrases (bigrams) for flagging
        for (i in 0 until tokens.size - 1) {
            val bigram = "${tokens[i]} ${tokens[i + 1]}"
            val idx = v[bigram] ?: continue
            val diff = logProb[1][idx] - logProb[0][idx]
            if (features[idx] > 0 && diff >= minScamDiff) {
                flaggedWords.add(bigram)
            }
        }

        Log.d("NBModel", "scores=${scores.toList()} isScam=$isScam score=$rawScore flagged=$flaggedWords")

        return ScamAnalysisResult(isScam = isScam, score = rawScore, reasons = reasons, flaggedWords = flaggedWords)
    }
}