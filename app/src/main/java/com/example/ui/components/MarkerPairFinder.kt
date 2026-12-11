package com.example.ui.components

import com.example.domain.model.ConstitutionDocument
import com.example.domain.model.LegalTerm
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class TextWordToken(
    val text: String,
    val start: Int,
    val endExclusive: Int
) {
    val range: IntRange get() = start until endExclusive
}

data class OppositeMatchResult(
    val bestMatch: String,
    val candidates: List<String>
)

object MarkerPairFinder {

    private val ltRuStemPairs: List<Pair<String, String>> = listOf(
        "valstyb" to "государств",
        "kalb" to "язык",
        "sostin" to "столиц",
        "pilie" to "граждан",
        "įstatym" to "закон",
        "teism" to "суд",
        "seim" to "сейм",
        "prezident" to "президент",
        "vyriausyb" to "правительств",
        "ministr" to "министр",
        "pirminink" to "председател",
        "teis" to "прав",
        "pareig" to "должност",
        "pareig" to "обязан",
        "prival" to "обязан",
        "prival" to "долж",
        "žmog" to "человек",
        "asmuo" to "лицо",
        "asmen" to "лиц",
        "šeim" to "сем",
        "mokyt" to "обуч",
        "moksl" to "наук",
        "darb" to "труд",
        "darb" to "работ",
        "nuosavyb" to "собственност",
        "savivald" to "самоуправлен",
        "rinkim" to "выбор",
        "bals" to "голос",
        "kadencij" to "срок",
        "saugom" to "охран",
        "gyn" to "защи",
        "gin" to "защи",
        "gali" to "может",
        "negali" to "не может",
        "turi" to "имеет",
        "yra" to "является",
        "kiekvien" to "кажд",
        "niek" to "никт",
        "vis" to "все",
        "pagal" to "согласн",
        "be" to "без",
        "nuo" to "от",
        "iki" to "до",
        "per" to "в течение",
        "kartu" to "одновременно",
        "laikin" to "времен",
        "slapt" to "тайн",
        "vieš" to "публичн",
        "lyg" to "равн",
        "laisv" to "свобод",
        "atsakomyb" to "ответственност",
        "bausm" to "наказ",
        "nusikalt" to "преступлен",
        "kalt" to "винов",
        "teritorij" to "территор",
        "sien" to "границ",
        "herb" to "герб",
        "vėliav" to "флаг",
        "himn" to "гимн",
        "religij" to "религи",
        "tikėjim" to "вер",
        "žod" to "слов",
        "spaud" to "печат",
        "informacij" to "информац",
        "būst" to "жилищ",
        "susirašinėjim" to "переписк",
        "nuomon" to "мнен",
        "įsitikinim" to "убежден",
        "taik" to "мир",
        "kar" to "воен",
        "ginkluot" to "вооружен",
        "pajėg" to "сил",
        "biudžet" to "бюджет",
        "mokest" to "налог",
        "pinig" to "дене",
        "bank" to "банк",
        "kontrol" to "контрол",
        "prokuror" to "прокурор",
        "prokuratūr" to "прокуратур",
        "teisingum" to "правосуд",
        "garant" to "гарант",
        "nutarim" to "постановлен",
        "dekret" to "указ",
        "įsakym" to "приказ",
        "sutart" to "договор",
        "tarptaut" to "международн",
        "užsien" to "иностран",
        "gyventoj" to "жител",
        "gyventoj" to "населен",
        "vaik" to "дет",
        "tėv" to "родител",
        "motin" to "матер",
        "sveik" to "здоров",
        "aplink" to "окружающ",
        "gamt" to "природ",
        "žem" to "земл",
        "mišk" to "лес",
        "vand" to "вод",
        "turt" to "имуществ",
        "paveld" to "наслед",
        "kūryb" to "творчеств",
        "kultūr" to "культур",
        "krikšt" to "крещ",
        "santuok" to "брак",
        "skyryb" to "расторж",
        "garb" to "чест",
        "orum" to "достоинств",
        "gyvyb" to "жизн",
        "skund" to "жалоб",
        "atleid" to "освобожд",
        "skir" to "назнача",
        "renk" to "избира",
        "priim" to "принима",
        "keič" to "изменя",
        "galioj" to "действу",
        "įsigalioj" to "вступает",
        "skelb" to "обнароду",
        "pritarim" to "одобрен",
        "sutikim" to "соглас",
        "sprendim" to "решен",
        "nuosprend" to "приговор",
        "patais" to "поправ",
        "straipsn" to "стать",
        "skirsn" to "глав",
        "pirm" to "перв",
        "antr" to "втор",
        "treč" to "трет",
        "ketvir" to "четвер",
        "penk" to "пят",
        "met" to "лет",
        "met" to "год",
        "dien" to "дн",
        "valand" to "час",
        "mėnes" to "месяц"
    )

