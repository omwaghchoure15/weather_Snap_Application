package com.android.weathersnap.presentation.screen.weather

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.android.weathersnap.domain.model.WeatherData
import com.android.weathersnap.presentation.ui.theme.*

@Composable
fun WeatherScreen(
    onNavigateToReports: () -> Unit,
    onCreateReport: (String) -> Unit,
    viewModel: WeatherViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val cities by viewModel.cities.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current

    Box(
        modifier = Modifier.fillMaxSize().background(AppBackground)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 16.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "WeatherSnap",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextPrimary,
                    )
                    Text(
                        text  = "Live weather reports and camera overview",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                FilledTonalButton(
                    onClick = onNavigateToReports,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = AccentGreen, contentColor   = Color.Black,),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text("Reports", fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(Modifier.height(16.dp))

            // Search field
            OutlinedTextField(
                value = query,
                onValueChange = viewModel::onQueryChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("City", color = TextSecondary) },
                label = { Text("City", color = TextSecondary) },
                supportingText = {
                    Text(
                        "Enter more than 2 letters to start city suggestions",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodySmall,
                    )
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onQueryChange("") }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Clear", tint = TextSecondary)
                        }
                    } else {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = AccentGreen)
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                colors = outlinedTextFieldColors(),
                shape = RoundedCornerShape(12.dp),
            )

            // City suggestions
            AnimatedVisibility(
                visible = cities.isNotEmpty(),
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 240.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Surface),
                ) {
                    items(cities) { city ->
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .clickable {
                                    focusManager.clearFocus()
                                    viewModel.onCitySelected(city)
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = AccentGreen,
                                modifier = Modifier.size(18.dp),
                            )
                            Column {
                                Text(
                                    text  = city.name ?: "Unknown",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                city.country?.let {
                                    Text(
                                        text  = it,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                    )
                                }
                            }
                        }
                        if (city != cities.last()) {
                            HorizontalDivider(color = DividerColor, thickness = 0.5.dp)
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            //Weather state
            AnimatedContent(
                targetState = uiState,
                transitionSpec = {
                    fadeIn(animationSpec = tween(300)) togetherWith
                    fadeOut(animationSpec = tween(200))
                },
                label = "weather_state",
            ) { state ->
                when (state) {
                    WeatherUiState.Idle -> IdleState()
                    WeatherUiState.Loading -> LoadingState()
                    is WeatherUiState.Error -> ErrorState(state.message)
                    is WeatherUiState.Success -> WeatherSuccessContent(
                        data = state.data,
                        onCreateReport = {
                            val json = viewModel.currentWeatherAsJson()
                            if (json != null) onCreateReport(json)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun IdleState() {
    Box(
        modifier = Modifier.fillMaxWidth().padding(top = 60.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Rounded.WbCloudy,
                contentDescription = null,
                tint = AccentGreen.copy(alpha = 0.5f),
                modifier = Modifier.size(64.dp),
            )
            Spacer(Modifier.height(12.dp))
            Text("Search a city to get started", color = TextSecondary)
        }
    }
}

@Composable
private fun LoadingState() {
    Box(
        modifier = Modifier.fillMaxWidth().padding(top = 60.dp),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(color = AccentGreen, strokeWidth = 2.dp)
    }
}

@Composable
private fun ErrorState(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ErrorTint)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Rounded.ErrorOutline, null, tint = ErrorText, modifier = Modifier.size(22.dp))
            Text(message, color = ErrorText, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun WeatherSuccessContent(
    data: WeatherData,
    onCreateReport: () -> Unit,
) {
    Column {
        // Weather card
        Box(
            modifier = Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Surface)
                .padding(20.dp),
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column {
                        Text(
                            text  = "${data.cityName}, ${data.country}",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text  = data.condition,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                    }
                    Text(
                        text  = "${data.temperature.toInt()}°C",
                        style = MaterialTheme.typography.displaySmall,
                        color = AccentGreen,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    MetricChip("Humidity", "${data.humidity}%", Icons.Rounded.WaterDrop)
                    MetricChip("Wind", "${data.windSpeed} m/s", Icons.Rounded.Air)
                    MetricChip("Pressure", "${data.pressure.toInt()} hPa", Icons.Rounded.Speed)
                }

                Spacer(Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier.size(8.dp)
                                .background(AccentGreen, shape = RoundedCornerShape(50))
                        )
                        Text("Report readiness", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                        Text("Camera and Room DB enabled", color = AccentGreen, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    }
                }

                Spacer(Modifier.height(12.dp))

                Button(
                    onClick = onCreateReport,
                    modifier = Modifier.fillMaxWidth(),
                    colors   = ButtonDefaults.buttonColors(
                        containerColor = AccentGreen,
                        contentColor   = Color.Black,
                    ),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Rounded.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Create Report", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun MetricChip(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(ChipBackground)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun outlinedTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = AccentGreen,
    unfocusedBorderColor = DividerColor,
    focusedLabelColor = AccentGreen,
    unfocusedLabelColor = TextSecondary,
    cursorColor = AccentGreen,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
)
