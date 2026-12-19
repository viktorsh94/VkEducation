package io.mmaltsev.vkeducation.presentation.appdetails

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import coil3.compose.SubcomposeAsyncImageContent
import io.mmaltsev.vkeducation.R
import io.mmaltsev.vkeducation.presentation.theme.VkEducationTheme

@Composable
fun ScreenshotViewer(
    state: ScreenshotViewerState,
    onCloseClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .safeDrawingPadding()
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onCloseClick) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = null,
                    tint = Color.White,
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.screenshot_viewer_close),
                    color = Color.White,
                )
            }
            Text(
                text = stringResource(
                    R.string.screenshot_viewer_counter,
                    state.selectedIndex + 1,
                    state.count,
                ),
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            SubcomposeAsyncImage(
                model = state.currentUrl,
                contentDescription = stringResource(
                    R.string.screenshot_viewer_image_description,
                    state.selectedIndex + 1,
                    state.count,
                ),
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
                loading = {
                    CircularProgressIndicator(color = Color.White)
                },
                success = {
                    SubcomposeAsyncImageContent()
                },
                error = {
                    Text(
                        text = stringResource(R.string.screenshot_viewer_error),
                        color = Color.White,
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                    )
                },
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(
                onClick = onPreviousClick,
                enabled = state.canGoPrevious,
                modifier = Modifier.weight(1f),
            ) {
                Text(text = stringResource(R.string.screenshot_viewer_previous))
            }
            Button(
                onClick = onNextClick,
                enabled = state.canGoNext,
                modifier = Modifier.weight(1f),
            ) {
                Text(text = stringResource(R.string.screenshot_viewer_next))
            }
        }
    }
}

@Preview
@Composable
private fun Preview() {
    VkEducationTheme {
        ScreenshotViewer(
            state = ScreenshotViewerState(
                screenshotUrlList = listOf("1", "2", "3", "4"),
                selectedIndex = 1,
            ),
            onCloseClick = {},
            onPreviousClick = {},
            onNextClick = {},
        )
    }
}