    private val shortFunctionWordsLt = setOf(
        "ir", "ar", "o", "su", "be", "į", "iš", "už", "po", "nuo", "iki", "per", "dėl",
        "kad", "jei", "nes", "kaip", "kur", "kas", "tai", "ši", "šis", "jo", "jos", "jų",
        "jų", "jam", "jai", "ji", "jis", "jie", "jos"
    )

    private val shortFunctionWordsRu = setOf(
        "и", "или", "а", "но", "в", "во", "с", "со", "к", "ко", "по", "о", "об", "от",
        "до", "за", "на", "из", "у", "без", "при", "для", "что", "как", "если", "то",
        "его", "ее", "её", "их", "он", "она", "они", "это", "не", "ни", "же", "ли"
    )

    fun extractWordTokens(text: String): List<TextWordToken> {
        val tokens = mutableListOf<TextWordToken>()
        var i = 0
        while (i < text.length) {
            if (isWordChar(text[i])) {
                val start = i
                while (i < text.length && isWordChar(text[i])) {
                    i++
                }
                tokens.add(TextWordToken(text.substring(start, i), start, i))
            } else {
                i++
            }
        }
        return tokens
    }

    fun findWordTokenAtOffset(text: String, offset: Int): TextWordToken? {
        if (text.isEmpty()) return null
        val safeOffset = offset.coerceIn(0, text.length - 1)
        val tokens = extractWordTokens(text)
        return tokens.firstOrNull { safeOffset in it.start until it.endExclusive }
            ?: tokens.firstOrNull { safeOffset == it.endExclusive }
            ?: tokens.minByOrNull { token ->
                when {
                    safeOffset < token.start -> token.start - safeOffset
                    safeOffset >= token.endExclusive -> safeOffset - token.endExclusive + 1
                    else -> 0
                }
            }?.takeIf { nearest ->
                abs(safeOffset - nearest.start) <= 1 || abs(safeOffset - nearest.endExclusive) <= 1
            }
    }

    fun expandSelectionRange(
        text: String,
        currentRange: IntRange,
        expandLeft: Boolean,
        maxWords: Int = 8
    ): IntRange? {
        val tokens = extractWordTokens(text)
        if (tokens.isEmpty()) return null
        val firstIdx = tokens.indexOfFirst { it.endExclusive > currentRange.first }
        val lastIdx = tokens.indexOfLast { it.start <= currentRange.last }
        if (firstIdx < 0 || lastIdx < firstIdx) return null
        if ((lastIdx - firstIdx + 1) >= maxWords) return null

        return if (expandLeft) {
            if (firstIdx == 0) null else tokens[firstIdx - 1].start..tokens[lastIdx].endExclusive - 1
        } else {
            if (lastIdx >= tokens.lastIndex) null else tokens[firstIdx].start..tokens[lastIdx + 1].endExclusive - 1
        }
    }

    fun combineRangeWithToken(
        text: String,
        currentRange: IntRange,
        tappedRange: IntRange,
        maxWords: Int = 8
    ): IntRange? {
        val tokens = extractWordTokens(text)
        if (tokens.isEmpty()) return null
        val curFirst = tokens.indexOfFirst { it.endExclusive > currentRange.first }
        val curLast = tokens.indexOfLast { it.start <= currentRange.last }
        val tapIdx = tokens.indexOfFirst { it.start == tappedRange.first && it.endExclusive - 1 == tappedRange.last }
            .takeIf { it >= 0 }
            ?: tokens.indexOfFirst { tappedRange.first in it.start until it.endExclusive }
        if (curFirst < 0 || curLast < curFirst || tapIdx < 0) return null

        val newFirst = min(curFirst, tapIdx)
        val newLast = max(curLast, tapIdx)
        if ((newLast - newFirst + 1) > maxWords) return null
        return tokens[newFirst].start until tokens[newLast].endExclusive
    }

    fun countWordsInRange(text: String, range: IntRange): Int {
        if (text.isBlank()) return 0
        return extractWordTokens(text).count { token ->
            token.start <= range.last && token.endExclusive > range.first
        }
    }

