package io.mmaltsev.vkeducation.presentation.appdetails

import androidx.compose.runtime.Immutable

@Immutable
data class ScreenshotViewerState(
    val screenshotUrlList: List<String>,
    val selectedIndex: Int,
) {
    val count: Int
        get() = screenshotUrlList.size

    val currentUrl: String
        get() = screenshotUrlList[selectedIndex]

    val canGoPrevious: Boolean
        get() = selectedIndex > 0

    val canGoNext: Boolean
        get() = selectedIndex < count - 1

    fun previous(): ScreenshotViewerState =
        if (canGoPrevious) copy(selectedIndex = selectedIndex - 1) else this

    fun next(): ScreenshotViewerState =
        if (canGoNext) copy(selectedIndex = selectedIndex + 1) else this

    companion object {
        fun create(screenshotUrlList: List<String>, index: Int): ScreenshotViewerState? =
            if (index in screenshotUrlList.indices) {
                ScreenshotViewerState(
                    screenshotUrlList = screenshotUrlList,
                    selectedIndex = index,
                )
            } else {
                null
            }
    }
}
