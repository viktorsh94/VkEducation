package io.mmaltsev.vkeducation.data.appdetails

import io.mmaltsev.vkeducation.domain.appdetails.Category
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class AppDetailsDtoTest {

    @Test
    fun jsonWithScreenshotUrlList_parsesScreenshots() {
        val json = Json { ignoreUnknownKeys = true }
        val payload = """
            {
              "id": "id-1",
              "name": "QuickNote",
              "developer": "QuickSoft Inc.",
              "category": "Производительность",
              "ageRating": 3,
              "size": 8.2,
              "iconUrl": "https://example.com/icon.png",
              "screenshotUrlList": [
                "https://example.com/1.png",
                "https://example.com/2.png"
              ],
              "description": "Описание"
            }
        """.trimIndent()

        val dto = json.decodeFromString<AppDetailsDto>(payload)

        assertEquals(Category.PRODUCTIVITY, dto.category)
        assertEquals(8.2, dto.size, 0.001)
        assertEquals(listOf("https://example.com/1.png", "https://example.com/2.png"), dto.screenshots)
        assertEquals(
            listOf("https://example.com/1.png", "https://example.com/2.png"),
            AppDetailsMapper().toDomain(dto).screenshotUrlList,
        )
    }
}
