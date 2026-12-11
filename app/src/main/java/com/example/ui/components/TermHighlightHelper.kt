package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import com.example.domain.model.BuiltInMarkerOverride
import com.example.domain.model.CustomMarker
import kotlin.math.max
import kotlin.math.min

private data class WordToken(
    val text: String,
    val start: Int,
    val endExclusive: Int
)

private val numberEquivalents: Map<String, List<String>> = mapOf(
    "4" to listOf("ketver", "ketur"),
    "5" to listOf("penker", "penk"),
    "9" to listOf("devyner", "devyn"),
    "10" to listOf("dešimt"),
    "40" to listOf("keturiasdešimt"),
    "000" to listOf("tūkstan", "tūkst")
)

private val lemmaEquivalents: Map<String, List<String>> = mapOf(
    "priesaika" to listOf("prisiek"),
    "grėsmė" to listOf("gresia"),
    "sudėtinė" to listOf("sudar"),
    "dalis" to listOf("sudar")
)

fun buildHighlightedContext(
    text: String,
    termLt: String,
    highlightColor: Color
): AnnotatedString {
    val ranges = findTermHighlightRanges(text, termLt)
    if (ranges.isEmpty()) return AnnotatedString(text)

    return applyHighlightRanges(text, ranges, highlightColor)
}

fun buildHighlightedConstitutionText(
    text: String,
    isLithuanian: Boolean,
    highlightColor: Color,
    extraMarkerTermsLt: List<String> = emptyList(),
    customMarkers: List<CustomMarker> = emptyList(),
    builtInOverrides: List<BuiltInMarkerOverride> = emptyList(),
    highlightBackgroundColor: Color? = null,
    activeSelectionRange: IntRange? = null,
    activeSelectionTextColor: Color? = null,
    activeSelectionBackgroundColor: Color? = null
): AnnotatedString {
    val ranges = findConstitutionMarkerRanges(
        text = text,
        isLithuanian = isLithuanian,
        extraMarkerTermsLt = extraMarkerTermsLt,
        customMarkers = customMarkers,
        builtInOverrides = builtInOverrides
    )
    if (ranges.isEmpty() && activeSelectionRange == null) return AnnotatedString(text)

    return applyHighlightRanges(
        text = text,
        ranges = ranges,
        highlightColor = highlightColor,
        highlightBackgroundColor = highlightBackgroundColor,
        activeSelectionRange = activeSelectionRange,
        activeSelectionTextColor = activeSelectionTextColor,
        activeSelectionBackgroundColor = activeSelectionBackgroundColor
    )
}

private fun applyHighlightRanges(
    text: String,
    ranges: List<IntRange>,
    highlightColor: Color,
    highlightBackgroundColor: Color? = null,
    activeSelectionRange: IntRange? = null,
    activeSelectionTextColor: Color? = null,
    activeSelectionBackgroundColor: Color? = null
): AnnotatedString = buildAnnotatedString {
    append(text)
    ranges.forEach { range ->
        addStyle(
            style = SpanStyle(
                color = highlightColor,
                fontWeight = FontWeight.Bold,
                background = highlightBackgroundColor ?: Color.Unspecified
            ),
            start = range.first,
            end = range.last + 1
        )
    }
    if (activeSelectionRange != null &&
        activeSelectionRange.first >= 0 &&
        activeSelectionRange.last < text.length &&
        activeSelectionRange.first <= activeSelectionRange.last
    ) {
        addStyle(
            style = SpanStyle(
                color = activeSelectionTextColor ?: highlightColor,
                fontWeight = FontWeight.Bold,
                background = activeSelectionBackgroundColor ?: highlightBackgroundColor ?: Color.Unspecified
            ),
            start = activeSelectionRange.first,
            end = activeSelectionRange.last + 1
        )
    }
}

private data class MarkerTranslationRule(
    val pattern: String,
    val translation: String,
    val builtInKey: String? = null
)