    fun findOppositeLanguageMatches(
        sourceText: String,
        sourceRange: IntRange,
        targetText: String,
        isSourceLithuanian: Boolean,
        document: ConstitutionDocument? = null,
        datasetTerms: List<LegalTerm> = emptyList()
    ): OppositeMatchResult {
        val sourcePhrase = sourceText.substring(
            sourceRange.first.coerceIn(0, sourceText.length),
            (sourceRange.last + 1).coerceIn(0, sourceText.length)
        ).trim()
        if (sourcePhrase.isBlank() || targetText.isBlank()) {
            return OppositeMatchResult(bestMatch = "", candidates = emptyList())
        }

        val sourceTokens = extractWordTokens(sourceText)
        val targetTokens = extractWordTokens(targetText)
        if (targetTokens.isEmpty()) {
            return OppositeMatchResult(bestMatch = "", candidates = emptyList())
        }

        val sourceSentences = splitSentenceBounds(sourceText)
        val targetSentences = splitSentenceBounds(targetText)
        val sourceSentenceIndex = sourceSentences.indexOfFirst { bounds ->
            sourceRange.first >= bounds.first && sourceRange.first <= bounds.last
        }.coerceAtLeast(0)

        val scopedTargetTokens = if (sourceSentences.size == targetSentences.size && sourceSentenceIndex in targetSentences.indices) {
            val tgtBounds = targetSentences[sourceSentenceIndex]
            val inside = targetTokens.filter { it.start >= tgtBounds.first && it.endExclusive <= tgtBounds.last + 1 }
            inside.ifEmpty { targetTokens }
        } else {
            targetTokens
        }

        val sourceSentenceBounds = sourceSentences.getOrNull(sourceSentenceIndex)
        val scopedSourceTokens = if (sourceSentenceBounds != null) {
            sourceTokens.filter { it.start >= sourceSentenceBounds.first && it.endExclusive <= sourceSentenceBounds.last + 1 }
                .ifEmpty { sourceTokens }
        } else {
            sourceTokens
        }

        val srcPosIndex = scopedSourceTokens.indexOfFirst { it.start >= sourceRange.first }.coerceAtLeast(0)
        val srcRelPos = if (scopedSourceTokens.size > 1) {
            srcPosIndex.toFloat() / (scopedSourceTokens.size - 1).toFloat()
        } else {
            0.5f
        }

        val sourceWords = extractWordTokens(sourcePhrase).map { it.text.lowercase() }
        val isShortSource = sourceWords.size == 1 && sourceWords.first().length <= 3

        val termHints = collectDatasetTermTargetHints(sourcePhrase, isSourceLithuanian, datasetTerms)
        val docCoOccScores = computeDocumentCoOccurrence(
            sourceWords = sourceWords,
            targetTokens = scopedTargetTokens,
            isSourceLithuanian = isSourceLithuanian,
            document = document
        )

        val candidatePool = mutableListOf<Pair<String, Float>>()

        scopedTargetTokens.forEachIndexed { idx, token ->
            val tgtRelPos = if (scopedTargetTokens.size > 1) {
                idx.toFloat() / (scopedTargetTokens.size - 1).toFloat()
            } else {
                0.5f
            }
            val score = scoreSingleCandidate(
                sourceWords = sourceWords,
                targetWord = token.text,
                isSourceLithuanian = isSourceLithuanian,
                isShortSource = isShortSource,
                posSimilarity = 1f - abs(srcRelPos - tgtRelPos),
                termHints = termHints,
                docCoOccScore = docCoOccScores[token.text.lowercase()] ?: 0f
            )
            candidatePool.add(token.text to score)
        }

        val maxWindow = min(scopedTargetTokens.size, max(sourceWords.size + 1, 2).coerceAtMost(6))
        val windowSizes = if (sourceWords.size >= 2 && maxWindow >= 2) (2..maxWindow).toList() else emptyList()
        for (windowSize in windowSizes) {
            for (i in 0..(scopedTargetTokens.size - windowSize)) {
                val windowTokens = scopedTargetTokens.subList(i, i + windowSize)
                val phrase = targetText.substring(windowTokens.first().start, windowTokens.last().endExclusive)
                val tgtRelPos = if (scopedTargetTokens.size > 1) {
                    i.toFloat() / (scopedTargetTokens.size - 1).toFloat()
                } else {
                    0.5f
                }
                val perWordSum = windowTokens.sumOf { wt ->
                    scoreSingleCandidate(
                        sourceWords = sourceWords,
                        targetWord = wt.text,
                        isSourceLithuanian = isSourceLithuanian,
                        isShortSource = false,
                        posSimilarity = 1f - abs(srcRelPos - tgtRelPos),
                        termHints = termHints,
                        docCoOccScore = docCoOccScores[wt.text.lowercase()] ?: 0f
                    ).toDouble()
                }.toFloat() / windowSize.toFloat()

                val coveredSourceWords = sourceWords.count { srcWord ->
                    windowTokens.any { wt ->
                        val tgt = wt.text.lowercase()
                        stemPairMatches(srcWord, tgt, isSourceLithuanian) ||
                            transliterationSimilarity(srcWord, tgt, isSourceLithuanian) >= 0.62f ||
                            (srcWord.any { it.isDigit() } && srcWord == tgt)
                    }
                }
                val coverageBonus = coveredSourceWords * 1.6f
                val lengthPenalty = abs(windowSize - sourceWords.size) * 0.35f
                val spanBonus = if (termHints.any { phrase.lowercase().contains(it) }) 2.0f else 0.7f
                candidatePool.add(phrase to (perWordSum + spanBonus + coverageBonus - lengthPenalty))
            }
        }

        val ranked = candidatePool
            .groupBy { it.first }
            .map { (text, entries) -> text to entries.maxOf { it.second } }
            .sortedByDescending { it.second }
            .map { it.first }

        val best = ranked.firstOrNull().orEmpty()
        return OppositeMatchResult(
            bestMatch = best,
            candidates = ranked.take(6)
        )
    }

