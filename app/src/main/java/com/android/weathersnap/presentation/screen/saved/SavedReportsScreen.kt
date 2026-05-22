package com.android.weathersnap.presentation.screen.saved

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.android.weathersnap.domain.model.WeatherReport
import com.android.weathersnap.presentation.ui.theme.*
import com.android.weathersnap.util.toReadableSize
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun SavedReportsScreen(
    onNavigateBack: () -> Unit,
    viewModel: SavedReportsViewModel = hiltViewModel(),
) {
    val reports by viewModel.reports.collectAsStateWithLifecycle()

    Box(
        modifier = Modifier.fillMaxSize().background(AppBackground)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().statusBarsPadding()
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        "Saved Reports",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "${reports.size} report${if (reports.size != 1) "s" else ""} saved",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                FilledTonalButton(
                    onClick = onNavigateBack,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = Surface, contentColor   = TextPrimary,
                    ),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text("Back")
                }
            }

            // Content
            AnimatedContent(
                targetState = reports.isEmpty(),
                transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(200)) },
                label = "reports_content",
            ) { isEmpty ->
                if (isEmpty) {
                    EmptyReportsState()
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        items(reports, key = { it.id }) { report ->
                            ReportCard(report)
                        }
                        item { Spacer(Modifier.navigationBarsPadding()) }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyReportsState() {
    Box(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Rounded.FolderOff,
                contentDescription = null,
                tint = AccentGreen.copy(alpha = 0.4f),
                modifier = Modifier.size(72.dp),
            )
            Spacer(Modifier.height(16.dp))
            Text(
                "No reports yet",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Search a city and create your first weather report",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
        }
    }
}

@Composable
private fun ReportCard(report: WeatherReport) {
    Box(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Surface),
    ) {
        Column {
            // Photo
            Box(
                modifier = Modifier.fillMaxWidth().height(200.dp),
            ) {
                AsyncImage(
                    model = report.imagePath,
                    contentDescription = "Report photo",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }

            // Details
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column {
                        Text(
                            "${report.weather.cityName}, ${report.weather.country}",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            report.weather.condition,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        Text(
                            report.timestamp.toFormattedDate(),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    Text(
                        "${report.weather.temperature.toInt()}°C",
                        style = MaterialTheme.typography.headlineSmall,
                        color = AccentGreen,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }

                Spacer(Modifier.height(12.dp))

                // Size badges
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SizePill("Original", report.originalSizeBytes.toReadableSize(), AccentAmber)
                    SizePill("Compressed", report.compressedSizeBytes.toReadableSize(), AccentGreen)
                }

                if (report.notes.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(ChipBackground)
                            .padding(10.dp),
                    ) {
                        Text(
                            report.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SizePill(label: String, value: String, accentColor: Color) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(ChipBackground)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.labelSmall, color = accentColor, fontWeight = FontWeight.Bold)
    }
}

private fun Long.toFormattedDate(): String =
    SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(this))