private val ltMarkerRules: List<MarkerTranslationRule> = listOf(
    MarkerTranslationRule("du\\s+kartus\\s+iš\\s+eilės", "два раза подряд", "du kartus iš eilės"),
    MarkerTranslationRule("iš\\s+eilės", "подряд", "iš eilės"),
    MarkerTranslationRule("ne\\s+mažiau\\s+kaip", "не менее", "ne mažiau kaip"),
    MarkerTranslationRule("ne\\s+daugiau\\s+kaip", "не более", "ne daugiau kaip"),
    MarkerTranslationRule("ne\\s+vėliau\\s+kaip", "не позднее", "ne vėliau kaip"),
    MarkerTranslationRule("ne\\s+anksčiau\\s+kaip", "не ранее", "ne anksčiau kaip"),
    MarkerTranslationRule("tik\\s+motyvuotu\\s+teismo\\s+sprendimu", "только по мотивированному решению суда", "tik motyvuotu teismo sprendimu"),
    MarkerTranslationRule("galioja\\s+tik", "действует только", "galioja tik"),
    MarkerTranslationRule("tik\\s+įstatymui", "только закону", "tik įstatymui"),
    MarkerTranslationRule("tik", "только", "tik"),
    MarkerTranslationRule("išskyrus", "за исключением", "išskyrus"),
    MarkerTranslationRule("niekas\\s+negali", "никто не может", "niekas negali"),
    MarkerTranslationRule("draudžiama\\s+išduoti", "запрещается выдавать", "draudžiama išduoti"),
    MarkerTranslationRule("draudžiama\\s+kankinti", "запрещается пытать", "draudžiama kankinti"),
    MarkerTranslationRule("draudžiama", "запрещается", "draudžiama"),
    MarkerTranslationRule("be\\s+gyventojo\\s+sutikimo\\s+neleidžiama", "без согласия жильца не допускается", "be gyventojo sutikimo neleidžiama"),
    MarkerTranslationRule("neleidžiama", "не допускается", "neleidžiama"),
    MarkerTranslationRule("be\\s+Seimo\\s+sutikimo", "без согласия Сейма", "be Seimo sutikimo"),
    MarkerTranslationRule("laikomas\\s+nekaltu", "считается невиновным", "laikomas nekaltu"),
    MarkerTranslationRule("pripažin\\p{L}+\\s+neveiksn\\p{L}+", "признан недееспособным", "pripažintas neveiksniu"),
    MarkerTranslationRule("apkaltos\\s+proceso\\s+tvarka", "в порядке процесса импичмента", "apkaltos proceso tvarka"),
    MarkerTranslationRule("galutiniai\\s+ir\\s+neskundžiami", "окончательны и обжалованию не подлежат", "galutiniai ir neskundžiami"),
    MarkerTranslationRule("nepriklausoma\\s+demokratinė\\s+respublika", "независимая демократическая республика", "nepriklausoma demokratinė respublika"),
    MarkerTranslationRule("vientisas\\s+ir\\s+tiesiogiai\\s+taikomas\\s+aktas", "целостный и непосредственно применяемый акт", "vientisas ir tiesiogiai taikomas aktas"),
    MarkerTranslationRule("tiesiogiai", "непосредственно", "tiesiogiai"),
    MarkerTranslationRule("neatleidžia\\s+nuo\\s+atsakomybės", "не освобождает от ответственности", "neatleidžia nuo atsakomybės"),
    MarkerTranslationRule("negalioja", "недействителен", "negalioja"),
    MarkerTranslationRule("vientisa\\s+ir\\s+nedalijama", "едина и неделима", "vientisa ir nedalijama"),
    MarkerTranslationRule("privalo\\s+laikytis", "обязан соблюдать", "privalo laikytis"),
    MarkerTranslationRule("antrą\\s+kartą", "во второй раз", "antrą kartą"),
    MarkerTranslationRule("taikius\\s+susirinkimus", "мирные собрания", "taikius susirinkimus"),
    MarkerTranslationRule("nėra\\s+valstybinės\\s+religijos", "нет государственной религии", "nėra valstybinės religijos"),
    MarkerTranslationRule("priverčiamasis\\s+darbas", "принудительный труд", "priverčiamasis darbas"),
    MarkerTranslationRule("solidariai\\s+atsako", "несут солидарную ответственность", "solidariai atsako"),
    MarkerTranslationRule("nepaprastosios\\s+padėties|nepaprastąją\\s+padėtį", "чрезвычайное положение", "nepaprastoji padėtis"),
    MarkerTranslationRule("karo\\s+padėties|karo\\s+padėtį|karo\\s+padėtis", "военное положение", "karo padėtis"),
    MarkerTranslationRule("kai\\s+kyla\\s+grėsmė", "когда возникает угроза", "kai kyla grėsmė"),
    MarkerTranslationRule("išimtinė\\p{L}*\\s+nuosavyb\\p{L}+", "исключительная собственность", "išimtinė nuosavybė"),
    MarkerTranslationRule("saugoma\\s+įstatymo", "охраняется законом", "saugoma įstatymo"),
    MarkerTranslationRule("lygios\\s+teisės", "равные права", "lygios teisės"),
    MarkerTranslationRule("konstitucin\\p{L}+\\s+įstatym\\p{L}+", "конституционный закон", "konstitucinis įstatymas"),
    MarkerTranslationRule("sudėtinė\\p{L}*\\s+dal\\p{L}+", "составная часть", "sudėtinė dalis"),
    MarkerTranslationRule("neeilin\\p{L}+\\s+Seimo\\s+posėd\\p{L}+", "внеочередное заседание Сейма", "neeilinis Seimo posėdis"),
    MarkerTranslationRule("įgaliojim\\p{L}+", "полномочия", "įgaliojimai"),
    MarkerTranslationRule("kvorum\\p{L}+", "кворум", "kvorumas"),
    MarkerTranslationRule("apkalt\\p{L}+", "импичмент", "apkalta"),
    MarkerTranslationRule("pilietyb\\p{L}+", "гражданство", "pilietybė"),
    MarkerTranslationRule("nepriklausomyb\\p{L}+", "независимость", "nepriklausomybė"),
    MarkerTranslationRule("nepriklausom\\p{L}+", "независимый", "nepriklausomas"),
    MarkerTranslationRule("suverenitet\\p{L}+", "суверенитет", "suverenitetas"),
    MarkerTranslationRule("referendum\\p{L}+", "референдум", "referendumas"),
    MarkerTranslationRule("neliečiam\\p{L}+", "неприкосновенный", "neliečiamas"),
    MarkerTranslationRule("priesaik\\p{L}+", "присяга", "priesaika"),
    MarkerTranslationRule("priklauso", "принадлежит", "priklauso"),
    MarkerTranslationRule("prigimtin\\p{L}+", "естественный", "prigimtinis"),
    MarkerTranslationRule("nevaržom\\p{L}+", "не ограничивается", "nevaržoma"),
    MarkerTranslationRule("nesuderinam\\p{L}+", "несовместим", "nesuderinamas"),
    MarkerTranslationRule("cenzūr\\p{L}+", "цензура", "cenzūra"),
    MarkerTranslationRule("taut(?:a|os|ai|ą|oje|ų|oms|omis|ose)", "народ", "tauta")
)

