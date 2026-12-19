package io.mmaltsev.vkeducation.data.appdetails.local

import io.mmaltsev.vkeducation.domain.appdetails.AppDetails
import io.mmaltsev.vkeducation.domain.appdetails.Category
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppDetailsEntityMapperTest {

    private val mapper = AppDetailsEntityMapper()

    private fun appDetails(screenshots: List<String>?) = AppDetails(
        id = "id-1",
        name = "Приложение",
        developer = "Разработчик",
        category = Category.GAME,
        ageRating = 12,
        size = 10f,
        iconUrl = "https://example.com/icon.png",
        screenshotUrlList = screenshots,
        description = "Описание",
    )

    @Test
    fun toDomain_afterToEntity_preservesScreenshots() {
        val original = appDetails(
            listOf(
                "https://example.com/1.png",
                "https://example.com/2.png",
                "https://example.com/3.png",
            )
        )

        val restored = mapper.toDomain(mapper.toEntity(original))

        assertEquals(original, restored)
    }

    @Test
    fun toDomain_afterToEntity_preservesNullScreenshots() {
        val original = appDetails(null)

        val restored = mapper.toDomain(mapper.toEntity(original))

        assertEquals(original, restored)
        assertNull(restored.screenshotUrlList)
    }

    @Test
    fun toDomain_afterToEntity_emptyScreenshotsBecomeNull() {
        val original = appDetails(emptyList())

        val restored = mapper.toDomain(mapper.toEntity(original))

        assertNull(restored.screenshotUrlList)
    }
}
