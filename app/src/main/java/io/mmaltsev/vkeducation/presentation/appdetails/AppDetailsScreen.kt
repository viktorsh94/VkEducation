package io.mmaltsev.vkeducation.presentation.appdetails

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import io.mmaltsev.vkeducation.R
import kotlinx.coroutines.flow.Flow

@Composable
fun AppDetailsScreen() {
    val viewModel = hiltViewModel<AppDetailsViewModel>()
    val state by viewModel.state.collectAsState()
    val events = viewModel.events

    val snackbarHostState = remember { SnackbarHostState() }
    val isScreenshotViewerOpen = (state as? AppDetailsState.Content)?.screenshotViewer != null

    BackHandler(enabled = isScreenshotViewerOpen) {
        viewModel.closeScreenshot()
    }

    ObserveEvents(
        events = events,
        snackbarHostState = snackbarHostState,
    )

    Scaffold(
        snackbarHost = {
            SnackbarHost(snackbarHostState)
        },
        modifier = Modifier.background(MaterialTheme.colorScheme.surface)
    ) { contentPadding ->
        when (val currentState = state) {
            is AppDetailsState.Loading -> {
                AppDetailsLoading(
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding()
                        .padding(contentPadding),
                )
            }

            is AppDetailsState.Error -> {
                AppDetailsError(
                    onRefreshClick = { viewModel.getAppDetails() },
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding()
                        .padding(contentPadding),
                )
            }

            is AppDetailsState.Content -> {
                val screenshotViewer = currentState.screenshotViewer
                if (screenshotViewer != null) {
                    ScreenshotViewer(
                        state = screenshotViewer,
                        onCloseClick = { viewModel.closeScreenshot() },
                        onPreviousClick = { viewModel.showPreviousScreenshot() },
                        onNextClick = { viewModel.showNextScreenshot() },
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    AppDetailsContent(
                        content = currentState,
                        onBackClick = {
                            // TODO: Открыть предыдущий экран через Jetpack Navigation
                            viewModel.showUnderDevelopmentMessage()
                        },
                        onShareClick = {
                            viewModel.showUnderDevelopmentMessage()
                        },
                        onInstallClick = {
                            viewModel.showUnderDevelopmentMessage()
                        },
                        onReadMoreClick = {
                            viewModel.collapseDescription()
                        },
                        onSimilarAppDownloadClick = {
                            viewModel.showUnderDevelopmentMessage()
                        },
                        onDeveloperClick = {
                            viewModel.showUnderDevelopmentMessage()
                        },
                        onScreenshotClick = { index ->
                            viewModel.openScreenshot(index)
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .safeDrawingPadding()
                            .padding(contentPadding),
                    )
                }
            }
        }
    }
}

@Composable
private fun ObserveEvents(
    events: Flow<AppDetailsEvent>,
    snackbarHostState: SnackbarHostState,
) {
    val underDevelopementText = stringResource(R.string.under_development)

    LaunchedEffect(Unit) {
        events.collect { event ->
            when (event) {
                is AppDetailsEvent.UnderDevelopment -> {
                    snackbarHostState.showSnackbar(underDevelopementText)
                }
            }
        }
    }
}