private val ruMarkerRules: List<MarkerTranslationRule> = listOf(
    MarkerTranslationRule("два\\s+раза\\s+подряд", "du kartus iš eilės", "du kartus iš eilės"),
    MarkerTranslationRule("подряд", "iš eilės", "iš eilės"),
    MarkerTranslationRule("не\\s+менее(?:\\s+чем)?", "ne mažiau kaip", "ne mažiau kaip"),
    MarkerTranslationRule("не\\s+более(?:\\s+чем)?", "ne daugiau kaip", "ne daugiau kaip"),
    MarkerTranslationRule("не\\s+позднее(?:\\s+чем)?", "ne vėliau kaip", "ne vėliau kaip"),
    MarkerTranslationRule("не\\s+ранее(?:\\s+чем)?", "ne anksčiau kaip", "ne anksčiau kaip"),
    MarkerTranslationRule("за\\s+исключением", "išskyrus", "išskyrus"),
    MarkerTranslationRule("кроме", "išskyrus", "išskyrus"),
    MarkerTranslationRule("только", "tik", "tik"),
    MarkerTranslationRule("исключительно", "tik / išimtinai", "tik"),
    MarkerTranslationRule("никто\\s+не\\s+может", "niekas negali", "niekas negali"),
    MarkerTranslationRule("запрещается|запрещ[её]н(?:а|о|ы)?", "draudžiama", "draudžiama"),
    MarkerTranslationRule("не\\s+разрешается|не\\s+допускается", "neleidžiama", "neleidžiama"),
    MarkerTranslationRule("непосредственно", "tiesiogiai", "tiesiogiai"),
    MarkerTranslationRule("считается\\s+невиновным", "laikomas nekaltu", "laikomas nekaltu"),
    MarkerTranslationRule("недееспособн\\p{L}+", "neveiksnus", "pripažintas neveiksniu"),
    MarkerTranslationRule("в\\s+порядке\\s+процесса\\s+импичмента", "apkaltos proceso tvarka", "apkaltos proceso tvarka"),
    MarkerTranslationRule("импичмент\\p{L}*", "apkalta", "apkalta"),
    MarkerTranslationRule("кворум\\p{L}*", "kvorumas", "kvorumas"),
    MarkerTranslationRule("полномочи\\p{L}+", "įgaliojimai", "įgaliojimai"),
    MarkerTranslationRule("гражданств\\p{L}+", "pilietybė", "pilietybė"),
    MarkerTranslationRule("независим\\p{L}+\\s+демократическ\\p{L}+\\s+республик\\p{L}+", "nepriklausoma demokratinė respublika", "nepriklausoma demokratinė respublika"),
    MarkerTranslationRule("независимост\\p{L}+", "nepriklausomybė", "nepriklausomybė"),
    MarkerTranslationRule("независим\\p{L}+", "nepriklausomas", "nepriklausomas"),
    MarkerTranslationRule("суверенитет\\p{L}*", "suverenitetas", "suverenitetas"),
    MarkerTranslationRule("референдум\\p{L}*", "referendumas", "referendumas"),
    MarkerTranslationRule("неприкосновенн\\p{L}+", "neliečiamas", "neliečiamas"),
    MarkerTranslationRule("присяг\\p{L}+", "priesaika", "priesaika"),
    MarkerTranslationRule("принадлеж(?:ит|ат)", "priklauso", "priklauso"),
    MarkerTranslationRule("недействительн\\p{L}+|не\\s+имеет\\s+силы|не\\s+имеют\\s+силы", "negalioja", "negalioja"),
    MarkerTranslationRule("несовместим\\p{L}+", "nesuderinamas", "nesuderinamas"),
    MarkerTranslationRule("окончательн\\p{L}+\\s+и\\s+обжалованию\\s+не\\s+подлеж\\p{L}+|обжалованию\\s+не\\s+подлеж\\p{L}+", "galutiniai ir neskundžiami", "galutiniai ir neskundžiami"),
    MarkerTranslationRule("неделим\\p{L}+", "nedalijama", "vientisa ir nedalijama"),
    MarkerTranslationRule("естественн\\p{L}+", "prigimtinis", "prigimtinis"),
    MarkerTranslationRule("не\\s+ограничивается|неограниченн\\p{L}+", "nevaržoma", "nevaržoma"),
    MarkerTranslationRule("цензур\\p{L}+", "cenzūra", "cenzūra"),
    MarkerTranslationRule("принудительн\\p{L}+\\s+труд\\p{L}*", "priverčiamasis darbas", "priverčiamasis darbas"),
    MarkerTranslationRule("солидарн\\p{L}+", "solidariai", "solidariai atsako"),
    MarkerTranslationRule("чрезвычайн\\p{L}+\\s+положени\\p{L}+", "nepaprastoji padėtis", "nepaprastoji padėtis"),
    MarkerTranslationRule("военн\\p{L}+\\s+положени\\p{L}+", "karo padėtis", "karo padėtis"),
    MarkerTranslationRule("исключительн\\p{L}+\\s+собственност\\p{L}+", "išimtinė nuosavybė", "išimtinė nuosavybė"),
    MarkerTranslationRule("охраняется\\s+законом", "saugoma įstatymo", "saugoma įstatymo"),
    MarkerTranslationRule("равные\\s+права", "lygios teisės", "lygios teisės"),
    MarkerTranslationRule("конституционн\\p{L}+\\s+закон\\p{L}+", "konstitucinis įstatymas", "konstitucinis įstatymas"),
    MarkerTranslationRule("составн\\p{L}+\\s+част\\p{L}+", "sudėtinė dalis", "sudėtinė dalis"),
    MarkerTranslationRule("народ(?:а|у|ом|е|ы|ов|ам|ами|ах)?", "tauta", "tauta")
)

