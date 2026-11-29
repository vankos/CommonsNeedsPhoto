package com.example.commonsneedsphoto.data.upload

import com.example.commonsneedsphoto.data.model.NearbyPlace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WikitextBuilderTest {

    private val place = NearbyPlace(
        qid = "Q123",
        label = "Old Tower",
        description = "tower in Testville",
        latitude = 44.4268,
        longitude = 26.1025,
        instanceOf = "tower",
        commonsCategory = "Old Tower",
    )

    private fun build(
        description: String = "The old tower",
        author: String = "Jane",
        category: String? = "Old Tower",
        license: UploadLicense = UploadLicense.CC_BY_SA_4,
        appVersion: String = "2026.11.22",
        place: NearbyPlace = this.place,
        date: LocalDate = LocalDate.of(2026, 11, 22),
    ): String = WikitextBuilder.build(
        place = place,
        description = description,
        author = author,
        category = category,
        license = license,
        appVersion = appVersion,
        date = date,
    )

    /** The value of the Information template's description parameter. */
    private fun descriptionOf(text: String): String =
        text.lineSequence()
            .first { it.startsWith("|description=") }
            .substringAfter("|description=")

    /** The Information template without its closing braces. */
    private fun informationOf(text: String): String =
        text.substringAfter("{{Information\n").substringBefore("\n}}\n")

    @Test
    fun `builds a Commons information page with licence and location`() {
        val text = build()

        assertTrue(text.contains("== {{int:filedesc}} =="))
        assertTrue(text.contains("{{Information"))
        assertTrue(text.contains("|description=The old tower"))
        assertTrue(text.contains("|source={{own}}"))
        assertTrue(text.contains("|author=[[User:Jane|Jane]]"))
        assertTrue(text.contains("|date=2026-11-22"))
        assertTrue(text.contains("{{On Wikidata|Q123}}"))
        assertTrue(text.contains("{{Location|44.4268|26.1025}}"))
        assertTrue(text.contains("== {{int:license-header}} =="))
        assertTrue(text.contains("{{self|cc-by-sa-4.0}}"))
        assertTrue(text.contains("{{Uploaded from Mobile|platform=Android|version=2026.11.22}}"))
        assertTrue(text.contains("[[Category:Old Tower]]"))
        assertFalse(text.contains("{{subst:unc}}"))
    }

    @Test
    fun `keeps the description free of templates and places On Wikidata after Information`() {
        val text = build()

        assertEquals("The old tower", descriptionOf(text))
        assertFalse(descriptionOf(text).contains("{"))
        assertFalse(descriptionOf(text).contains("}"))
        assertFalse(descriptionOf(text).contains("\n"))
        assertFalse(informationOf(text).contains("On Wikidata"))
        assertTrue(
            text.contains(
                "}}\n{{On Wikidata|Q123}}\n\n{{Location|44.4268|26.1025}}",
            ),
        )
    }

    @Test
    fun `keeps On Wikidata out of the description for the La Boba upload`() {
        val text = build(
            place = place.copy(qid = "Q140739124", label = "La Boba y el Gato Rancio"),
            description = "La Boba y el Gato Rancio",
            author = "Vano111ru",
            category = null,
            appVersion = "2026.11.28.4",
            date = LocalDate.of(2026, 11, 29),
        )

        val expectedInformation = listOf(
            "{{Information",
            "|description=La Boba y el Gato Rancio",
            "|source={{own}}",
            "|author=[[User:Vano111ru|Vano111ru]]",
            "|date=2026-11-29",
            "}}",
            "{{On Wikidata|Q140739124}}",
        ).joinToString("\n")

        assertTrue(text, text.contains(expectedInformation))
        assertEquals("La Boba y el Gato Rancio", descriptionOf(text))
        assertFalse(descriptionOf(text).contains("{{"))
        assertFalse(text.contains("{{ on Wikidata"))
    }

    @Test
    fun `uses the selected licence and marks uncategorised files`() {
        val text = build(
            description = "",
            author = "Jane",
            category = null,
            license = UploadLicense.CC0,
            appVersion = "1.0",
        )

        assertTrue(text.contains("|description=Old Tower"))
        assertTrue(text.contains("{{self|cc-zero}}"))
        assertEquals(1, text.split("{{subst:unc}}").size - 1)
        assertTrue(
            text.trimEnd().endsWith(
                "{{Uploaded from Mobile|platform=Android|version=1.0}}\n{{subst:unc}}",
            ),
        )
        assertFalse(text.contains("[[Category:"))
        assertFalse(informationOf(text).contains("subst:unc"))
    }

    @Test
    fun `neutralises wikitext in user input`() {
        val text = build(
            description = "A | tricky {{template}}",
            category = "  Category:Old Tower | bad  ",
            license = UploadLicense.CC_BY_4,
            appVersion = "1.0",
        )

        assertEquals("A &#124; tricky { {template} }", descriptionOf(text))
        assertTrue(text.contains("[[Category:Old Tower bad]]"))
    }

    @Test
    fun `sanitises the place label used as the fallback description`() {
        val text = build(
            description = "",
            place = place.copy(label = "Old {{Tower}}\nwith | pipe"),
        )

        assertEquals("Old { {Tower} } with &#124; pipe", descriptionOf(text))
        assertFalse(descriptionOf(text).contains("{{"))
        assertFalse(descriptionOf(text).contains("\n"))
    }
}
