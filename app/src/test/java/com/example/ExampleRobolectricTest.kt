package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.json.AssetConstitutionLoader
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches Konstitucija LT`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Konstitucija LT", appName)
    }

    @Test
    fun `constitution json dataset loads valid questions and terms`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dataset = AssetConstitutionLoader(context).loadDataset()
        assertTrue("Expected at least 30 questions", dataset.questions.size >= 30)
        assertTrue("Expected at least 40 terms", dataset.terms.size >= 40)

        dataset.questions.forEach { q ->
            assertEquals(3, q.optionsLt.size)
            assertEquals(3, q.optionsRu.size)
            assertTrue(q.correctIndex in 0..2)
            assertTrue(q.questionLt.isNotBlank())
            assertTrue(q.explanationRu.isNotBlank())
        }

        dataset.terms.forEach { t ->
            assertTrue(t.termLt.isNotBlank())
            assertTrue(t.translationRu.isNotBlank())
            assertTrue(t.article.isNotBlank())
            assertTrue(t.contextLt.isNotBlank())
        }
    }
}