private val neverMatchingRegex = Regex("(?!)")

private fun compileMarkerRegex(rules: List<MarkerTranslationRule>): Regex {
    if (rules.isEmpty()) return neverMatchingRegex
    val body = rules.joinToString("|") { "(${it.pattern})" }
    return Regex(
        pattern = "(?<![\\p{L}\\p{N}])(?:$body)(?![\\p{L}\\p{N}])",
        option = RegexOption.IGNORE_CASE
    )
}

private val constitutionMarkersLtRegex: Regex by lazy { compileMarkerRegex(ltMarkerRules) }

private val constitutionMarkersRuRegex: Regex by lazy { compileMarkerRegex(ruMarkerRules) }

data class BuiltInMarkerItem(
    val termLt: String,
    val translationRu: String,
    val key: String = termLt
)

data class EffectiveBuiltInMarker(
    val key: String,
    val termLt: String,
    val translationRu: String,
    val isModified: Boolean
)

val builtInMarkerItems: List<BuiltInMarkerItem> by lazy {
    val pairs = listOf(
        "du kartus iš eilės" to "два раза подряд",
        "iš eilės" to "подряд",
        "ne mažiau kaip" to "не менее",
        "ne daugiau kaip" to "не более",
        "ne vėliau kaip" to "не позднее",
        "ne anksčiau kaip" to "не ранее",
        "tik motyvuotu teismo sprendimu" to "только по мотивированному решению суда",
        "galioja tik" to "действует только",
        "tik įstatymui" to "только закону",
        "tik" to "только",
        "išskyrus" to "за исключением / кроме",
        "niekas negali" to "никто не может",
        "draudžiama išduoti" to "запрещается выдавать",
        "draudžiama kankinti" to "запрещается пытать",
        "draudžiama" to "запрещается",
        "be gyventojo sutikimo neleidžiama" to "без согласия жильца не допускается",
        "neleidžiama" to "не допускается",
        "be Seimo sutikimo" to "без согласия Сейма",
        "laikomas nekaltu" to "считается невиновным",
        "pripažintas neveiksniu" to "признан недееспособным",
        "apkaltos proceso tvarka" to "в порядке процесса импичмента",
        "galutiniai ir neskundžiami" to "окончательны и обжалованию не подлежат",
        "nepriklausoma demokratinė respublika" to "независимая демократическая республика",
        "vientisas ir tiesiogiai taikomas aktas" to "целостный и непосредственно применяемый акт",
        "tiesiogiai" to "непосредственно",
        "neatleidžia nuo atsakomybės" to "не освобождает от ответственности",
        "negalioja" to "недействителен",
        "vientisa ir nedalijama" to "едина и неделима",
        "privalo laikytis" to "обязан соблюдать",
        "antrą kartą" to "во второй раз",
        "taikius susirinkimus" to "мирные собрания",
        "nėra valstybinės religijos" to "нет государственной религии",
        "priverčiamasis darbas" to "принудительный труд",
        "solidariai atsako" to "несут солидарную ответственность",
        "nepaprastoji padėtis" to "чрезвычайное положение",
        "karo padėtis" to "военное положение",
        "kai kyla grėsmė" to "когда возникает угроза",
        "išimtinė nuosavybė" to "исключительная собственность",
        "saugoma įstatymo" to "охраняется законом",
        "lygios teisės" to "равные права",
        "konstitucinis įstatymas" to "конституционный закон",
        "sudėtinė dalis" to "составная часть",
        "neeilinis Seimo posėdis" to "внеочередное заседание Сейма",
        "įgaliojimai" to "полномочия",
        "kvorumas" to "кворум",
        "apkalta" to "импичмент",
        "pilietybė" to "гражданство",
        "nepriklausomybė" to "независимость",
        "nepriklausomas" to "независимый",
        "suverenitetas" to "суверенитет",
        "referendumas" to "референдум",
        "neliečiamas" to "неприкосновенный",
        "priesaika" to "присяга",
        "priklauso" to "принадлежит",
        "prigimtinis" to "естественный",
        "nevaržoma" to "не ограничивается",
        "nesuderinamas" to "несовместим",
        "cenzūra" to "цензура",
        "tauta" to "народ"
    )
    pairs.map { BuiltInMarkerItem(termLt = it.first, translationRu = it.second, key = it.first) }
}

