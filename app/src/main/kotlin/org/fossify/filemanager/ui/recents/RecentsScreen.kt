package org.fossify.filemanager.ui.recents

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import org.fossify.commons.views.MyRecyclerView
import org.fossify.filemanager.R

@Composable
fun RecentsScreen(
    state: RecentsUiState,
    onRefresh: () -> Unit,
    onSetupRecyclerView: (MyRecyclerView) -> Unit,
    modifier: Modifier = Modifier,
) {
    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = {
            if (state.isSwipeRefreshEnabled) {
                onRefresh()
            }
        },
        modifier = modifier.fillMaxSize(),
    ) {
        if (state.items.isEmpty() && !state.isRefreshing) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                Text(
                    text = stringResource(R.string.no_items_found),
                    style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic),
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 16.dp),
                )
            }
        } else {
            AndroidView(
                factory = { context ->
                    MyRecyclerView(context).apply {
                        onSetupRecyclerView(this)
                    }
                },
                update = { recyclerView ->
                    onSetupRecyclerView(recyclerView)
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
