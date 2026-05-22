package com.android.weathersnap.presentation.screen.report

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.navigation.compose.currentBackStackEntryAsState
import coil.compose.AsyncImage
import com.android.weathersnap.presentation.ui.theme.*
import com.android.weathersnap.util.toReadableSize

@Composable
fun CreateReportScreen(
    onNavigateBack: () -> Unit,
    onNavigateToCamera: () -> Unit,
    onReportSaved: () -> Unit,
    navController: androidx.navigation.NavController,
    viewModel: CreateReportViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val compressedPath by viewModel.compressedImagePath.collectAsStateWithLifecycle()
    val originalSize by viewModel.originalSizeBytes.collectAsStateWithLifecycle()
    val compressedSize by viewModel.compressedSizeBytes.collectAsStateWithLifecycle()
    val isCompressing by viewModel.isCompressing.collectAsStateWithLifecycle()

    // Observe camera result from backstack
    val currentEntry = navController.currentBackStackEntryAsState()
    LaunchedEffect(currentEntry.value) {
        currentEntry.value?.savedStateHandle?.get<String>("captured_image_path")?.
        let { path ->
                viewModel.onImageCaptured(path)
                currentEntry.value?.savedStateHandle?.remove<String>("captured_image_path")
        }
    }

    // Navigate on save
    LaunchedEffect(uiState) {
        if (uiState is ReportUiState.Saved) onReportSaved()
    }

    Box(
        modifier = Modifier.fillMaxSize().background(AppBackground)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().statusBarsPadding()
        ) {
            // TopBar
            Row(
                modifier = Modifier.fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        "Create Report",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "Capture, compress, annotate",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                FilledTonalButton(
                    onClick = onNavigateBack,
                    colors  = ButtonDefaults.filledTonalButtonColors(containerColor = Surface, contentColor = TextPrimary,),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text("Back")
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Weather snapshot
                viewModel.weather?.let { weather ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Surface)
                            .padding(16.dp),
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top,
                            ) {
                                Column {
                                    Text(
                                        "${weather.cityName}, ${weather.country}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(weather.condition, color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                                }
                                Text(
                                    "${weather.temperature.toInt()}°C",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = AccentGreen,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                InfoChip("Humidity", "${weather.humidity}%", Modifier.weight(1f))
                                InfoChip("Wind", "${weather.windSpeed} m/s", Modifier.weight(1f))
                                InfoChip("Pressure", "${weather.pressure.toInt()} hPa", Modifier.weight(1f))
                            }
                        }
                    }
                }

                //Photo preview
                AnimatedContent(
                    targetState = compressedPath,
                    transitionSpec = { fadeIn(tween(400)) togetherWith fadeOut(tween(200)) },
                    label = "photo_preview",
                ) { path ->
                    if (path != null && !isCompressing) {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(220.dp)
                                .clip(RoundedCornerShape(16.dp))
                        ) {
                            AsyncImage(
                                model = path,
                                contentDescription = "Captured photo",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                            )
                            // Size badges
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                SizeBadge("Original: ${originalSize.toReadableSize()}", AccentAmber)
                                SizeBadge("Compressed: ${compressedSize.toReadableSize()}", AccentGreen)
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Surface)
                                .border(1.dp, DividerColor, RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isCompressing) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator(color = AccentGreen, strokeWidth = 2.dp)
                                    Spacer(Modifier.height(8.dp))
                                    Text("Compressing…", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                                }
                            } else {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Rounded.AddAPhoto, null, tint = TextSecondary, modifier = Modifier.size(36.dp))
                                    Spacer(Modifier.height(8.dp))
                                    Text("Photo preview", color = TextSecondary)
                                }
                            }
                        }
                    }
                }


                OutlinedButton(
                    onClick = onNavigateToCamera,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentGreen),
                    border = androidx.compose.foundation.BorderStroke(1.dp, AccentGreen),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Rounded.CameraAlt, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Capture Photo", fontWeight = FontWeight.SemiBold)
                }

                // Notes
                Column {
                    Text(
                        "Field Notes",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = notes,
                        onValueChange = viewModel::onNotesChanged,
                        modifier = Modifier.fillMaxWidth().height(120.dp),
                        placeholder = { Text("Notes…", color = TextSecondary) },
                        colors = outlinedFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                    )
                }

                // Error
                if (uiState is ReportUiState.Error) {
                    Box(
                        modifier = Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ErrorTint)
                            .padding(12.dp),
                    ) {
                        Text((uiState as ReportUiState.Error).message, color = ErrorText)
                    }
                }

                // Save button
                Button(
                    onClick = viewModel::saveReport,
                    enabled = compressedPath != null && !isCompressing && uiState !is ReportUiState.Saving,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccentGreen,
                        contentColor = Color.Black,
                        disabledContainerColor = AccentGreen.copy(alpha = 0.4f),
                        disabledContentColor = Color.Black.copy(alpha = 0.4f),
                    ),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    if (uiState is ReportUiState.Saving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.Black,
                            strokeWidth = 2.dp,
                        )
                        Spacer(Modifier.width(8.dp))
                    } else {
                        Icon(Icons.Rounded.Save, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("Save Report", fontWeight = FontWeight.Bold)
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun InfoChip(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(ChipBackground)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.bodySmall, color = TextPrimary, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SizeBadge(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color.Black.copy(alpha = 0.7f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun outlinedFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = AccentGreen,
    unfocusedBorderColor = DividerColor,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    cursorColor = AccentGreen,
)