private val defaultBuiltInByKey: Map<String, BuiltInMarkerItem> by lazy {
    builtInMarkerItems.associateBy { it.key }
}

fun resolveEffectiveBuiltInMarkers(
    overrides: List<BuiltInMarkerOverride> = emptyList()
): List<EffectiveBuiltInMarker> {
    if (overrides.isEmpty()) {
        return builtInMarkerItems.map {
            EffectiveBuiltInMarker(
                key = it.key,
                termLt = it.termLt,
                translationRu = it.translationRu,
                isModified = false
            )
        }
    }
    val overrideMap = overrides.associateBy { it.builtInKey }
    return builtInMarkerItems.mapNotNull { item ->
        val ov = overrideMap[item.key]
        when {
            ov == null -> EffectiveBuiltInMarker(
                key = item.key,
                termLt = item.termLt,
                translationRu = item.translationRu,
                isModified = false
            )
            ov.isDeleted -> null
            else -> EffectiveBuiltInMarker(
                key = item.key,
                termLt = ov.termLt,
                translationRu = ov.translationRu,
                isModified = ov.termLt != item.termLt || ov.translationRu != item.translationRu
            )
        }
    }
}

private val customInflectionTrimChars = setOf(
    'a', 'e', 'ė', 'i', 'u', 'o', 's', 'ų', 'į', 'ą', 'ę',
    'а', 'я', 'о', 'е', 'у', 'ю', 'ы', 'и', 'ь', 'й'
)

private fun buildCustomWordPattern(word: String): String {
    val lower = word.lowercase()
    return if (lower.length >= 6 && lower.last() in customInflectionTrimChars) {
        Regex.escape(lower.dropLast(1)) + "\\p{L}{0,3}"
    } else if (lower.length == 5 && lower.last() in customInflectionTrimChars) {
        Regex.escape(lower.dropLast(1)) + "\\p{L}{0,2}"
    } else {
        Regex.escape(lower)
    }
}

private fun buildCustomMarkerRule(
    marker: CustomMarker,
    isLithuanian: Boolean
): MarkerTranslationRule? {
    val source = (if (isLithuanian) marker.termLt else marker.translationRu)
        .trim()
        .replace(Regex("\\s+"), " ")
    val counterpart = (if (isLithuanian) marker.translationRu else marker.termLt)
        .trim()
        .replace(Regex("\\s+"), " ")
    if (source.isBlank() || counterpart.isBlank()) return null

    val words = source.split(" ").filter { it.isNotBlank() }
    if (words.isEmpty()) return null
    val pattern = if (words.size == 1) {
        buildCustomWordPattern(words.first())
    } else {
        words.joinToString("\\s+") { w -> buildCustomWordPattern(w) }
    }
    return MarkerTranslationRule(pattern = pattern, translation = counterpart)
}

