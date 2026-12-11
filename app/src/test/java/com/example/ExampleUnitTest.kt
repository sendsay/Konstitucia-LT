package com.example

import com.example.data.local.json.ConstitutionDatasetDto
import com.example.data.local.json.ConstitutionDocumentDto
import com.example.domain.model.LegalTerm
import com.example.domain.model.TermCategory
import com.example.domain.spacedrepetition.SpacedRepetitionEngine
import com.example.ui.navigation.BottomDestination
import com.squareup.moshi.Moshi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ExampleUnitTest {
    @Test
    fun spacedRepetition_increasesIntervalAndClearsMistakeAfterThreeCorrect() {
        val now = 1_000_000L
        val firstWrong = SpacedRepetitionEngine.calculateNextReview("t01", null, known = false, nowMillis = now)
        assertTrue(firstWrong.needsMistakeDrill)
        assertEquals(0, firstWrong.consecutiveCorrect)

        val streak1 = SpacedRepetitionEngine.calculateNextReview("t01", firstWrong, known = true, nowMillis = now)
        assertTrue(streak1.needsMistakeDrill)
        assertEquals(1, streak1.consecutiveCorrect)

        val streak2 = SpacedRepetitionEngine.calculateNextReview("t01", streak1, known = true, nowMillis = now)
        assertTrue(streak2.needsMistakeDrill)
        assertEquals(2, streak2.consecutiveCorrect)

        val streak3 = SpacedRepetitionEngine.calculateNextReview("t01", streak2, known = true, nowMillis = now)
        assertFalse(streak3.needsMistakeDrill)
        assertEquals(3, streak3.consecutiveCorrect)
        assertTrue(streak3.nextReviewAtMillis > now)
    }

    @Test
    fun requeueCurrentTerm_placesCardThreeStepsAhead() {
        val terms = (1..5).map { idx ->
            LegalTerm(
                id = "t0$idx",
                category = TermCategory.MARKERS,
                termLt = "Term $idx",
                translationRu = "Перевод $idx",
                article = "$idx str.",
                contextLt = "Context $idx",
                contextRu = "Контекст $idx",
                hintRu = "Подсказка $idx"
            )
        }
        val remaining = SpacedRepetitionEngine.requeueCurrentTerm(terms, currentIndex = 0, stepsAhead = 3)
        assertEquals(listOf("t02", "t03", "t04", "t01", "t05"), remaining.map { it.id })
    }

    @Test
    fun constitutionJsonAsset_isValidAndMeetsMinimumCounts() {
        val candidates = listOf(
            File("src/main/assets/constitution_data.json"),
            File("app/src/main/assets/constitution_data.json")
        )
        val assetFile = candidates.firstOrNull { it.exists() }
        assertNotNull("constitution_data.json should exist", assetFile)

        val moshi = Moshi.Builder().build()
        val adapter = moshi.adapter(ConstitutionDatasetDto::class.java)
        val parsed = adapter.fromJson(assetFile!!.readText())
        assertNotNull(parsed)

        val questions = parsed!!.questions.map { it.toDomain() }
        val terms = parsed.terms.map { it.toDomain() }

        assertTrue("Expected at least 251 questions, got ${questions.size}", questions.size >= 251)
        assertTrue("Expected at least 40 terms, got ${terms.size}", terms.size >= 40)

        val realExamQuestions = questions.filter { it.isRealExam }
        assertEquals(50, realExamQuestions.size)
        assertEquals(201, questions.count { !it.isRealExam })

        assertEquals(questions.size, questions.map { it.id }.distinct().size)
        assertEquals(terms.size, terms.map { it.id }.distinct().size)

        questions.forEach { q ->
            assertEquals(3, q.optionsLt.size)
            assertEquals(3, q.optionsRu.size)
            assertTrue("Invalid correctIndex for ${q.id}", q.correctIndex in 0..2)
            assertTrue(q.chapter.isNotBlank())
            assertTrue(q.chapterRu.isNotBlank())
            assertTrue(q.questionLt.isNotBlank())
            assertTrue(q.questionRu.isNotBlank())
            assertTrue(q.explanationRu.isNotBlank())
            assertTrue(q.article.isNotBlank())
        }

        terms.forEach { t ->
            assertTrue(t.termLt.isNotBlank())
            assertTrue(t.translationRu.isNotBlank())
            assertTrue(t.article.isNotBlank())
            assertTrue(t.contextLt.isNotBlank())
            assertTrue(t.contextRu.isNotBlank())
            assertTrue(t.hintRu.isNotBlank())
        }
    }

    @Test
    fun bottomDestinationEntries_areAllNonNullAndStartWithConstitution() {
        val entries = BottomDestination.entries
        assertEquals(5, entries.size)
        assertEquals(BottomDestination.Constitution, entries.first())
        assertEquals(
            listOf(
                BottomDestination.Constitution,
                BottomDestination.Terms,
                BottomDestination.Mistakes,
                BottomDestination.Exam,
                BottomDestination.Stats
            ),
            entries
        )
        entries.forEach { entry ->
            assertNotNull(entry)
            assertTrue(entry.route.isNotBlank())
            assertTrue(entry.labelRu.isNotBlank())
        }
    }

    @Test
    fun constitutionTextJsonAsset_parsesPreambleAndAll154Articles() {
        val candidates = listOf(
            File("src/main/assets/constitution_text.json"),
            File("app/src/main/assets/constitution_text.json")
        )
        val assetFile = candidates.firstOrNull { it.exists() }
        assertNotNull("constitution_text.json should exist", assetFile)

        val moshi = Moshi.Builder().build()
        val adapter = moshi.adapter(ConstitutionDocumentDto::class.java)
        val parsed = adapter.fromJson(assetFile!!.readText())
        assertNotNull(parsed)

        val doc = parsed!!.toDomain()
        assertEquals(15, doc.sections.size)
        assertEquals("preamble", doc.sections.first().id)

        val allArticles = doc.sections.flatMap { it.articles }
        assertEquals(155, allArticles.size)
        assertEquals(155, allArticles.map { it.id }.distinct().size)

        val numberedArticles = allArticles.drop(1)
        assertEquals(154, numberedArticles.size)
        numberedArticles.forEachIndexed { index, article ->
            assertEquals("art_${index + 1}", article.id)
            assertEquals("${index + 1} str.", article.number)
            assertTrue(article.textLt.isNotBlank())
            assertTrue(article.textRu.isNotBlank())
        }
    }

    @Test
    fun appColorThemes_hasSevenDistinctThemes() {
        val themes = com.example.ui.theme.AppColorTheme.entries
        assertEquals(7, themes.size)
        assertEquals(7, themes.map { it.id }.distinct().size)
        themes.forEach { theme ->
            assertTrue(theme.titleRu.isNotBlank())
            assertTrue(theme.subtitleRu.isNotBlank())
        }
    }

    @Test
    fun termHighlighter_matchesEveryTermInDataset() {
        val candidates = listOf(
            File("src/main/assets/constitution_data.json"),
            File("app/src/main/assets/constitution_data.json")
        )
        val assetFile = candidates.first { it.exists() }
        val moshi = Moshi.Builder().build()
        val parsed = moshi.adapter(ConstitutionDatasetDto::class.java).fromJson(assetFile.readText())!!
        val terms = parsed.terms.map { it.toDomain() }

        terms.forEach { term ->
            val ranges = com.example.ui.components.findTermHighlightRanges(term.contextLt, term.termLt)
            assertTrue(
                "Expected highlight match for ${term.id} (${term.termLt}) in '${term.contextLt}'",
                ranges.isNotEmpty()
            )
        }
    }

    @Test
    fun constitutionMarkerHighlighter_highlightsLtAndRuMarkersWithoutSubwordFalsePositives() {
        val sampleLt = "Suverenitetas priklauso Tautai. Politikos tikslas – tik ne mažiau kaip 3/5 balsų."
        val rangesLt = com.example.ui.components.findConstitutionMarkerRanges(
            text = sampleLt,
            isLithuanian = true
        )
        val matchedLt = rangesLt.map { sampleLt.substring(it.first, it.last + 1) }
        assertTrue(matchedLt.contains("Suverenitetas"))
        assertTrue(matchedLt.contains("priklauso"))
        assertTrue(matchedLt.contains("tik"))
        assertTrue(matchedLt.contains("ne mažiau kaip"))
        assertFalse(matchedLt.any { it.contains("Politikos", ignoreCase = true) })
        assertFalse(matchedLt.any { it.contains("tikslas", ignoreCase = true) })

        val sampleRu = "Суверенитет принадлежит Народу. Решение принимается только большинством не менее 3/5 голосов."
        val rangesRu = com.example.ui.components.findConstitutionMarkerRanges(
            text = sampleRu,
            isLithuanian = false
        )
        val matchedRu = rangesRu.map { sampleRu.substring(it.first, it.last + 1) }
        assertTrue(matchedRu.contains("Суверенитет"))
        assertTrue(matchedRu.contains("принадлежит"))
        assertTrue(matchedRu.contains("только"))
        assertTrue(matchedRu.contains("не менее"))
    }

    @Test
    fun appFontFamilies_hasFourDistinctLithuanianCompleteOptions() {
        val fonts = com.example.ui.theme.AppFontFamily.entries
        assertEquals(4, fonts.size)
        assertEquals(4, fonts.map { it.id }.distinct().size)
        assertEquals(com.example.ui.theme.AppFontFamily.PT_SANS, com.example.ui.theme.AppFontFamily.resolve(null))
        fonts.forEach { font ->
            assertTrue(font.titleRu.isNotBlank())
            assertTrue(font.subtitleRu.isNotBlank())
            assertTrue(font.previewSample.contains("ąčęėįšųūž"))
        }
    }

    @Test
    fun examDateUtils_calculatesDaysAndFormatsRussianBadgeCorrectly() {
        val utc = java.util.TimeZone.getTimeZone("UTC")
        val cal = java.util.Calendar.getInstance(utc).apply {
            clear()
            set(2026, java.util.Calendar.NOVEMBER, 10, 0, 0, 0)
        }
        val examMillis = cal.timeInMillis

        val nowSameDay = java.util.Calendar.getInstance(utc).apply {
            clear()
            set(2026, java.util.Calendar.NOVEMBER, 10, 13, 30, 0)
        }.timeInMillis
        assertEquals(0, com.example.ui.exam.calculateDaysUntilExam(examMillis, nowSameDay, utc))
        assertEquals("Сегодня!", com.example.ui.exam.formatDaysRemainingBadgeRu(0))

        val nowTenDaysEarlier = java.util.Calendar.getInstance(utc).apply {
            clear()
            set(2026, java.util.Calendar.OCTOBER, 31, 20, 0, 0)
        }.timeInMillis
        assertEquals(10, com.example.ui.exam.calculateDaysUntilExam(examMillis, nowTenDaysEarlier, utc))
        assertEquals("Через 10 дней", com.example.ui.exam.formatDaysRemainingBadgeRu(10))
        assertEquals("Через 21 день", com.example.ui.exam.formatDaysRemainingBadgeRu(21))
        assertEquals("Через 4 дня", com.example.ui.exam.formatDaysRemainingBadgeRu(4))
        assertEquals("Завтра", com.example.ui.exam.formatDaysRemainingBadgeRu(1))
        assertEquals("Дата прошла", com.example.ui.exam.formatDaysRemainingBadgeRu(-1))
    }

    @Test
    fun studyTimerMinutes_normalizesToFiveMinuteStepsWithinHourRange() {
        assertEquals(5, com.example.domain.model.UserSettings.normalizeStudyTimerMinutes(0))
        assertEquals(5, com.example.domain.model.UserSettings.normalizeStudyTimerMinutes(5))
        assertEquals(5, com.example.domain.model.UserSettings.normalizeStudyTimerMinutes(7))
        assertEquals(10, com.example.domain.model.UserSettings.normalizeStudyTimerMinutes(8))
        assertEquals(15, com.example.domain.model.UserSettings.normalizeStudyTimerMinutes(15))
        assertEquals(60, com.example.domain.model.UserSettings.normalizeStudyTimerMinutes(60))
        assertEquals(60, com.example.domain.model.UserSettings.normalizeStudyTimerMinutes(90))
    }

    @Test
    fun constitutionBilingualMarkers_insertsInlineCounterpartAndPreservesNonMarkers() {
        val sampleLt = "Suverenitetas priklauso Tautai. Politikos tikslas – tautinės mažumos."
        val resultLt = com.example.ui.components.buildBilingualConstitutionText(
            text = sampleLt,
            isLithuanian = true,
            highlightColor = androidx.compose.ui.graphics.Color.Yellow
        ).text
        assertEquals(
            "Suverenitetas (суверенитет) priklauso (принадлежит) Tautai (народ). Politikos tikslas – tautinės mažumos.",
            resultLt
        )

        val sampleRu = "Суверенитет принадлежит Народу. Народное хозяйство."
        val resultRu = com.example.ui.components.buildBilingualConstitutionText(
            text = sampleRu,
            isLithuanian = false,
            highlightColor = androidx.compose.ui.graphics.Color.Yellow
        ).text
        assertEquals(
            "Суверенитет (suverenitetas) принадлежит (priklauso) Народу (tauta). Народное хозяйство.",
            resultRu
        )

        val repeatedLt = "Tauta ir tik Tautai priklauso tik Tauta."
        val repeatedResultLt = com.example.ui.components.buildBilingualConstitutionText(
            text = repeatedLt,
            isLithuanian = true,
            highlightColor = androidx.compose.ui.graphics.Color.Yellow
        ).text
        assertEquals(
            "Tauta (народ) ir tik (только) Tautai priklauso (принадлежит) tik Tauta.",
            repeatedResultLt
        )

        val repeatedRu = "Народ и только Народу принадлежит только народ."
        val repeatedResultRu = com.example.ui.components.buildBilingualConstitutionText(
            text = repeatedRu,
            isLithuanian = false,
            highlightColor = androidx.compose.ui.graphics.Color.Yellow
        ).text
        assertEquals(
            "Народ (tauta) и только (tik) Народу принадлежит (priklauso) только народ.",
            repeatedResultRu
        )
    }

    @Test
    fun markerPairFinder_matchesOppositeLanguageWordAndBlocksDuplicates() {
        val textLt = "Valstybinė kalba yra lietuvių kalba."
        val textRu = "Государственным языком является литовский язык."

        val tokenKalba = com.example.ui.components.MarkerPairFinder.findWordTokenAtOffset(textLt, 12)
        assertNotNull(tokenKalba)
        assertEquals("kalba", tokenKalba!!.text)

        val matchRu = com.example.ui.components.MarkerPairFinder.findOppositeLanguageMatches(
            sourceText = textLt,
            sourceRange = tokenKalba.range,
            targetText = textRu,
            isSourceLithuanian = true
        )
        assertTrue(matchRu.bestMatch.lowercase().startsWith("язык"))

        val tokenRu = com.example.ui.components.MarkerPairFinder.findWordTokenAtOffset(textRu, 18)
        assertNotNull(tokenRu)
        val matchLt = com.example.ui.components.MarkerPairFinder.findOppositeLanguageMatches(
            sourceText = textRu,
            sourceRange = tokenRu!!.range,
            targetText = textLt,
            isSourceLithuanian = false
        )
        assertTrue(matchLt.candidates.any { it.equals("kalba", ignoreCase = true) })

        val custom = listOf(
            com.example.domain.model.CustomMarker(
                id = 1L,
                termLt = "kalba",
                translationRu = "язык",
                sourceArticleNumber = "14 str."
            )
        )
        assertTrue(
            com.example.ui.components.isRangeOverlappingMarker(
                text = textLt,
                range = tokenKalba.range,
                isLithuanian = true,
                customMarkers = custom
            )
        )
        assertTrue(
            com.example.ui.components.isTermAlreadyInDictionary(
                termLt = "kalba",
                translationRu = "",
                customMarkers = custom
            )
        )
        assertFalse(
            com.example.ui.components.isTermAlreadyInDictionary(
                termLt = "kalba",
                translationRu = "язык",
                customMarkers = custom,
                excludeMarkerId = 1L
            )
        )
        assertTrue(
            com.example.ui.components.isTermAlreadyInDictionary(
                termLt = "tauta",
                translationRu = "",
                customMarkers = emptyList()
            )
        )
    }

    @Test
    fun customMarkers_appearInHighlightedAndBilingualModesFirstOccurrenceOnly() {
        val custom = listOf(
            com.example.domain.model.CustomMarker(
                id = 7L,
                termLt = "sostinė",
                translationRu = "столица",
                sourceArticleNumber = "17 str."
            )
        )
        val ltSample = "Lietuvos valstybės sostinė yra Vilnius, sostinė nuo seno."
        val bilingualLt = com.example.ui.components.buildBilingualConstitutionText(
            text = ltSample,
            isLithuanian = true,
            highlightColor = androidx.compose.ui.graphics.Color.Yellow,
            customMarkers = custom
        ).text
        assertEquals(
            "Lietuvos valstybės sostinė (столица) yra Vilnius, sostinė nuo seno.",
            bilingualLt
        )

        val ruSample = "Столицей Литовского государства является город Вильнюс, столица страны."
        val bilingualRu = com.example.ui.components.buildBilingualConstitutionText(
            text = ruSample,
            isLithuanian = false,
            highlightColor = androidx.compose.ui.graphics.Color.Yellow,
            customMarkers = custom
        ).text
        assertEquals(
            "Столицей (sostinė) Литовского государства является город Вильнюс, столица страны.",
            bilingualRu
        )
    }

    @Test
    fun combineMarkerWordsIntoPhrase_matchesOppositePhraseAndOverridesSingleMarkers() {
        val textLt = "Valdžia priklauso tik Tautai ir tik įstatymui."
        val textRu = "Власть принадлежит только Народу и только закону."

        val tikToken = com.example.ui.components.MarkerPairFinder.findWordTokenAtOffset(textLt, 20)!!
        val tautaiToken = com.example.ui.components.MarkerPairFinder.findWordTokenAtOffset(textLt, 25)!!
        assertEquals("tik", tikToken.text)
        assertEquals("Tautai", tautaiToken.text)

        val combinedRange = com.example.ui.components.MarkerPairFinder.combineRangeWithToken(
            text = textLt,
            currentRange = tikToken.range,
            tappedRange = tautaiToken.range,
            maxWords = 8
        )
        assertNotNull(combinedRange)
        val combinedPhrase = textLt.substring(combinedRange!!.first, combinedRange.last + 1)
        assertEquals("tik Tautai", combinedPhrase)

        // Single marker words are blocked alone, but combining them into a new phrase is allowed
        assertTrue(com.example.ui.components.isTermAlreadyInDictionary("tik", "", emptyList()))
        assertTrue(com.example.ui.components.isTermAlreadyInDictionary("Tautai", "", emptyList()))
        assertFalse(com.example.ui.components.isTermAlreadyInDictionary(combinedPhrase, "", emptyList()))

        // An already-existing built-in phrase stays blocked
        assertTrue(com.example.ui.components.isTermAlreadyInDictionary("tik įstatymui", "", emptyList()))

        // Multi-word opposite-language match finds "только Народу"
        val opposite = com.example.ui.components.MarkerPairFinder.findOppositeLanguageMatches(
            sourceText = textLt,
            sourceRange = combinedRange,
            targetText = textRu,
            isSourceLithuanian = true
        )
        assertTrue(
            "Expected 'только Народу' in candidates ${opposite.candidates}",
            opposite.candidates.any { it.equals("только Народу", ignoreCase = true) }
        )

        // Custom multi-word phrase takes precedence over single-word built-in markers
        val customPhrase = listOf(
            com.example.domain.model.CustomMarker(
                id = 12L,
                termLt = "tik Tautai",
                translationRu = "только Народу",
                sourceArticleNumber = "2 str."
            )
        )
        val renderedLt = com.example.ui.components.buildBilingualConstitutionText(
            text = "Suverenitetas priklauso tik Tautai, o tik Tautai sprendžia.",
            isLithuanian = true,
            highlightColor = androidx.compose.ui.graphics.Color.Yellow,
            customMarkers = customPhrase
        ).text
        assertEquals(
            "Suverenitetas (суверенитет) priklauso (принадлежит) tik Tautai (только Народу), o tik Tautai sprendžia.",
            renderedLt
        )
    }

    @Test
    fun builtInMarkerOverrides_editAndDeleteUpdateDictionaryHighlightingAndDuplicates() {
        val editedOnly = listOf(
            com.example.domain.model.BuiltInMarkerOverride(
                builtInKey = "tauta",
                termLt = "tauta",
                translationRu = "нация",
                isDeleted = false
            )
        )
        val deletedOne = listOf(
            com.example.domain.model.BuiltInMarkerOverride(
                builtInKey = "tik",
                termLt = "tik",
                translationRu = "только",
                isDeleted = true
            )
        )
        val combinedOverrides = editedOnly + deletedOne

        // Effective list reflects both edit and deletion
        val effective = com.example.ui.components.resolveEffectiveBuiltInMarkers(combinedOverrides)
        assertEquals(com.example.ui.components.builtInMarkerItems.size - 1, effective.size)
        val tautaEntry = effective.first { it.key == "tauta" }
        assertEquals("нация", tautaEntry.translationRu)
        assertTrue(tautaEntry.isModified)
        assertFalse(effective.any { it.key == "tik" })

        // Bilingual text uses edited translation and skips deleted built-in marker
        val renderedLt = com.example.ui.components.buildBilingualConstitutionText(
            text = "Suverenitetas priklauso tik Tautai.",
            isLithuanian = true,
            highlightColor = androidx.compose.ui.graphics.Color.Yellow,
            builtInOverrides = combinedOverrides
        ).text
        assertEquals(
            "Suverenitetas (суверенитет) priklauso (принадлежит) tik Tautai (нация).",
            renderedLt
        )

        // Deleted built-in marker is no longer considered a duplicate in the dictionary
        assertFalse(
            com.example.ui.components.isTermAlreadyInDictionary(
                termLt = "tik",
                translationRu = "только",
                customMarkers = emptyList(),
                builtInOverrides = combinedOverrides
            )
        )

        // Editing an existing built-in marker ignores its own key during duplicate check
        assertFalse(
            com.example.ui.components.isTermAlreadyInDictionary(
                termLt = "tauta",
                translationRu = "народ",
                customMarkers = emptyList(),
                builtInOverrides = combinedOverrides,
                excludeBuiltInKey = "tauta"
            )
        )

        // Deleting all built-in markers yields no false empty-string matches
        val allDeleted = com.example.ui.components.builtInMarkerItems.map {
            com.example.domain.model.BuiltInMarkerOverride(
                builtInKey = it.key,
                termLt = it.termLt,
                translationRu = it.translationRu,
                isDeleted = true
            )
        }
        assertTrue(
            com.example.ui.components.findConstitutionMarkerRanges(
                text = "Suverenitetas priklauso tik Tautai.",
                isLithuanian = true,
                builtInOverrides = allDeleted
            ).isEmpty()
        )
    }
}
