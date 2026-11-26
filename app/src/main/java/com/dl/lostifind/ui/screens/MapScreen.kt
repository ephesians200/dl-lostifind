package com.dl.lostifind.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.dl.lostifind.data.Post
import com.dl.lostifind.data.SCOPE_LABELS
import com.dl.lostifind.data.SCOPES
import com.dl.lostifind.ui.components.*
import com.dl.lostifind.ui.theme.*
import com.dl.lostifind.viewmodel.AppViewModel
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

// Default view — centered on Accra, Ghana, roughly matching this app's seed data.
private val DEFAULT_CENTER = GeoPoint(5.6037, -0.1870)
private const val DEFAULT_ZOOM = 12.0

@Composable
private fun rememberMapViewWithLifecycle(): MapView {
    val context = LocalContext.current
    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            controller.setZoom(DEFAULT_ZOOM)
            controller.setCenter(DEFAULT_CENTER)
            // osmdroid's MapView doesn't always play nicely with Compose's own
            // hardware-accelerated layers — sharing a GPU surface between the two
            // can leave the rest of the screen (e.g. Browse, after leaving Map)
            // rendering blank/white. Software rendering avoids that conflict.
            setLayerType(android.view.View.LAYER_TYPE_SOFTWARE, null)
        }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        // Pause/resume tile loading in step with the Activity (app backgrounded
        // while the Map tab is open) — separate from composition-leaving cleanup,
        // which is handled by AndroidView's onRelease below.
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE  -> mapView.onPause()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    return mapView
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(vm: AppViewModel, onOpenPost: (Post) -> Unit = {}) {
    val posts   by vm.posts.collectAsState()
    var scope   by remember { mutableStateOf("all") }
    var selPost by remember { mutableStateOf<Post?>(null) }

    val filteredPosts = posts.filter { scope == "all" || it.scope == scope }
    // Only posts we managed to geocode get a pin — the rest still show in the list below.
    val pinnedPosts = filteredPosts.filter { it.latitude != null && it.longitude != null }

    val stats = listOf(
        "Total Pinned"    to "${pinnedPosts.size} of ${filteredPosts.size}",
        "Lost"            to "${filteredPosts.count { it.type == "lost" }}",
        "Found"           to "${filteredPosts.count { it.type == "found" }}"
    )

    val mapView = rememberMapViewWithLifecycle()

    // Re-fit the map whenever the pinned set changes (scope filter, new report, etc.)
    LaunchedEffect(pinnedPosts.map { it.id }) {
        val points = pinnedPosts.mapNotNull { p ->
            val lat = p.latitude; val lon = p.longitude
            if (lat != null && lon != null) GeoPoint(lat, lon) else null
        }
        mapView.post {
            try {
                when {
                    points.isEmpty() -> {
                        mapView.controller.setCenter(DEFAULT_CENTER)
                        mapView.controller.setZoom(DEFAULT_ZOOM)
                    }
                    points.size == 1 -> {
                        mapView.controller.setCenter(points.first())
                        mapView.controller.setZoom(15.0)
                    }
                    else -> {
                        mapView.zoomToBoundingBox(BoundingBox.fromGeoPoints(points), true, 80)
                    }
                }
            } catch (e: Exception) {
                // Map not laid out yet on first composition — safe to ignore.
            }
        }
    }

    LazyColumn(
        modifier        = Modifier.fillMaxSize().background(Color(0xFFF5FAF7)),
        contentPadding  = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Box(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.horizontalGradient(listOf(Green900, Green700)))
                    .padding(16.dp)
            ) {
                Column {
                    Text("Map View", color = White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("See where items were lost and found", color = White.copy(.7f), fontSize = 11.sp)
                }
            }
        }

        // Scope filter chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(
                        selected = scope == "all",
                        onClick  = { scope = "all"; selPost = null },
                        label    = { Text("All", fontSize = 11.sp) },
                        leadingIcon = { Icon(Icons.Filled.Public, null, Modifier.size(14.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Green100,
                            selectedLabelColor     = Green900
                        )
                    )
                }
                items(SCOPES) { s ->
                    FilterChip(
                        selected = scope == s,
                        onClick  = { scope = s; selPost = null },
                        label    = { Text(SCOPE_LABELS[s] ?: s, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Green100,
                            selectedLabelColor     = Green900
                        )
                    )
                }
            }
        }

        // Real OpenStreetMap view
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, Gray100, RoundedCornerShape(16.dp))
            ) {
                AndroidView(
                    factory  = { mapView },
                    modifier = Modifier.fillMaxSize(),
                    update   = { map ->
                        map.overlays.clear()
                        pinnedPosts.forEach { post ->
                            val lat = post.latitude ?: return@forEach
                            val lon = post.longitude ?: return@forEach
                            val marker = Marker(map)
                            marker.position = GeoPoint(lat, lon)
                            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                            marker.title   = post.title
                            marker.snippet = post.location
                            marker.setOnMarkerClickListener { _, _ ->
                                selPost = post
                                true
                            }
                            map.overlays.add(marker)
                        }
                        map.invalidate()
                    },
                    onRelease = { map ->
                        // Runs exactly when this AndroidView leaves composition
                        // (e.g. navigating back to Browse) — pause tile loading
                        // and drop overlays/markers, but don't tear down osmdroid's
                        // shared static resources (that's what onDetach() is for,
                        // and calling it here is what caused the blank-screen bug).
                        map.overlays.clear()
                        map.onPause()
                    }
                )

                // Legend
                Row(
                    Modifier.align(Alignment.BottomEnd).padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        Modifier.clip(RoundedCornerShape(20.dp)).background(Coral100)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(Coral600))
                        Spacer(Modifier.width(4.dp))
                        Text("Lost", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Coral600)
                    }
                    Row(
                        Modifier.clip(RoundedCornerShape(20.dp)).background(Green100)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(Green700))
                        Spacer(Modifier.width(4.dp))
                        Text("Found", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Green700)
                    }
                }

                // Pin count
                Box(
                    Modifier.align(Alignment.TopStart).padding(10.dp)
                        .clip(RoundedCornerShape(20.dp)).background(White.copy(.9f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("${pinnedPosts.size} pin${if (pinnedPosts.size != 1) "s" else ""} shown",
                        fontSize = 11.sp, color = Gray700)
                }

                // Map data attribution — required when using OpenStreetMap tiles
                Box(
                    Modifier.align(Alignment.BottomStart).padding(6.dp)
                        .clip(RoundedCornerShape(6.dp)).background(White.copy(.85f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text("© OpenStreetMap contributors", fontSize = 8.sp, color = Gray500)
                }
            }
        }

        // Selected pin tooltip
        selPost?.let { post ->
            item {
                val cs = getCatStyle(post.category)
                Row(
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (post.type == "lost") Coral100 else Green100)
                        .border(1.dp, if (post.type == "lost") Coral600 else Green700, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(cs.bg),
                        contentAlignment = Alignment.Center
                    ) {
                        if (post.image != null) {
                            coil.compose.AsyncImage(
                                model = com.dl.lostifind.data.ImageStorage.imageModel(post.image),
                                contentDescription = post.title,
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(cs.emoji, fontSize = 20.sp)
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(post.title, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1)
                        Text(post.location, fontSize = 10.sp, color = Gray500, maxLines = 1)
                        Spacer(Modifier.height(3.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            TypeTag(post.type)
                            ScopeBadge(post.scope)
                        }
                    }
                    TextButton(onClick = { onOpenPost(post) }) {
                        Text("View", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = { selPost = null }) {
                        Icon(Icons.Filled.Close, null, tint = Gray500)
                    }
                }
            }
        }

        // Stats
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                stats.forEach { (label, value) ->
                    Card(
                        modifier  = Modifier.weight(1f),
                        shape     = RoundedCornerShape(12.dp),
                        colors    = CardDefaults.cardColors(containerColor = White),
                        elevation = CardDefaults.cardElevation(1.dp)
                    ) {
                        Column(Modifier.padding(10.dp)) {
                            Text(label, fontSize = 9.sp, color = Gray500)
                            Spacer(Modifier.height(3.dp))
                            Text(value, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Gray900)
                        }
                    }
                }
            }
        }

        // Real posts list below map
        item {
            Text("All Reported Locations", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = Gray900)
        }
        items(filteredPosts.take(6)) { post ->
            val cs = getCatStyle(post.category)
            Row(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(White)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(cs.bg),
                    contentAlignment = Alignment.Center
                ) {
                    if (post.image != null) {
                        coil.compose.AsyncImage(
                            model = com.dl.lostifind.data.ImageStorage.imageModel(post.image),
                            contentDescription = post.title,
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(cs.emoji, fontSize = 20.sp)
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(post.title, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (post.latitude != null) Icons.Filled.LocationOn else Icons.Filled.LocationOff,
                            null, tint = Gray300, modifier = Modifier.size(11.dp)
                        )
                        Text(post.location, fontSize = 10.sp, color = Gray500, maxLines = 1)
                    }
                }
                Spacer(Modifier.width(6.dp))
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    TypeTag(post.type)
                    ScopeBadge(post.scope)
                }
            }
        }

        item { Spacer(Modifier.height(80.dp)) }
    }
}