private fun resolveRulesAndRegex(
    isLithuanian: Boolean,
    customMarkers: List<CustomMarker>,
    builtInOverrides: List<BuiltInMarkerOverride> = emptyList(),
    excludeBuiltInKey: String? = null
): Pair<List<MarkerTranslationRule>, Regex> {
    val baseRules = if (isLithuanian) ltMarkerRules else ruMarkerRules
    val baseRegex = if (isLithuanian) constitutionMarkersLtRegex else constitutionMarkersRuRegex
    if (customMarkers.isEmpty() && builtInOverrides.isEmpty() && excludeBuiltInKey == null) {
        return baseRules to baseRegex
    }

    val overrideMap = builtInOverrides.associateBy { it.builtInKey }
    val handledCustomPatternKeys = mutableSetOf<String>()
    val effectiveBaseRules = buildList {
        for (rule in baseRules) {
            val key = rule.builtInKey
            if (excludeBuiltInKey != null && key == excludeBuiltInKey) continue
            val ov = key?.let { overrideMap[it] }
            when {
                ov == null -> add(rule)
                ov.isDeleted -> Unit
                else -> {
                    val defaultItem = defaultBuiltInByKey[key]
                    val defaultSource = if (isLithuanian) defaultItem?.termLt else defaultItem?.translationRu
                    val editedSource = if (isLithuanian) ov.termLt else ov.translationRu
                    val editedCounterpart = if (isLithuanian) ov.translationRu else ov.termLt
                    if (defaultSource != null && editedSource.trim().equals(defaultSource.trim(), ignoreCase = true)) {
                        add(rule.copy(translation = editedCounterpart.trim()))
                    } else if (handledCustomPatternKeys.add(key)) {
                        buildCustomMarkerRule(
                            marker = CustomMarker(termLt = ov.termLt, translationRu = ov.translationRu),
                            isLithuanian = isLithuanian
                        )?.let { add(it.copy(builtInKey = key)) }
                    }
                }
            }
        }
    }

    val customRules = customMarkers
        .mapNotNull { buildCustomMarkerRule(it, isLithuanian) }
        .sortedByDescending { it.pattern.length }

    val combinedRules = buildList {
        val longCustom = customRules.filter { it.pattern.contains("\\s+") }
        val singleCustom = customRules.filterNot { it.pattern.contains("\\s+") }
        val longBase = effectiveBaseRules.filter { it.pattern.contains("\\s+") }
        val singleBase = effectiveBaseRules.filterNot { it.pattern.contains("\\s+") }
        addAll(longCustom)
        addAll(longBase)
        addAll(singleBase)
        addAll(singleCustom)
    }
    return combinedRules to compileMarkerRegex(combinedRules)
}

fun isBuiltInMarkerWord(word: String, isLithuanian: Boolean): Boolean {
    val trimmed = word.trim()
    if (trimmed.isBlank()) return false
    val regex = if (isLithuanian) constitutionMarkersLtRegex else constitutionMarkersRuRegex
    return regex.matches(trimmed)
}

fun isRangeOverlappingMarker(
    text: String,
    range: IntRange,
    isLithuanian: Boolean,
    customMarkers: List<CustomMarker>,
    builtInOverrides: List<BuiltInMarkerOverride> = emptyList()
): Boolean {
    if (text.isBlank()) return false
    val markerRanges = findConstitutionMarkerRanges(
        text = text,
        isLithuanian = isLithuanian,
        customMarkers = customMarkers,
        builtInOverrides = builtInOverrides
    )
    return markerRanges.any { existing ->
        range.first <= existing.last && existing.first <= range.last
    }
}

fun isTermAlreadyInDictionary(
    termLt: String,
    translationRu: String,
    customMarkers: List<CustomMarker>,
    excludeMarkerId: Long? = null,
    builtInOverrides: List<BuiltInMarkerOverride> = emptyList(),
    excludeBuiltInKey: String? = null
): Boolean {
    val normLt = termLt.trim().lowercase().replace(Regex("\\s+"), " ")
    val normRu = translationRu.trim().lowercase().replace(Regex("\\s+"), " ")
    if (normLt.isBlank() && normRu.isBlank()) return false

    if (normLt.isNotBlank()) {
        val (_, ltRegex) = resolveRulesAndRegex(
            isLithuanian = true,
            customMarkers = emptyList(),
            builtInOverrides = builtInOverrides,
            excludeBuiltInKey = excludeBuiltInKey
        )
        if (ltRegex.matches(normLt)) return true
        val activeBuiltIns = resolveEffectiveBuiltInMarkers(builtInOverrides)
        if (activeBuiltIns.any { it.key != excludeBuiltInKey && it.termLt.trim().lowercase().replace(Regex("\\s+"), " ") == normLt }) {
            return true
        }
    }

    if (normRu.isNotBlank()) {
        val (_, ruRegex) = resolveRulesAndRegex(
            isLithuanian = false,
            customMarkers = emptyList(),
            builtInOverrides = builtInOverrides,
            excludeBuiltInKey = excludeBuiltInKey
        )
        if (ruRegex.matches(normRu)) return true
        val activeBuiltIns = resolveEffectiveBuiltInMarkers(builtInOverrides)
        if (activeBuiltIns.any { it.key != excludeBuiltInKey && it.translationRu.trim().lowercase().replace(Regex("\\s+"), " ") == normRu }) {
            return true
        }
    }

    return customMarkers.any { existing ->
        if (excludeMarkerId != null && existing.id == excludeMarkerId) return@any false
        val exLt = existing.termLt.trim().lowercase().replace(Regex("\\s+"), " ")
        val exRu = existing.translationRu.trim().lowercase().replace(Regex("\\s+"), " ")
        (normLt.isNotBlank() && exLt == normLt) ||
            (normLt.isNotBlank() && buildCustomMarkerRule(existing, isLithuanian = true)?.let {
                Regex("^(?:${it.pattern})$", RegexOption.IGNORE_CASE).matches(normLt)
            } == true) ||
            (normRu.isNotBlank() && exRu == normRu) ||
            (normRu.isNotBlank() && buildCustomMarkerRule(existing, isLithuanian = false)?.let {
                Regex("^(?:${it.pattern})$", RegexOption.IGNORE_CASE).matches(normRu)
            } == true)
    }
}

