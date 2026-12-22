package com.example.ui.components

import android.content.Context
import android.view.inputmethod.InputMethodManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PinDrop
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.maps.NominatimGeocodingClient
import com.example.data.maps.SavedPlaceItem
import com.example.data.maps.SavedPlacesStore
import com.example.localization.AppStrings
import com.example.model.CityRoute
import com.example.model.PakistanData
import com.example.model.PaymentMethod
import com.example.model.PeshawarData
import com.example.model.PeshawarLocation
import com.example.model.VehicleCategory
import com.example.ui.BookingDraft
import com.example.ui.theme.SafarAmber
import com.example.ui.theme.SafarEmerald
import com.example.ui.theme.SafarEmeraldVibrant
import com.example.ui.theme.SafarLime
import com.example.ui.theme.SafarLimeInk
import com.example.ui.theme.SafarRed
import kotlinx.coroutines.delay

/**
 * Sleek full-screen inDrive-style "Enter your route" modal:
 * - Large From (pre-filled, editable) and To (auto-focused + "Select on map" pin icon) inputs
 * - Suggested / Saved filter pills with Home, Work, and favorite Peshawar bookmarking
 * - Live OpenStreetMap (Nominatim) geocoding restricted to Peshawar & Khyber Pakhtunkhwa, Pakistan
 *   with instant local Peshawar landmark fallback and exact live km distance
 * - Smooth Offer Your Fare (PKR) bar with Saver / Fair / Fast presets + -20 / +20 stepper and big "Find a Driver" button
 */