    private fun scoreSingleCandidate(
        sourceWords: List<String>,
        targetWord: String,
        isSourceLithuanian: Boolean,
        isShortSource: Boolean,
        posSimilarity: Float,
        termHints: Set<String>,
        docCoOccScore: Float
    ): Float {
        val tgtLower = targetWord.lowercase()
        var score = posSimilarity * 0.9f

        if (!isShortSource) {
            val isStopword = if (isSourceLithuanian) tgtLower in shortFunctionWordsRu else tgtLower in shortFunctionWordsLt
            if (isStopword || tgtLower.length <= 2) {
                score -= 1.5f
            }
        }

        for (src in sourceWords) {
            if (src.any { it.isDigit() } && src == tgtLower) {
                score += 6.0f
            }

            if (stemPairMatches(src, tgtLower, isSourceLithuanian)) {
                score += 4.2f
            }

            val translitSim = transliterationSimilarity(src, tgtLower, isSourceLithuanian)
            if (translitSim >= 0.62f) {
                score += translitSim * 3.8f
            }
        }

        if (termHints.any { hint -> tgtLower == hint || (hint.length >= 4 && tgtLower.startsWith(hint.take(4))) }) {
            score += 4.5f
        }

        score += docCoOccScore * 3.5f
        return score
    }

    private fun stemPairMatches(srcWord: String, tgtWord: String, isSourceLithuanian: Boolean): Boolean {
        return ltRuStemPairs.any { (ltStem, ruStem) ->
            if (isSourceLithuanian) {
                matchesStem(srcWord, ltStem) && matchesStem(tgtWord, ruStem)
            } else {
                matchesStem(srcWord, ruStem) && matchesStem(tgtWord, ltStem)
            }
        }
    }

    private fun matchesStem(word: String, stem: String): Boolean {
        return if (stem.length <= 3) {
            word == stem || (stem.length == 3 && word.startsWith(stem))
        } else {
            word.startsWith(stem)
        }
    }

    private fun collectDatasetTermTargetHints(
        sourcePhrase: String,
        isSourceLithuanian: Boolean,
        datasetTerms: List<LegalTerm>
    ): Set<String> {
        if (datasetTerms.isEmpty()) return emptySet()
        val srcLower = sourcePhrase.lowercase()
        val hints = mutableSetOf<String>()
        for (term in datasetTerms) {
            val ltClean = term.termLt.substringBefore("(").trim().lowercase()
            val ruClean = term.translationRu.lowercase()
            val matched = if (isSourceLithuanian) {
                ltClean == srcLower || (srcLower.length >= 5 && ltClean.contains(srcLower.take(5)))
            } else {
                ruClean == srcLower || (srcLower.length >= 5 && ruClean.contains(srcLower.take(5)))
            }
            if (matched) {
                val opposite = if (isSourceLithuanian) ruClean else ltClean
                extractWordTokens(opposite).forEach { hints.add(it.text.lowercase()) }
            }
        }
        return hints
    }

