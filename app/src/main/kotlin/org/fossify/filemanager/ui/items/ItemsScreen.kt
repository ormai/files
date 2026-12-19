package org.fossify.filemanager.ui.items

import android.util.Xml
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import org.fossify.commons.compose.theme.SimpleTheme
import org.fossify.commons.views.Breadcrumbs
import org.fossify.commons.views.MyRecyclerView
import org.fossify.filemanager.R

@Composable
fun ItemsScreen(
    state: ItemsUiState,
    onRefresh: () -> Unit,
    onFabClick: () -> Unit,
    onSetupBreadcrumbs: (Breadcrumbs) -> Unit,
    onSetupRecyclerView: (MyRecyclerView) -> Unit,
    onPlaceholder2Click: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            AndroidView(
                factory = { context ->
                    val parser = context.resources.getLayout(R.layout.items_fragment)
                    val attrs = try {
                        parser.next()
                        parser.next()
                        Xml.asAttributeSet(parser)
                    } catch (_: Exception) {
                        Xml.asAttributeSet(parser)
                    }
                    Breadcrumbs(context, attrs).apply {
                        onSetupBreadcrumbs(this)
                    }
                },
                update = { breadcrumbs ->
                    onSetupBreadcrumbs(breadcrumbs)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, top = 8.dp, end = 8.dp, bottom = 4.dp),
            )

            PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = {
                    if (state.isSwipeRefreshEnabled) {
                        onRefresh()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                if (state.isPlaceholderVisible || state.isPlaceholder2Visible) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (state.isPlaceholderVisible) {
                            Text(
                                text = stringResource(R.string.no_items_found),
                                style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic),
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 16.dp),
                            )
                        }
                        if (state.isPlaceholder2Visible) {
                            Text(
                                text = stringResource(R.string.type_2_characters),
                                style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic),
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .padding(top = 8.dp)
                                    .clickable { onPlaceholder2Click() },
                            )
                        }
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

        if (state.isLoading) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                color = SimpleTheme.colorScheme.primary,
            )
        }

        if (state.isFabVisible) {
            FloatingActionButton(
                onClick = onFabClick,
                containerColor = SimpleTheme.colorScheme.primary,
                contentColor = SimpleTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
            ) {
                Icon(
                    painter = painterResource(
                        if (state.isCreateDocumentIntent) R.drawable.ic_check_vector else R.drawable.ic_plus_vector,
                    ),
                    contentDescription = null,
                )
            }
        }
    }
}
