package com.example.data.local.json

import android.content.Context
import com.example.domain.model.ConstitutionArticle
import com.example.domain.model.ConstitutionDocument
import com.example.domain.model.ConstitutionSection
import com.example.domain.model.ExamQuestion
import com.example.domain.model.LegalTerm
import com.example.domain.model.TermCategory
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@JsonClass(generateAdapter = true)
data class ConstitutionDatasetDto(
    val questions: List<QuestionDto>,
    val terms: List<TermDto>
)

@JsonClass(generateAdapter = true)
data class QuestionDto(
    val id: String,
    val chapter: String,
    val chapterRu: String,
    val article: String,
    val questionLt: String,
    val questionRu: String,
    val optionsLt: List<String>,
    val optionsRu: List<String>,
    val correctIndex: Int,
    val explanationRu: String,
    val isRealExam: Boolean = false
) {
    fun toDomain(): ExamQuestion = ExamQuestion(
        id = id,
        chapter = chapter,
        chapterRu = chapterRu,
        article = article,
        questionLt = questionLt,
        questionRu = questionRu,
        optionsLt = optionsLt,
        optionsRu = optionsRu,
        correctIndex = correctIndex,
        explanationRu = explanationRu,
        isRealExam = isRealExam
    )
}

@JsonClass(generateAdapter = true)
data class TermDto(
    val id: String,
    val category: String,
    val termLt: String,
    val translationRu: String,
    val article: String,
    val contextLt: String,
    val contextRu: String,
    val hintRu: String
) {
    fun toDomain(): LegalTerm = LegalTerm(
        id = id,
        category = TermCategory.fromJsonKey(category),
        termLt = termLt,
        translationRu = translationRu,
        article = article,
        contextLt = contextLt,
        contextRu = contextRu,
        hintRu = hintRu
    )
}

@JsonClass(generateAdapter = true)
data class ConstitutionArticleDto(
    val id: String,
    val number: String,
    val textLt: String,
    val textRu: String,
    val noteRu: String? = null
) {
    fun toDomain(): ConstitutionArticle = ConstitutionArticle(
        id = id,
        number = number,
        textLt = textLt,
        textRu = textRu,
        noteRu = noteRu
    )
}

@JsonClass(generateAdapter = true)
data class ConstitutionSectionDto(
    val id: String,
    val roman: String,
    val shortTitleRu: String,
    val titleLt: String,
    val titleRu: String,
    val articles: List<ConstitutionArticleDto>
) {
    fun toDomain(): ConstitutionSection = ConstitutionSection(
        id = id,
        roman = roman,
        shortTitleRu = shortTitleRu,
        titleLt = titleLt,
        titleRu = titleRu,
        articles = articles.map { it.toDomain() }
    )
}

@JsonClass(generateAdapter = true)
data class ConstitutionDocumentDto(
    val titleLt: String,
    val titleRu: String,
    val subtitleRu: String,
    val editorialNoteRu: String,
    val sections: List<ConstitutionSectionDto>
) {
    fun toDomain(): ConstitutionDocument = ConstitutionDocument(
        titleLt = titleLt,
        titleRu = titleRu,
        subtitleRu = subtitleRu,
        editorialNoteRu = editorialNoteRu,
        sections = sections.map { it.toDomain() }
    )
}

data class ConstitutionDataset(
    val questions: List<ExamQuestion>,
    val terms: List<LegalTerm>
)

class AssetConstitutionLoader(private val context: Context) {
    private val moshi: Moshi by lazy {
        Moshi.Builder().build()
    }

    suspend fun loadDataset(assetFileName: String = "constitution_data.json"): ConstitutionDataset =
        withContext(Dispatchers.IO) {
            val json = context.assets.open(assetFileName).bufferedReader().use { it.readText() }
            val adapter = moshi.adapter(ConstitutionDatasetDto::class.java)
            val parsed = adapter.fromJson(json)
                ?: throw IllegalStateException("Не удалось разобрать файл $assetFileName")
            ConstitutionDataset(
                questions = parsed.questions.map { it.toDomain() },
                terms = parsed.terms.map { it.toDomain() }
            )
        }

    suspend fun loadConstitutionDocument(
        assetFileName: String = "constitution_text.json"
    ): ConstitutionDocument = withContext(Dispatchers.IO) {
        val json = context.assets.open(assetFileName).bufferedReader().use { it.readText() }
        val adapter = moshi.adapter(ConstitutionDocumentDto::class.java)
        val parsed = adapter.fromJson(json)
            ?: throw IllegalStateException("Не удалось разобрать файл $assetFileName")
        parsed.toDomain()
    }
}