    private fun computeDocumentCoOccurrence(
        sourceWords: List<String>,
        targetTokens: List<TextWordToken>,
        isSourceLithuanian: Boolean,
        document: ConstitutionDocument?
    ): Map<String, Float> {
        if (document == null || sourceWords.isEmpty()) return emptyMap()
        val mainSource = sourceWords.maxByOrNull { it.length } ?: return emptyMap()
        if (mainSource.length < 4) return emptyMap()

        val srcStem = mainSource.take(min(mainSource.length, 5))
        val articles = document.sections.flatMap { it.articles }
        if (articles.isEmpty()) return emptyMap()

        val srcArticleIndices = mutableSetOf<Int>()
        articles.forEachIndexed { idx, article ->
            val txt = if (isSourceLithuanian) article.textLt else article.textRu
            if (txt.contains(srcStem, ignoreCase = true)) {
                srcArticleIndices.add(idx)
            }
        }
        if (srcArticleIndices.isEmpty()) return emptyMap()

        val scores = mutableMapOf<String, Float>()
        for (token in targetTokens) {
            val lower = token.text.lowercase()
            if (lower.length < 4 || lower in scores) continue
            val tgtStem = lower.take(min(lower.length, 5))
            var tgtCount = 0
            var bothCount = 0
            articles.forEachIndexed { idx, article ->
                val txt = if (isSourceLithuanian) article.textRu else article.textLt
                if (txt.contains(tgtStem, ignoreCase = true)) {
                    tgtCount++
                    if (idx in srcArticleIndices) bothCount++
                }
            }
            if (bothCount > 0) {
                val dice = (2f * bothCount) / (srcArticleIndices.size + tgtCount).coerceAtLeast(1)
                scores[lower] = dice
            }
        }
        return scores
    }

    private fun transliterationSimilarity(a: String, b: String, isFirstLithuanian: Boolean): Float {
        if (a.length < 4 || b.length < 4) return 0f
        val normA = if (isFirstLithuanian) lithuanianToPhoneticLatin(a) else cyrillicToPhoneticLatin(a)
        val normB = if (isFirstLithuanian) cyrillicToPhoneticLatin(b) else lithuanianToPhoneticLatin(b)
        val maxLen = max(normA.length, normB.length).coerceAtLeast(1)
        val dist = levenshtein(normA, normB)
        return 1f - (dist.toFloat() / maxLen.toFloat())
    }

    private fun lithuanianToPhoneticLatin(word: String): String {
        val sb = StringBuilder()
        var i = 0
        val w = word.lowercase()
        while (i < w.length) {
            when {
                w.startsWith("ch", i) -> { sb.append('h'); i += 2 }
                else -> {
                    val mapped = when (w[i]) {
                        'ą' -> 'a'
                        'č' -> 'c'
                        'ę', 'ė' -> 'e'
                        'į', 'y' -> 'i'
                        'š' -> 's'
                        'ų', 'ū' -> 'u'
                        'ž' -> 'z'
                        'j' -> 'i'
                        else -> w[i]
                    }
                    sb.append(mapped)
                    i++
                }
            }
        }
        return sb.toString()
    }

    private fun cyrillicToPhoneticLatin(word: String): String {
        val sb = StringBuilder()
        for (ch in word.lowercase()) {
            when (ch) {
                'а' -> sb.append('a')
                'б' -> sb.append('b')
                'в' -> sb.append('v')
                'г' -> sb.append('g')
                'д' -> sb.append('d')
                'е', 'ё', 'э' -> sb.append('e')
                'ж' -> sb.append('z')
                'з' -> sb.append('z')
                'и', 'й', 'ы' -> sb.append('i')
                'к' -> sb.append('k')
                'л' -> sb.append('l')
                'м' -> sb.append('m')
                'н' -> sb.append('n')
                'о' -> sb.append('o')
                'п' -> sb.append('p')
                'р' -> sb.append('r')
                'с' -> sb.append('s')
                'т' -> sb.append('t')
                'у' -> sb.append('u')
                'ф' -> sb.append('f')
                'х' -> sb.append('h')
                'ц', 'ч' -> sb.append('c')
                'ш', 'щ' -> sb.append('s')
                'ю' -> sb.append("iu")
                'я' -> sb.append("ia")
                'ь', 'ъ' -> Unit
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun levenshtein(a: String, b: String): Int {
        val dp = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            var prev = dp[0]
            dp[0] = i
            for (j in 1..b.length) {
                val temp = dp[j]
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                dp[j] = min(min(dp[j] + 1, dp[j - 1] + 1), prev + cost)
                prev = temp
            }
        }
        return dp[b.length]
    }

    private fun splitSentenceBounds(text: String): List<IntRange> {
        val bounds = mutableListOf<IntRange>()
        var start = 0
        for (i in text.indices) {
            val ch = text[i]
            if (ch == '.' || ch == '!' || ch == '?' || ch == ';' || ch == '\n') {
                if (i >= start) {
                    bounds.add(start..i)
                }
                start = i + 1
            }
        }
        if (start < text.length) {
            bounds.add(start until text.length)
        }
        return bounds
    }

    private fun isWordChar(ch: Char): Boolean = ch.isLetterOrDigit() || ch == '/'
}
