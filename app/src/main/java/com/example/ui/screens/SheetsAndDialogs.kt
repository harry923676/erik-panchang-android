package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.firebase.AppThemeMode
import com.example.data.firebase.LunarTradition
import com.example.domain.panchang.CityLocation
import com.example.domain.panchang.VedicConstants
import com.example.ui.components.EditorialCard
import com.example.ui.components.PillChip
import com.example.viewmodel.ErikPanchangUiState
import com.google.android.gms.location.LocationServices
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationPickerSheet(
    uiState: ErikPanchangUiState,
    onDismiss: () -> Unit,
    onSelectCity: (CityLocation, Boolean) -> Unit,
    onDetectCoordinates: (Double, Double) -> Unit,
    onDeleteSavedLocation: (String) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var search by remember { mutableStateOf("") }
    var gpsStatus by remember { mutableStateOf<String?>(null) }

    @SuppressLint("MissingPermission")
    fun fetchCoarseLocation() {
        gpsStatus = "Detecting location..."
        val client = LocationServices.getFusedLocationProviderClient(context)
        client.lastLocation
            .addOnSuccessListener { loc ->
                if (loc != null) {
                    onDetectCoordinates(loc.latitude, loc.longitude)
                    onDismiss()
                } else {
                    gpsStatus = "No cached GPS fix yet—choose a city below."
                }
            }
            .addOnFailureListener {
                gpsStatus = "Could not fetch location—choose a city below."
            }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) fetchCoarseLocation()
        else gpsStatus = "Location permission declined—select any city below."
    }

    val filteredCities = remember(search) {
        VedicConstants.CITY_CATALOG.filter {
            search.isBlank() ||
                it.name.contains(search, ignoreCase = true) ||
                it.region.contains(search, ignoreCase = true)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Select Panchang City", style = MaterialTheme.typography.headlineMedium)

            OutlinedButton(
                onClick = {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) fetchCoarseLocation()
                    else permissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("use_current_location_button")
            ) {
                Icon(Icons.Outlined.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Use Current Location (Coarse GPS)")
            }

            if (gpsStatus != null) {
                Text(
                    text = gpsStatus ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search Indian or global cities...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("city_search_input")
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (uiState.savedLocations.isNotEmpty() && search.isBlank()) {
                    item {
                        Text(
                            text = "SAVED CITIES (SYNCED)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    items(uiState.savedLocations, key = { "saved_${it.id}" }) { loc ->
                        val city = CityLocation(loc.cityName, loc.region, loc.latitude, loc.longitude, loc.timeZoneId)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectCity(city, false)
                                    onDismiss()
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(loc.cityName, style = MaterialTheme.typography.titleSmall)
                                Text(loc.region, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onDeleteSavedLocation(loc.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove saved city")
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }

                item {
                    Text(
                        text = "CITY CATALOG",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                items(filteredCities, key = { "${it.name}_${it.region}" }) { city ->
                    val isSelected = city.name == uiState.activeCity.name
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectCity(city, true)
                                onDismiss()
                            }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(city.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${city.region} • ${city.timeZoneId}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = "Active city",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    uiState: ErikPanchangUiState,
    onDismiss: () -> Unit,
    onSelectTradition: (LunarTradition) -> Unit,
    onSelectTheme: (AppThemeMode) -> Unit,
    onSignOut: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val user = Firebase.auth.currentUser

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Settings & Account", style = MaterialTheme.typography.headlineMedium)

            EditorialCard {
                Text(
                    text = if (user?.isAnonymous == true) {
                        "USING AS GUEST (CLOUD SYNC ACTIVE)"
                    } else {
                        "SIGNED IN WITH GOOGLE (CLOUD SYNC ACTIVE)"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (user?.isAnonymous == true) {
                        "Guest account"
                    } else {
                        user?.displayName ?: "ERIK-Panchang Member"
                    },
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = user?.email ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Hindu Lunar Calendar Tradition", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LunarTradition.entries.forEach { trad ->
                        PillChip(
                            label = trad.shortLabel,
                            selected = uiState.tradition == trad,
                            onClick = { onSelectTradition(trad) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_tradition_${trad.name.lowercase()}")
                        )
                    }
                }
                Text(
                    text = "Purnimanta (North Indian) ends lunar months on Purnima; Amanta (South Indian) ends on Amavasya. All calculations use Lahiri Chitra Paksha Ayanamsha.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Appearance", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppThemeMode.entries.forEach { mode ->
                        PillChip(
                            label = mode.label,
                            selected = uiState.themeMode == mode,
                            onClick = { onSelectTheme(mode) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_theme_${mode.name.lowercase()}")
                        )
                    }
                }
            }

            Button(
                onClick = {
                    onDismiss()
                    onSignOut()
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Sign out", style = MaterialTheme.typography.titleSmall)
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
