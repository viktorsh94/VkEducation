package io.mmaltsev.vkeducation.presentation.appdetails

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.mmaltsev.vkeducation.domain.appdetails.GetSimilarAppsUseCase
import io.mmaltsev.vkeducation.domain.appdetails.GetAppDetailsUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.Channel.Factory.BUFFERED
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AppDetailsViewModel @Inject constructor(
    private val getAppDetailsUseCase: GetAppDetailsUseCase,
    private val getSimilarAppsUseCase: GetSimilarAppsUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow<AppDetailsState>(AppDetailsState.Loading)
    val state = _state.asStateFlow()

    private val _events = Channel<AppDetailsEvent>(BUFFERED)
    val events = _events.receiveAsFlow()

    private var loadingJob: Job? = null

    init {
        getAppDetails()
    }

    fun showUnderDevelopmentMessage() {
        viewModelScope.launch {
            _events.send(AppDetailsEvent.UnderDevelopment)
        }
    }

    fun collapseDescription() {
        _state.update { currentState ->
            if (currentState is AppDetailsState.Content) {
                currentState.copy(descriptionCollapsed = true)
            } else {
                currentState
            }
        }
    }

    fun getAppDetails() {
        loadingJob?.cancel()
        loadingJob = viewModelScope.launch {
            _state.value = AppDetailsState.Loading

            try {
                val similarApps = getSimilarAppsUseCase()
                getAppDetailsUseCase("fa2e31b8-1234-4cf7-9914-108a170a1b01").collect { appDetails ->
                    val previousContent = _state.value as? AppDetailsState.Content
                    _state.value = AppDetailsState.Content(
                        appDetails = appDetails,
                        similarApps = similarApps,
                        descriptionCollapsed = previousContent?.descriptionCollapsed ?: false,
                        screenshotViewer = previousContent?.screenshotViewer
                            ?.takeIf { it.screenshotUrlList == appDetails.screenshotUrlList.orEmpty() },
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = AppDetailsState.Error
                Log.e("AppDetailsViewModel", "Failed to load app details", e)
            }
        }
    }

    fun openScreenshot(index: Int) {
        _state.update { currentState ->
            if (currentState is AppDetailsState.Content) {
                val viewerState = ScreenshotViewerState.create(
                    screenshotUrlList = currentState.appDetails.screenshotUrlList.orEmpty(),
                    index = index,
                )
                if (viewerState != null) {
                    currentState.copy(screenshotViewer = viewerState)
                } else {
                    currentState
                }
            } else {
                currentState
            }
        }
    }

    fun closeScreenshot() {
        _state.update { currentState ->
            if (currentState is AppDetailsState.Content) {
                currentState.copy(screenshotViewer = null)
            } else {
                currentState
            }
        }
    }

    fun showPreviousScreenshot() {
        _state.update { currentState ->
            if (currentState is AppDetailsState.Content) {
                currentState.copy(screenshotViewer = currentState.screenshotViewer?.previous())
            } else {
                currentState
            }
        }
    }

    fun showNextScreenshot() {
        _state.update { currentState ->
            if (currentState is AppDetailsState.Content) {
                currentState.copy(screenshotViewer = currentState.screenshotViewer?.next())
            } else {
                currentState
            }
        }
    }
}