fun buildBilingualConstitutionText(
    text: String,
    isLithuanian: Boolean,
    highlightColor: Color,
    translationColor: Color = highlightColor.copy(alpha = 0.82f),
    customMarkers: List<CustomMarker> = emptyList(),
    builtInOverrides: List<BuiltInMarkerOverride> = emptyList()
): AnnotatedString {
    if (text.isBlank()) return AnnotatedString(text)

    val (rules, regex) = resolveRulesAndRegex(isLithuanian, customMarkers, builtInOverrides)
    val matches = regex.findAll(text).toList()
    if (matches.isEmpty()) return AnnotatedString(text)

    return buildAnnotatedString {
        var cursor = 0
        val shownRuleIndices = mutableSetOf<Int>()
        for (match in matches) {
            val start = match.range.first
            val endExclusive = match.range.last + 1
            if (start < cursor) continue

            if (start > cursor) {
                append(text.substring(cursor, start))
            }

            val wordStart = length
            append(match.value)
            addStyle(
                style = SpanStyle(
                    color = highlightColor,
                    fontWeight = FontWeight.Bold
                ),
                start = wordStart,
                end = length
            )

            val matchedRuleIndex = rules.indices.firstOrNull { idx ->
                match.groups[idx + 1] != null
            }
            if (matchedRuleIndex != null && shownRuleIndices.add(matchedRuleIndex)) {
                val translationStart = length
                append(" (${rules[matchedRuleIndex].translation})")
                addStyle(
                    style = SpanStyle(
                        color = translationColor,
                        fontWeight = FontWeight.Medium
                    ),
                    start = translationStart,
                    end = length
                )
            }

            cursor = endExclusive
        }

        if (cursor < text.length) {
            append(text.substring(cursor))
        }
    }
}


fun findConstitutionMarkerRanges(
    text: String,
    isLithuanian: Boolean,
    extraMarkerTermsLt: List<String> = emptyList(),
    customMarkers: List<CustomMarker> = emptyList(),
    builtInOverrides: List<BuiltInMarkerOverride> = emptyList()
): List<IntRange> {
    if (text.isBlank()) return emptyList()

    val (_, regex) = resolveRulesAndRegex(isLithuanian, customMarkers, builtInOverrides)
    val ranges = regex.findAll(text).map { it.range }.toMutableList()

    if (isLithuanian && extraMarkerTermsLt.isNotEmpty()) {
        for (rawTerm in extraMarkerTermsLt) {
            val clean = rawTerm.substringBefore("(").trim()
            if (clean.isBlank()) continue
            clean.split(" / ")
                .map { it.trim() }
                .filter { it.isNotBlank() && !it.contains("...") }
                .forEach { variant ->
                    ranges.addAll(findExactPhraseMatches(text, variant))
                }
        }
    }

    return mergeOverlappingRanges(ranges.sortedBy { it.first })
}

fun findTermHighlightRanges(
    contextText: String,
    termLt: String
): List<IntRange> {
    if (contextText.isBlank() || termLt.isBlank()) return emptyList()

    val cleanTerm = termLt.substringBefore("(").trim()
    if (cleanTerm.isBlank()) return emptyList()

    // Split multi-variant terms like "negalioja / neatleidžia nuo atsakomybės"
    // without breaking fractions like "3/5" or "1/12"
    val variants = cleanTerm.split(" / ")
        .map { it.trim() }
        .filter { it.isNotBlank() }

    val allRanges = mutableListOf<IntRange>()
    val contextTokens = tokenizeWords(contextText)

    for (variant in variants) {
        allRanges.addAll(findSingleVariantRanges(contextText, contextTokens, variant))
    }

    return mergeOverlappingRanges(allRanges.sortedBy { it.first })
}

private fun findSingleVariantRanges(
    contextText: String,
    contextTokens: List<WordToken>,
    variant: String
): List<IntRange> {
    // Handle ellipsis placeholders like "ne daugiau kaip ... iš eilės" or "tiesiogiai ar per ... atstovus"
    if (variant.contains("...")) {
        val segments = variant.split("...")
            .map { it.trim() }
            .filter { it.isNotBlank() }
        val segRanges = segments.flatMap { findSingleVariantRanges(contextText, contextTokens, it) }
        if (segRanges.isNotEmpty()) return segRanges
    }

    // 1. Exact phrase match with word boundaries
    val exactMatches = findExactPhraseMatches(contextText, variant)
    if (exactMatches.isNotEmpty()) return exactMatches

    // 2. Token-based matching for inflected Lithuanian phrases and numerals
    val termTokens = tokenizeWords(variant).map { it.text }
    if (contextTokens.isEmpty() || termTokens.isEmpty()) return emptyList()

    if (termTokens.size == 1) {
        val target = termTokens.first()
        return contextTokens
            .filter { tokenMatches(target, it.text) }
            .map { it.start until it.endExclusive }
    }

    // Try finding a contiguous (or 1-gap) span matching all target tokens in sequence
    val bestSpans = findAllPhraseSpans(contextTokens, termTokens)
    if (bestSpans.isNotEmpty()) {
        return bestSpans
    }

    // Fallback: match distinctive tokens (4+ chars, numbers, or lemma equivalents)
    val matchedTokenRanges = contextTokens
        .filter { ctx ->
            termTokens.any { target ->
                (target.length >= 4 || target.any { it.isDigit() } || lemmaEquivalents.containsKey(target.lowercase())) &&
                    tokenMatches(target, ctx.text)
            }
        }
        .map { it.start until it.endExclusive }

    return mergeAdjacentRanges(matchedTokenRanges)
}