@Composable
fun EnterRouteFullScreenModal(
    strings: AppStrings,
    draft: BookingDraft,
    initialFocusField: String = "TO", // "FROM" or "TO"
    initialDestinationChosen: Boolean = false,
    onDismiss: () -> Unit,
    onSetPickup: (PeshawarLocation) -> Unit,
    onSetDropoff: (PeshawarLocation) -> Unit,
    onSwapLocations: () -> Unit,
    onSetCityRoute: (CityRoute) -> Unit,
    onDestinationConfirmed: () -> Unit,
    onSelectOnMap: (String) -> Unit, // "FROM" or "TO"
    onAdjustFare: (Int) -> Unit,
    onSetFare: (Int) -> Unit,
    onSetPayment: (PaymentMethod) -> Unit,
    onRequestRide: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f

    var activeField by remember { mutableStateOf(initialFocusField) }
    var pickupFieldEdited by remember { mutableStateOf(false) }
    var fromText by remember {
        mutableStateOf(if (strings.isUrdu) draft.pickup.nameUr else draft.pickup.nameEn)
    }
    var toText by remember {
        mutableStateOf(
            if (initialDestinationChosen) {
                if (draft.isCityToCity) {
                    if (strings.isUrdu) draft.cityRoute.toUr else draft.cityRoute.toEn
                } else {
                    if (strings.isUrdu) draft.dropoff.nameUr else draft.dropoff.nameEn
                }
            } else {
                ""
            }
        )
    }
    var destinationChosen by remember { mutableStateOf(initialDestinationChosen) }
    var isDestinationConfirmed by remember { mutableStateOf(false) }
    var isTypingRoute by remember { mutableStateOf(true) }
    var selectedTab by remember { mutableStateOf("SUGGESTED") } // "SUGGESTED" | "SAVED"
    var savedPlaces by remember { mutableStateOf(SavedPlacesStore.load(context)) }
    var pendingTagTarget by remember { mutableStateOf<PeshawarLocation?>(null) }

    val activeCityLandmarks = remember(draft.activeCity) {
        PakistanData.landmarksForCity(draft.activeCity)
    }
    var searchResults by remember(draft.activeCity) { mutableStateOf(activeCityLandmarks) }
    var isSearchingOsm by remember { mutableStateOf(false) }
    var isShowingLiveOsm by remember { mutableStateOf(false) }

    LaunchedEffect(draft.pickup.id, strings.isUrdu) {
        if (!pickupFieldEdited) {
            fromText = if (strings.isUrdu) draft.pickup.nameUr else draft.pickup.nameEn
        }
    }

    val fromFocus = remember { FocusRequester() }
    val toFocus = remember { FocusRequester() }

    // Auto-focus requested input with soft keyboard ready & clean up keyboard on close
    LaunchedEffect(Unit) {
        if (!initialDestinationChosen) {
            delay(140L)
            runCatching {
                if (initialFocusField == "FROM") fromFocus.requestFocus()
                else toFocus.requestFocus()
            }
            keyboard?.show()
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            imm.hideSoftInputFromWindow(view.windowToken, 0)
        }
    }

    val activeQuery = if (activeField == "FROM") fromText else toText

    fun finishDestinationSelection() {
        destinationChosen = true
        isDestinationConfirmed = true
        isTypingRoute = false
        focusManager.clearFocus(force = true)
        keyboard?.hide()
        imm.hideSoftInputFromWindow(view.windowToken, 0)
        onDestinationConfirmed()
    }

    // Live debounced (500ms) OpenStreetMap (Nominatim) search across ALL of Pakistan (countrycodes=pk).
    // Cancelling this LaunchedEffect (on rapid typing, field/tab switch, or closing the modal) triggers OkHttp call.cancel().
    LaunchedEffect(activeQuery, activeField, selectedTab, draft.isCityToCity, draft.activeCity) {
        if (selectedTab != "SUGGESTED") {
            isSearchingOsm = false
            return@LaunchedEffect
        }
        val trimmed = activeQuery.trim()
        val isPreFilledPickup = activeField == "FROM" &&
            (trimmed.equals(draft.pickup.nameEn, ignoreCase = true) || trimmed == draft.pickup.nameUr)
        val isPreFilledDropoff = activeField == "TO" && destinationChosen &&
            (trimmed.equals(draft.dropoff.nameEn, ignoreCase = true) || trimmed == draft.dropoff.nameUr)

        if (trimmed.length < 2 || isPreFilledPickup || isPreFilledDropoff) {
            searchResults = activeCityLandmarks
            isShowingLiveOsm = false
            isSearchingOsm = false
            return@LaunchedEffect
        }

        // Instant zero-lag local landmark match while waiting for 600ms debounce
        searchResults = NominatimGeocodingClient.searchLocalLandmarks(trimmed, draft.activeCity)
        isSearchingOsm = true
        delay(600L)
        val res = NominatimGeocodingClient.searchPakistan(trimmed, biasCityName = draft.activeCity)
        searchResults = res.places
        isShowingLiveOsm = res.isLiveOsm
        isSearchingOsm = false
    }

    // Intercity route filter when user is in City-to-City mode
    val cityRoutesFiltered = remember(activeQuery, draft.isCityToCity) {
        if (!draft.isCityToCity) emptyList()
        else {
            val q = activeQuery.trim().lowercase()
            if (q.isEmpty()) PeshawarData.cityToCityRoutes
            else PeshawarData.cityToCityRoutes.filter { r ->
                r.fromEn.lowercase().contains(q) ||
                    r.toEn.lowercase().contains(q) ||
                    r.fromUr.contains(q) ||
                    r.toUr.contains(q) ||
                    r.region.lowercase().contains(q)
            }
        }
    }

    // Memoize distance calculations so scrolling stays smooth without recomputing Haversine per row
    val savedDistanceById = remember(draft.pickup.id, draft.pickup.lat, draft.pickup.lon, savedPlaces) {
        savedPlaces.associate { item ->
            val loc = item.location
            loc.id to if (loc.id == draft.pickup.id) 0.0 else PeshawarData.roadDistanceKm(
                draft.pickup.lat, draft.pickup.lon, loc.lat, loc.lon
            )
        }
    }
    val searchDistanceById = remember(draft.pickup.id, draft.pickup.lat, draft.pickup.lon, searchResults) {
        searchResults.associate { loc ->
            loc.id to if (loc.id == draft.pickup.id) 0.0 else PeshawarData.roadDistanceKm(
                draft.pickup.lat, draft.pickup.lon, loc.lat, loc.lon
            )
        }
    }

    // Allows riders in any remote village (e.g. District Kurram, Hangu, KPK, or across Pakistan)
    // to book using their exact village/mohallah name even if unlisted on OpenStreetMap.
    val customVillagePlace = remember(activeQuery, draft.activeCity, draft.pickup, draft.dropoff, activeField, destinationChosen, draft.isCityToCity, selectedTab, searchResults) {
        val q = activeQuery.trim()
        val hasOfflineMatch = q.isNotEmpty() &&
            NominatimGeocodingClient.searchLocalLandmarks(q, draft.activeCity).isNotEmpty()
        val isPreFilledPickup = activeField == "FROM" &&
            (q.equals(draft.pickup.nameEn, ignoreCase = true) || q == draft.pickup.nameUr)
        val isPreFilledDropoff = activeField == "TO" && destinationChosen &&
            (q.equals(draft.dropoff.nameEn, ignoreCase = true) || q == draft.dropoff.nameUr)
        if (q.length < 2 || hasOfflineMatch || isPreFilledPickup || isPreFilledDropoff || selectedTab != "SUGGESTED") {
            null
        } else {
            val matchedHub = PakistanData.findCityHubByName(q) ?: PakistanData.findCityHubByName(draft.activeCity)
            val baseLat = matchedHub?.lat ?: draft.pickup.lat
            val baseLon = matchedHub?.lon ?: draft.pickup.lon
            val slug = q.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').take(24).ifBlank { "village" }
            PeshawarLocation(
                id = "custom_$slug",
                nameEn = q,
                nameUr = q,
                mapX = 0.5f,
                mapY = 0.5f,
                landmarkEn = "Approximate offline pin near ${matchedHub?.nameEn ?: draft.activeCity}, ${matchedHub?.province ?: "Pakistan"}",
                landmarkUr = "${matchedHub?.nameUr ?: draft.activeCity} کے قریب عارضی آف لائن پن",
                lat = baseLat,
                lon = baseLon
            )
        }
    }

    val fareStep = if (draft.isCityToCity) 100 else 20
    val roundStep = if (draft.isCityToCity) 100 else 10
    val fairFare = draft.recommendedFarePkr
    val saverFare = (fairFare * 0.85).toInt().coerceAtLeast(if (draft.isCityToCity) 500 else 50)
    val fastFare = (((fairFare * 1.20).toInt() + roundStep / 2) / roundStep) * roundStep

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                ) {
                // 1. Header Row: "Enter your route" + Close (X) button at top right
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (strings.isUrdu) "اپنا راستہ درج کریں" else "Enter your route",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    IconButton(
                        onClick = {
                            imm.hideSoftInputFromWindow(view.windowToken, 0)
                            onDismiss()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("route_modal_close")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = if (strings.isUrdu) "بند کریں" else "Close",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // 2. Large From & To Input Boxes + Select on Map pin icon
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // FROM input box (pre-filled with current pickup, editable)
                            RouteInputBox(
                                value = fromText,
                                onValueChange = {
                                    pickupFieldEdited = true
                                    fromText = it
                                    activeField = "FROM"
                                },
                                placeholder = if (strings.isUrdu) "پک اپ (شہر، ضلع، گاؤں؟)" else "From (City, village, Kurram, Hangu...)",
                                dotColor = if (isDark) SafarLime else SafarEmeraldVibrant,
                                isFocused = activeField == "FROM",
                                isDark = isDark,
                                focusRequester = fromFocus,
                                enabled = isTypingRoute,
                                onEnableTyping = {
                                    isTypingRoute = true
                                    activeField = "FROM"
                                },
                                onFocused = {
                                    isTypingRoute = true
                                    activeField = "FROM"
                                },
                                onClear = {
                                    isTypingRoute = true
                                    pickupFieldEdited = true
                                    fromText = ""
                                    activeField = "FROM"
                                },
                                trailingAction = {
                                    IconButton(
                                        onClick = {
                                            pickupFieldEdited = true
                                            imm.hideSoftInputFromWindow(view.windowToken, 0)
                                            onSelectOnMap("FROM")
                                        },
                                        modifier = Modifier.testTag("select_pickup_on_map_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MyLocation,
                                            contentDescription = if (strings.isUrdu) "نقشے سے پک اپ چنیں" else "Select pickup on map",
                                            tint = if (isDark) SafarLime else SafarEmeraldVibrant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                },
                                testTag = "route_from_input"
                            )

                            // TO input box (auto-focused + "Select on map" pin icon on the right)
                            RouteInputBox(
                                value = toText,
                                onValueChange = {
                                    toText = it
                                    isDestinationConfirmed = false
                                    activeField = "TO"
                                },
                                placeholder = if (strings.isUrdu) "کہاں جانا ہے؟ (گاؤں یا شہر)" else "To (Any village, town or city in PK)",
                                dotColor = SafarRed,
                                isFocused = activeField == "TO",
                                isDark = isDark,
                                focusRequester = toFocus,
                                enabled = isTypingRoute,
                                onEnableTyping = {
                                    isTypingRoute = true
                                    activeField = "TO"
                                },
                                onFocused = {
                                    isTypingRoute = true
                                    activeField = "TO"
                                },
                                onClear = {
                                    isTypingRoute = true
                                    toText = ""
                                    destinationChosen = false
                                    isDestinationConfirmed = false
                                    activeField = "TO"
                                },
                                trailingAction = {
                                    IconButton(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            imm.hideSoftInputFromWindow(view.windowToken, 0)
                                            onSelectOnMap("TO")
                                        },
                                        modifier = Modifier.testTag("select_on_map_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PinDrop,
                                            contentDescription = if (strings.isUrdu) "نقشے پر منتخب کریں" else "Select on map",
                                            tint = SafarRed,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                },
                                testTag = "route_to_input"
                            )
                        }

                        // Compact Swap Button beside inputs
                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                pickupFieldEdited = true
                                val oldFrom = fromText
                                fromText = toText.ifBlank { if (strings.isUrdu) draft.dropoff.nameUr else draft.dropoff.nameEn }
                                toText = oldFrom
                                onSwapLocations()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .testTag("route_modal_swap_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapVert,
                                contentDescription = stringResource(R.string.cd_swap_locations),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    if (isSearchingOsm) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.5.dp)
                                .clip(RoundedCornerShape(50)),
                            color = if (isDark) SafarLime else SafarEmeraldVibrant,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }

                    if (isTypingRoute) {
                        // 3. Two Filter Pills: Suggested & Saved
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RouteFilterPill(
                                label = if (strings.isUrdu) "تجویز کردہ" else "Suggested",
                                selected = selectedTab == "SUGGESTED",
                                icon = Icons.Rounded.Search,
                                isDark = isDark,
                                onClick = { selectedTab = "SUGGESTED" },
                                modifier = Modifier.testTag("route_tab_suggested")
                            )
                            RouteFilterPill(
                                label = if (strings.isUrdu) {
                                    if (savedPlaces.isNotEmpty()) "محفوظ (${savedPlaces.size})" else "محفوظ"
                                } else {
                                    if (savedPlaces.isNotEmpty()) "Saved (${savedPlaces.size})" else "Saved"
                                },
                                selected = selectedTab == "SAVED",
                                icon = Icons.Rounded.Bookmark,
                                isDark = isDark,
                                onClick = { selectedTab = "SAVED" },
                                modifier = Modifier.testTag("route_tab_saved")
                            )
                            Spacer(Modifier.weight(1f))
                            if (isShowingLiveOsm && selectedTab == "SUGGESTED" && !draft.isCityToCity) {
                                Text(
                                    text = if (strings.isUrdu) "لائیو OSM" else "Live OSM",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) SafarLime else SafarEmeraldVibrant
                                )
                            }
                        }
                    }
                }

                // Inline Home/Work quick-tag bar right after bookmarking a place
                AnimatedVisibility(visible = isTypingRoute && pendingTagTarget != null) {
                    val target = pendingTagTarget
                    if (target != null) {
                        Surface(
                            color = if (isDark) SafarLime.copy(alpha = 0.14f) else SafarEmerald.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (strings.isUrdu) "محفوظ بطور:" else "Label as:",
                                    fontSize = 11.sp,
                
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                listOf(
                                    "HOME" to (if (strings.isUrdu) "گھر" else "Home"),
                                    "WORK" to (if (strings.isUrdu) "دفتر" else "Work"),
                                    "FAV" to (if (strings.isUrdu) "پسندیدہ" else "Favorite")
                                ).forEach { (tag, label) ->
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (isDark) Color(0xFF1F2D26) else Color.White,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .border(1.dp, if (isDark) SafarLime.copy(alpha = 0.4f) else SafarEmerald.copy(alpha = 0.25f), RoundedCornerShape(50))
                                            .clip(RoundedCornerShape(50))
                                            .clickable {
                                                savedPlaces = SavedPlacesStore.setTagForPlace(context, target, tag)
                                                pendingTagTarget = null
                                            }
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.weight(1f))
                                IconButton(onClick = { pendingTagTarget = null }) {
                                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }

                if (isTypingRoute) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }

                // 4. Vertical List: Suggested (Live OSM + Local Peshawar) OR Saved Bookmarks OR Intercity Routes
                if (isTypingRoute) LazyColumn(
                    modifier = Modifier.heightIn(max = 400.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    if (draft.isCityToCity && selectedTab == "SUGGESTED") {
                        if (activeQuery.trim().length >= 2) {
                            if (customVillagePlace != null) {
                                item(key = "custom_city_route_place") {
                                    PlaceSearchRow(
                                        title = if (strings.isUrdu) {
                                            "یہ جگہ استعمال کریں: ${customVillagePlace.nameUr}"
                                        } else {
                                            "Use: \"${customVillagePlace.nameEn}\""
                                        },
                                        subtitle = if (strings.isUrdu) customVillagePlace.landmarkUr else customVillagePlace.landmarkEn,
                                        distanceText = if (strings.isUrdu) "آف لائن" else "Offline",
                                        leadingIcon = Icons.Rounded.PinDrop,
                                        iconTint = if (isDark) SafarLime else SafarEmeraldVibrant,
                                        isSaved = false,
                                        showBookmark = false,
                                        onSelect = {
                                            if (activeField == "FROM") {
                                                pickupFieldEdited = true
                                                onSetPickup(customVillagePlace)
                                                fromText = customVillagePlace.nameEn
                                                activeField = "TO"
                                                runCatching { toFocus.requestFocus() }
                                            } else {
                                                onSetDropoff(customVillagePlace)
                                                toText = customVillagePlace.nameEn
                                                finishDestinationSelection()
                                            }
                                        },
                                        onToggleSave = {},
                                        testTag = "route_custom_city_place"
                                    )
                                }
                            }
                            itemsIndexed(searchResults, key = { index, loc -> "city_place_${loc.id}_$index" }) { index, loc ->
                                val km = searchDistanceById[loc.id] ?: 0.0
                                PlaceSearchRow(
                                    title = if (strings.isUrdu) loc.nameUr else loc.nameEn,
                                    subtitle = if (strings.isUrdu) loc.landmarkUr else loc.landmarkEn,
                                    distanceText = if (km <= 0.05) {
                                        if (strings.isUrdu) "پک اپ" else "Pickup"
                                    } else {
                                        if (strings.isUrdu) "$km کلومیٹر" else "$km km"
                                    },
                                    leadingIcon = Icons.Rounded.Place,
                                    iconTint = if (activeField == "FROM") (if (isDark) SafarLime else SafarEmeraldVibrant) else SafarRed,
                                    isSaved = SavedPlacesStore.isSaved(savedPlaces, loc.id),
                                    showBookmark = true,
                                    onSelect = {
                                        if (activeField == "FROM") {
                                            pickupFieldEdited = true
                                            onSetPickup(loc)
                                            fromText = if (strings.isUrdu) loc.nameUr else loc.nameEn
                                            activeField = "TO"
                                            runCatching { toFocus.requestFocus() }
                                        } else {
                                            onSetDropoff(loc)
                                            toText = if (strings.isUrdu) loc.nameUr else loc.nameEn
                                            finishDestinationSelection()
                                        }
                                    },
                                    onToggleSave = {
                                        savedPlaces = SavedPlacesStore.toggleBookmark(context, loc)
                                    },
                                    testTag = "city_route_place_${loc.id}"
                                )
                                if (index < searchResults.lastIndex) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                        modifier = Modifier.padding(start = 52.dp)
                                    )
                                }
                            }
                        }
                        itemsIndexed(cityRoutesFiltered, key = { _, r -> "modal_city_${r.id}" }) { idx, route ->
                            val est = VehicleCategory.CITY_TO_CITY.estimateFare(route.distanceKm)
                            PlaceSearchRow(
                                title = if (strings.isUrdu) "${route.fromUr} ← ${route.toUr}" else "${route.fromEn} → ${route.toEn}",
                                subtitle = if (strings.isUrdu) "${route.durationLabelUr} • ${strings.pkrPrefix} $est" else "${route.durationLabelEn} • ${strings.pkrPrefix} $est",
                                distanceText = if (strings.isUrdu) "${route.distanceKm.toInt()} کلومیٹر" else "${route.distanceKm.toInt()} km",
                                leadingIcon = Icons.Rounded.LocationCity,
                                iconTint = if (isDark) SafarLime else SafarEmeraldVibrant,
                                isSaved = false,
                                showBookmark = false,
                                onSelect = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSetCityRoute(route)
                                    fromText = if (strings.isUrdu) route.fromUr else route.fromEn
                                    toText = if (strings.isUrdu) route.toUr else route.toEn
                                    finishDestinationSelection()
                                },
                                onToggleSave = {},
                                testTag = "modal_city_row_${route.id}"
                            )
                            if (idx < cityRoutesFiltered.lastIndex) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                    modifier = Modifier.padding(start = 52.dp)
                                )
                            }
                        }
                    } else if (selectedTab == "SAVED") {
                        if (savedPlaces.isEmpty()) {
                            item {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 48.dp, horizontal = 24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.size(56.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.BookmarkBorder,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (strings.isUrdu) "کوئی محفوظ مقام نہیں" else "No saved places yet",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (strings.isUrdu) {
                                            "اپنے گھر، گاؤں یا پسندیدہ اسٹاپ کو محفوظ کرنے کے لیے کسی بھی جگہ کے ساتھ بُک مارک آئیکن دبائیں۔"
                                        } else {
                                            "Tap the bookmark icon next to any village, district, or city stop in Pakistan to save it."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            itemsIndexed(savedPlaces, key = { _, item -> "saved_${item.location.id}" }) { idx, item ->
                                val loc = item.location
                                val km = savedDistanceById[loc.id] ?: 0.0
                                val tagIcon = when (item.tag) {
                                    "HOME" -> Icons.Rounded.Home
                                    "WORK" -> Icons.Rounded.Work
                                    else -> Icons.Rounded.Bookmark
                                }
                                val tagPrefix = when (item.tag) {
                                    "HOME" -> if (strings.isUrdu) "گھر • " else "Home • "
                                    "WORK" -> if (strings.isUrdu) "دفتر • " else "Work • "
                                    else -> ""
                                }
                                PlaceSearchRow(
                                    title = if (strings.isUrdu) loc.nameUr else loc.nameEn,
                                    subtitle = tagPrefix + (if (strings.isUrdu) loc.landmarkUr else loc.landmarkEn),
                                    distanceText = if (km <= 0.05) {
                                        if (strings.isUrdu) "پک اپ" else "Pickup"
                                    } else {
                                        if (strings.isUrdu) "$km کلومیٹر" else "$km km"
                                    },
                                    leadingIcon = tagIcon,
                                    iconTint = if (isDark) SafarLime else SafarEmeraldVibrant,
                                    isSaved = true,
                                    showBookmark = true,
                                    onSelect = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (activeField == "FROM") {
                                            pickupFieldEdited = true
                                            onSetPickup(loc)
                                            fromText = if (strings.isUrdu) loc.nameUr else loc.nameEn
                                            activeField = "TO"
                                        } else {
                                            onSetDropoff(loc)
                                            toText = if (strings.isUrdu) loc.nameUr else loc.nameEn
                                            finishDestinationSelection()
                                        }
                                    },
                                    onToggleSave = {
                                        savedPlaces = SavedPlacesStore.toggleBookmark(context, loc)
                                    },
                                    testTag = "saved_place_${loc.id}"
                                )
                                if (idx < savedPlaces.lastIndex) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                        modifier = Modifier.padding(start = 52.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        if (customVillagePlace != null) {
                            item(key = "custom_village_entry") {
                                PlaceSearchRow(
                                    title = if (strings.isUrdu) {
                                        "یہ گاؤں / جگہ منتخب کریں: ${customVillagePlace.nameUr}"
                                    } else {
                                        "Use: \"${customVillagePlace.nameEn}\""
                                    },
                                    subtitle = if (strings.isUrdu) customVillagePlace.landmarkUr else customVillagePlace.landmarkEn,
                                    distanceText = if (strings.isUrdu) "کسٹم" else "Custom",
                                    leadingIcon = Icons.Rounded.PinDrop,
                                    iconTint = if (isDark) SafarLime else SafarEmeraldVibrant,
                                    isSaved = SavedPlacesStore.isSaved(savedPlaces, customVillagePlace.id),
                                    showBookmark = true,
                                    onSelect = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (activeField == "FROM") {
                                            pickupFieldEdited = true
                                            onSetPickup(customVillagePlace)
                                            fromText = customVillagePlace.nameEn
                                            if (!destinationChosen) {
                                                activeField = "TO"
                                                runCatching { toFocus.requestFocus() }
                                            }
                                        } else {
                                            onSetDropoff(customVillagePlace)
                                            toText = customVillagePlace.nameEn
                                            finishDestinationSelection()
                                        }
                                    },
                                    onToggleSave = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val wasSaved = SavedPlacesStore.isSaved(savedPlaces, customVillagePlace.id)
                                        savedPlaces = SavedPlacesStore.toggleBookmark(context, customVillagePlace)
                                        pendingTagTarget = if (!wasSaved) customVillagePlace else null
                                    },
                                    testTag = "route_custom_village_option"
                                )
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                                    modifier = Modifier.padding(start = 52.dp)
                                )
                            }
                        }
                        if (searchResults.isEmpty()) {
                            item {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 36.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Place,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                        modifier = Modifier.size(34.dp)
                                    )
                                    Text(
                                        text = if (strings.isUrdu) {
                                            "اوپر اپنا گاؤں / علاقہ منتخب کریں یا نقشے سے پن لگائیں"
                                        } else {
                                            "Tap your custom village above or use \"Select on map\""
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            itemsIndexed(searchResults, key = { idx, loc -> "res_${loc.id}_$idx" }) { idx, loc ->
                                val isSaved = SavedPlacesStore.isSaved(savedPlaces, loc.id)
                                val km = searchDistanceById[loc.id] ?: 0.0
                                PlaceSearchRow(
                                    title = if (strings.isUrdu) loc.nameUr else loc.nameEn,
                                    subtitle = if (strings.isUrdu) loc.landmarkUr else loc.landmarkEn,
                                    distanceText = if (km <= 0.05) {
                                        if (strings.isUrdu) "پک اپ" else "Pickup"
                                    } else {
                                        if (strings.isUrdu) "$km کلومیٹر" else "$km km"
                                    },
                                    leadingIcon = if (idx < 3 && activeQuery.isBlank()) Icons.Rounded.Schedule else Icons.Rounded.Place,
                                    iconTint = if (activeField == "FROM") (if (isDark) SafarLime else SafarEmeraldVibrant) else SafarRed,
                                    isSaved = isSaved,
                                    showBookmark = true,
                                    onSelect = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (activeField == "FROM") {
                                            pickupFieldEdited = true
                                            onSetPickup(loc)
                                            fromText = if (strings.isUrdu) loc.nameUr else loc.nameEn
                                            if (!destinationChosen) {
                                                activeField = "TO"
                                                runCatching { toFocus.requestFocus() }
                                            }
                                        } else {
                                            onSetDropoff(loc)
                                            toText = if (strings.isUrdu) loc.nameUr else loc.nameEn
                                            finishDestinationSelection()
                                        }
                                    },
                                    onToggleSave = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val wasSaved = SavedPlacesStore.isSaved(savedPlaces, loc.id)
                                        savedPlaces = SavedPlacesStore.toggleBookmark(context, loc)
                                        pendingTagTarget = if (!wasSaved) loc else null
                                    },
                                    testTag = "route_result_${loc.id}"
                                )
                                if (idx < searchResults.lastIndex) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                        modifier = Modifier.padding(start = 52.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                }

                // 5. Pinned Offer Your Fare bar (Saver / Fair / Fast + -20 / +20) and Find a Driver button
                AnimatedVisibility(
                    visible = isDestinationConfirmed,
                    enter = slideInFromBottom() + fadeIn(tween(200)) + expandVertically(),
                    exit = fadeOut(tween(150)) + shrinkVertically()
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp,
                        shadowElevation = 14.dp,
                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 0.75.dp,
                                color = MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                            )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Summary strip: Vehicle • Distance • Payment Method cycler
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DirectionsCar,
                                        contentDescription = null,
                                        tint = if (isDark) SafarLime else SafarEmeraldVibrant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "${if (strings.isUrdu) draft.selectedCategory.nameUr else draft.selectedCategory.nameEn} • ${draft.distanceKm} ${strings.kmUnit}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(50))
                                        .clickable {
                                            val all = PaymentMethod.entries
                                            val next = all[(all.indexOf(draft.paymentMethod) + 1) % all.size]
                                            onSetPayment(next)
                                        }
                                        .testTag("modal_payment_cycle")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Text(
                                            text = if (strings.isUrdu) draft.paymentMethod.labelUr else draft.paymentMethod.labelEn,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            // Saver / Fair / Fast Fare Preset Pills
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FareTierChip(
                                    label = if (strings.isUrdu) "کم کرایہ" else "Saver",
                                    amount = saverFare,
                                    selected = draft.offeredFarePkr == saverFare,
                                    accent = SafarAmber,
                                    onClick = { onSetFare(saverFare) },
                                    testTag = "fare_preset_saver"
                                )
                                FareTierChip(
                                    label = if (strings.isUrdu) "مناسب" else "Fair",
                                    amount = fairFare,
                                    selected = draft.offeredFarePkr == fairFare,
                                    accent = SafarEmeraldVibrant,
                                    onClick = { onSetFare(fairFare) },
                                    testTag = "fare_preset_fair"
                                )
                                FareTierChip(
                                    label = if (strings.isUrdu) "تیز ڈرائیور" else "Fast",
                                    amount = fastFare,
                                    selected = draft.offeredFarePkr == fastFare,
                                    accent = SafarLime,
                                    onClick = { onSetFare(fastFare) },
                                    testTag = "fare_preset_fast"
                                )
                            }

                            // Big -20 / PKR XXX / +20 Fare Stepper
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onAdjustFare(-fareStep)
                                        }
                                        .testTag("fare_decrease_button")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "-$fareStep",
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 15.sp,
                                            color = SafarRed
                                        )
                                    }
                                }

                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = if (strings.isUrdu) "آپ کا کرایہ" else "Offer your fare",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${strings.pkrPrefix} ${draft.finalOfferPkr}",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onAdjustFare(fareStep)
                                        }
                                        .testTag("fare_increase_button")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "+$fareStep",
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 15.sp,
                                            color = SafarEmeraldVibrant
                                        )
                                    }
                                }
                            }

                            // Big Lime "Find a Driver" Button
                            Button(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    imm.hideSoftInputFromWindow(view.windowToken, 0)
                                    onRequestRide()
                                    onDismiss()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("request_ride_button"),
                                enabled = destinationChosen,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SafarLime,
                                    contentColor = SafarLimeInk,
                                    disabledContainerColor = SafarLime,
                                    disabledContentColor = SafarLimeInk
                                )
                            ) {
                                Text(
                                    text = if (strings.isUrdu) "ڈرائیور تلاش کریں • Rs ${draft.finalOfferPkr}" else "Find a Driver • PKR ${draft.finalOfferPkr}",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun slideInFromBottom() = androidx.compose.animation.slideInVertically(
    initialOffsetY = { it / 2 }
)

@Composable
private fun RouteInputBox(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    dotColor: Color,
    isFocused: Boolean,
    isDark: Boolean,
    focusRequester: FocusRequester,
    enabled: Boolean,
    onEnableTyping: () -> Unit,
    onFocused: () -> Unit,
    onClear: () -> Unit,
    trailingAction: @Composable () -> Unit,
    testTag: String
) {
    val activeBorder = if (isDark) SafarLime else SafarEmeraldVibrant
    var wasEnabled by remember { mutableStateOf(enabled) }
    LaunchedEffect(enabled, isFocused) {
        if (enabled && isFocused && !wasEnabled) {
            focusRequester.requestFocus()
        }
        wasEnabled = enabled
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isDark) Color(0xFF1A2420) else Color(0xFFF3F6F4),
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .border(
                width = if (isFocused) 2.dp else 1.dp,
                color = if (isFocused) activeBorder else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(16.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 14.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clickable(enabled = !enabled, onClick = onEnableTyping),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    enabled = enabled,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    cursorBrush = SolidColor(activeBorder),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {}),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .onFocusChanged { if (it.isFocused) onFocused() }
                        .testTag(testTag)
                )
            }
            if (value.isNotEmpty()) {
                IconButton(onClick = onClear) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
            trailingAction()
        }
    }
}

@Composable
private fun RouteFilterPill(
    label: String,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) {
            if (isDark) SafarLime else SafarEmerald
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) (if (isDark) SafarLimeInk else SafarLime) else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (selected) (if (isDark) SafarLimeInk else Color.White) else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun PlaceSearchRow(
    title: String,
    subtitle: String,
    distanceText: String,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    isSaved: Boolean,
    showBookmark: Boolean,
    onSelect: () -> Unit,
    onToggleSave: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onSelect)
            .padding(vertical = 8.dp, horizontal = 2.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = distanceText,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        if (showBookmark) {
            IconButton(
                onClick = onToggleSave,
                modifier = Modifier.testTag("bookmark_$testTag")
            ) {
                Icon(
                    imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = if (isSaved) "Remove bookmark" else "Save place",
                    tint = if (isSaved) SafarAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun FareTierChip(
    label: String,
    amount: Int,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) accent else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            )
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Rs $amount",
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
