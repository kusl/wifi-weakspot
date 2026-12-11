@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.github.kusl.wifiweakspot.feature.settings

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.github.kusl.wifiweakspot.core.i18n.strings
import com.github.kusl.wifiweakspot.core.log.LogFormat
import com.github.kusl.wifiweakspot.core.log.LogLevel
import com.github.kusl.wifiweakspot.di.appViewModel
import kotlinx.coroutines.launch

@Composable
fun LogScreen(onBack: () -> Unit, viewModel: LogViewModel = appViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val s = strings.settings
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val list = rememberLazyListState()

    LaunchedEffect(state.lines.size) {
        if (state.lines.isNotEmpty()) list.scrollToItem(state.lines.lastIndex)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(s.logTitle) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, strings.common.back) } },
                actions = {
                    IconButton(onClick = {
                        viewModel.copy(s.logTitle)
                        scope.launch { snackbar.showSnackbar(s.logCopied) }
                    }) { Icon(Icons.Default.ContentCopy, s.logCopy) }
                    IconButton(onClick = {
                        viewModel.shareFile(s.logShare) { shared ->
                            if (!shared) scope.launch { snackbar.showSnackbar(s.logShareFailed) }
                        }
                    }) { Icon(Icons.Default.Share, s.logShare) }
                    IconButton(onClick = viewModel::clear) { Icon(Icons.Default.DeleteOutline, s.logClear) }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Text(
                s.logExplanation,
                Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    LogLevel.DEBUG to s.logFilterAll,
                    LogLevel.INFO to s.logFilterInfo,
                    LogLevel.WARN to s.logFilterWarnings,
                    LogLevel.ERROR to s.logFilterErrors,
                ).forEach { (level, label) ->
                    FilterChip(selected = state.minLevel == level, onClick = { viewModel.setMinLevel(level) }, label = { Text(label) })
                }
            }
            Text(
                s.logCount(state.lines.size, state.total),
                Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HorizontalDivider()
            if (state.lines.isEmpty()) {
                Text(s.logEmpty, Modifier.padding(16.dp), style = MaterialTheme.typography.bodyLarge)
            } else {
                SelectionContainer(Modifier.fillMaxSize()) {
                    LazyColumn(
                        state = list,
                        modifier = Modifier.fillMaxSize().horizontalScroll(rememberScrollState()).testTag("log-lines"),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
                    ) {
                        itemsIndexed(state.lines, key = { index, entry -> "$index-${entry.timeMillis}" }) { _, entry ->
                            Text(
                                LogFormat.line(entry),
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.bodySmall,
                                color = levelColor(entry.level),
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun levelColor(level: LogLevel): Color = when (level) {
    LogLevel.ERROR -> MaterialTheme.colorScheme.error
    LogLevel.WARN -> MaterialTheme.colorScheme.tertiary
    LogLevel.INFO -> MaterialTheme.colorScheme.onSurface
    LogLevel.DEBUG, LogLevel.VERBOSE -> MaterialTheme.colorScheme.onSurfaceVariant
}