private fun findExactPhraseMatches(text: String, phrase: String): List<IntRange> {
    val matches = mutableListOf<IntRange>()
    var searchStart = 0
    while (searchStart <= text.length - phrase.length) {
        val idx = text.indexOf(phrase, startIndex = searchStart, ignoreCase = true)
        if (idx < 0) break
        val endExclusive = idx + phrase.length
        val validStart = idx == 0 || !isWordChar(text[idx - 1])
        val validEnd = endExclusive == text.length || !isWordChar(text[endExclusive])
        if (validStart && validEnd) {
            matches.add(idx until endExclusive)
        }
        searchStart = idx + 1
    }
    return matches
}

private fun findAllPhraseSpans(
    contextTokens: List<WordToken>,
    termTokens: List<String>
): List<IntRange> {
    val spans = mutableListOf<IntRange>()
    var startIdx = 0
    while (startIdx < contextTokens.size) {
        if (!tokenMatches(termTokens[0], contextTokens[startIdx].text)) {
            startIdx++
            continue
        }

        var ctxCursor = startIdx + 1
        var matchedCount = 1
        var lastMatchedIdx = startIdx

        for (termIdx in 1 until termTokens.size) {
            val target = termTokens[termIdx]
            val matchIdx = when {
                ctxCursor < contextTokens.size && tokenMatches(target, contextTokens[ctxCursor].text) -> ctxCursor
                ctxCursor + 1 < contextTokens.size && tokenMatches(target, contextTokens[ctxCursor + 1].text) -> ctxCursor + 1
                else -> -1
            }
            if (matchIdx >= 0) {
                matchedCount++
                lastMatchedIdx = matchIdx
                ctxCursor = matchIdx + 1
            }
        }

        if (matchedCount == termTokens.size) {
            spans.add(contextTokens[startIdx].start until contextTokens[lastMatchedIdx].endExclusive)
            startIdx = lastMatchedIdx + 1
        } else {
            startIdx++
        }
    }
    return spans
}

private fun tokenMatches(target: String, candidate: String): Boolean {
    val t = target.lowercase()
    val c = candidate.lowercase()
    if (t == c) return true

    numberEquivalents[t]?.let { prefixes ->
        if (prefixes.any { c.startsWith(it) }) return true
    }

    lemmaEquivalents[t]?.let { prefixes ->
        if (prefixes.any { c.startsWith(it) }) return true
    }

    if (t.length <= 3 || c.length <= 3) return false
    if (t.any { it.isDigit() } || c.any { it.isDigit() }) return false

    val lcp = commonPrefixLength(t, c)
    val maxLen = max(t.length, c.length)

    if (min(t.length, c.length) in 4..6 && lcp >= 3 && lcp * 2 >= maxLen) {
        return true
    }

    return lcp >= 4 && lcp * 2 >= maxLen
}

private fun commonPrefixLength(a: String, b: String): Int {
    val limit = min(a.length, b.length)
    var i = 0
    while (i < limit && a[i] == b[i]) {
        i++
    }
    return i
}

private fun tokenizeWords(text: String): List<WordToken> {
    val tokens = mutableListOf<WordToken>()
    var i = 0
    while (i < text.length) {
        if (isWordChar(text[i])) {
            val start = i
            while (i < text.length && isWordChar(text[i])) {
                i++
            }
            tokens.add(WordToken(text.substring(start, i), start, i))
        } else {
            i++
        }
    }
    return tokens
}

private fun isWordChar(ch: Char): Boolean = ch.isLetterOrDigit() || ch == '/'

private fun mergeAdjacentRanges(ranges: List<IntRange>): List<IntRange> {
    if (ranges.size <= 1) return ranges
    val merged = mutableListOf<IntRange>()
    var current = ranges.first()
    for (i in 1 until ranges.size) {
        val next = ranges[i]
        if (next.first <= current.last + 2) {
            current = current.first..next.last
        } else {
            merged.add(current)
            current = next
        }
    }
    merged.add(current)
    return merged
}

private fun mergeOverlappingRanges(ranges: List<IntRange>): List<IntRange> {
    if (ranges.size <= 1) return ranges
    val merged = mutableListOf<IntRange>()
    var current = ranges.first()
    for (i in 1 until ranges.size) {
        val next = ranges[i]
        if (next.first <= current.last + 1) {
            current = current.first..max(current.last, next.last)
        } else {
            merged.add(current)
            current = next
        }
    }
    merged.add(current)
    return merged
}
