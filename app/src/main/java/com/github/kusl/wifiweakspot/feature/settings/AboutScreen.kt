@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.github.kusl.wifiweakspot.feature.settings

import com.github.kusl.wifiweakspot.di.inject
import com.github.kusl.wifiweakspot.core.designsystem.exceptBottom
import com.github.kusl.wifiweakspot.core.i18n.strings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.github.kusl.wifiweakspot.core.designsystem.component.SignalMorphBlob
import com.github.kusl.wifiweakspot.core.wifi.SignalQuality

private const val RepositoryUrl = "https://github.com/kusl/wifi-weakspot"
private const val UpstreamUrl = "https://github.com/bernaferrari/wifi-weakspot"

/** The app, its source, where to report problems, and the project it grew from. */
@Composable
fun AboutScreen(onBack: () -> Unit) {
    val platform: com.github.kusl.wifiweakspot.core.platform.PlatformActions = inject()
    val scheme = MaterialTheme.colorScheme
    Scaffold(topBar = {
        TopAppBar(title = {}, navigationIcon = {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, strings.common.back) }
        })
    }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding.exceptBottom()), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 600.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = padding.calculateBottomPadding() + 40.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SignalMorphBlob(quality = SignalQuality.Excellent, color = scheme.primaryContainer, size = 140.dp) {
                    Icon(Icons.Rounded.Wifi, null, Modifier.size(60.dp), tint = scheme.onPrimaryContainer)
                }
                Text("WiFi Weakspot", Modifier.padding(top = 20.dp), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Text(strings.settings.tagline, Modifier.padding(top = 6.dp), style = MaterialTheme.typography.titleMedium, color = scheme.onSurfaceVariant)
                com.github.kusl.wifiweakspot.BuildConfig.VERSION_NAME.let { version ->
                    Surface(shape = CircleShape, color = scheme.surfaceContainerHighest, modifier = Modifier.padding(top = 16.dp)) {
                        Text(strings.settings.version(version), Modifier.padding(horizontal = 16.dp, vertical = 8.dp), style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant)
                    }
                }

                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(top = 24.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    ActionCard(
                        title = "GitHub", body = strings.settings.openSourceLicense, icon = Icons.Rounded.Code,
                        container = scheme.primaryContainer, content = scheme.onPrimaryContainer, badge = MaterialShapes.Cookie9Sided.toShape(),
                        shape = RoundedCornerShape(topStart = 32.dp, bottomStart = 32.dp, topEnd = 8.dp, bottomEnd = 8.dp),
                        onClick = { platform.openUrl(RepositoryUrl) }, modifier = Modifier.weight(1f)
                    )
                    ActionCard(
                        title = strings.settings.feedbackTitle, body = strings.settings.feedbackBody, icon = Icons.Rounded.BugReport,
                        container = scheme.secondaryContainer, content = scheme.onSecondaryContainer, badge = MaterialShapes.Clover4Leaf.toShape(),
                        shape = RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 32.dp, bottomEnd = 32.dp),
                        onClick = { platform.openUrl("$RepositoryUrl/issues") }, modifier = Modifier.weight(1f)
                    )
                }

                TextButton(onClick = { platform.openUrl(UpstreamUrl) }, modifier = Modifier.padding(top = 16.dp)) {
                    Text(strings.settings.basedOn("Bernardo Ferrari"), textAlign = TextAlign.Center)
                }

                Column(Modifier.padding(top = 24.dp, start = 16.dp, end = 16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.VerifiedUser, null, Modifier.size(20.dp), tint = scheme.onSurfaceVariant)
                    Text(strings.settings.privacySummary, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, textAlign = TextAlign.Center)
                    TextButton(onClick = { platform.openUrl("$RepositoryUrl#privacy") }) {
                        Text(strings.settings.privacyPolicy)
                    }
                }
            }
        }
    }
}

/** A bold card for one of the two things people come here for, its icon on an Expressive shape. */
@Composable
private fun ActionCard(
    title: String, body: String, icon: ImageVector, container: Color, content: Color,
    badge: Shape, shape: Shape, onClick: () -> Unit, modifier: Modifier = Modifier
) {
    Surface(onClick = onClick, shape = shape, color = container, contentColor = content, modifier = modifier.fillMaxHeight()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Box(Modifier.size(48.dp).clip(badge).background(content), contentAlignment = Alignment.Center) {
                    Icon(icon, null, Modifier.size(22.dp), tint = container)
                }
                Spacer(Modifier.weight(1f))
                Icon(Icons.AutoMirrored.Filled.OpenInNew, null, Modifier.size(18.dp), tint = content.copy(alpha = 0.7f))
            }
            Text(title, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(body, style = MaterialTheme.typography.bodySmall, color = content.copy(alpha = 0.8f), maxLines = 2)
        }
    }
}
