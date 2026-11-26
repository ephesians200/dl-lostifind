package com.dl.lostifind.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.dl.lostifind.data.Post
import com.dl.lostifind.data.SCOPE_LABELS
import com.dl.lostifind.data.SCOPES
import com.dl.lostifind.ui.components.*
import com.dl.lostifind.ui.theme.*
import com.dl.lostifind.viewmodel.AppViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(vm: AppViewModel, onPostClick: (Post) -> Unit) {
    val posts by vm.posts.collectAsState()
    var query     by remember { mutableStateOf("") }
    // "lost" is the default view when the Browse page opens.
    var typeFilter by remember { mutableStateOf("lost") }
    var scopeFilter by remember { mutableStateOf("all") }

    val filtered = posts.filter { p ->
        (typeFilter == "all" || p.type == typeFilter) &&
        (scopeFilter == "all" || p.scope == scopeFilter) &&
        (query.isEmpty() || "${p.title} ${p.description} ${p.location} ${p.area}"
            .lowercase().contains(query.lowercase()))
    }

    val stats = mapOf(
        "total"    to posts.size,
        "lost"     to posts.count { it.type == "lost"  && it.status == "active" },
        "found"    to posts.count { it.type == "found" && it.status == "active" },
        "resolved" to posts.count { it.status == "resolved" }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(
                Green50, White, White
            )))
    ) {
        // Top bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(Green900, Green700)))
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Column {
                Text(
                    buildString {
                        append("Losti")
                        append("Find")
                    },
                    color = White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold
                )
                Text("Lost & Found · Everywhere", color = White.copy(.7f), fontSize = 11.sp)
            }
        }

        LazyColumn(
            modifier        = Modifier.fillMaxSize(),
            contentPadding  = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Lost / Found toggle — controls which items are shown below.
            // "Lost" is selected by default whenever the Browse page opens.
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Gray100)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("lost" to "⚠ Lost", "found" to "✓ Found").forEach { (id, label) ->
                        val selected = typeFilter == id
                        val bg  = if (selected) White else Color.Transparent
                        val col = when {
                            selected && id == "lost"  -> Coral600
                            selected && id == "found" -> Green700
                            else                       -> Gray500
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(bg)
                                .clickable { typeFilter = id }
                                .padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = col)
                        }
                    }
                }
            }

            // Stats row
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCard("Total",   "${stats["total"]}", Gray900,  Modifier.weight(1f))
                    StatCard("Lost",    "${stats["lost"]}",  Coral600, Modifier.weight(1f))
                    StatCard("Found",   "${stats["found"]}", Green700, Modifier.weight(1f))
                    StatCard("Reunited","${stats["resolved"]}",Amber700,Modifier.weight(1f))
                }
            }

            // Search bar
            item {
                OutlinedTextField(
                    value = query, onValueChange = { query = it },
                    placeholder = { Text("Search items, locations…", fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Filled.Search, null, tint = Gray300) },
                    trailingIcon = if (query.isNotEmpty()) ({
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Close, null, tint = Gray300)
                        }
                    }) else null,
                    modifier = Modifier.fillMaxWidth(),
                    shape    = RoundedCornerShape(12.dp),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor   = Green700,
                        unfocusedBorderColor = Gray300
                    )
                )
            }

            // Scope filter chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = scopeFilter == "all",
                            onClick  = { scopeFilter = "all" },
                            label    = { Text("All Locations", fontSize = 11.sp) },
                            leadingIcon = { Icon(Icons.Filled.Public, null, Modifier.size(14.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Green100,
                                selectedLabelColor     = Green900
                            )
                        )
                    }
                    items(SCOPES) { scope ->
                        FilterChip(
                            selected = scopeFilter == scope,
                            onClick  = { scopeFilter = scope },
                            label    = { Text(SCOPE_LABELS[scope] ?: scope, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Green100,
                                selectedLabelColor     = Green900
                            )
                        )
                    }
                }
            }

            // Section title
            item {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.LocalFireDepartment, null, tint = Coral600, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        if (typeFilter == "lost") "Recent Lost Reports" else "Recent Found Reports",
                        fontWeight = FontWeight.SemiBold, fontSize = 14.sp
                    )
                    Spacer(Modifier.weight(1f))
                    Text("${filtered.size} report${if (filtered.size != 1) "s" else ""}",
                        fontSize = 10.sp, color = Gray500)
                }
            }

            // Empty state
            if (filtered.isEmpty()) {
                item {
                    Column(
                        Modifier.fillMaxWidth().padding(vertical = 40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Filled.SearchOff, null, tint = Gray300, modifier = Modifier.size(48.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("No reports match your search.", color = Gray500, fontSize = 13.sp)
                    }
                }
            }

            // Post cards — 2 columns via staggered rows
            val rows = filtered.chunked(2)
            items(rows) { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { post ->
                        PostCard(post = post, modifier = Modifier.weight(1f)) { onPostClick(post) }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }

            item { Spacer(Modifier.height(80.dp)) }
        }
    }
}

@Composable
fun PostCard(post: Post, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val cs = getCatStyle(post.category)
    Card(
        onClick   = onClick,
        modifier  = modifier,
        shape     = RoundedCornerShape(14.dp),
        colors    = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            // Image / icon area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .background(cs.bg),
                contentAlignment = Alignment.Center
            ) {
                if (post.image != null) {
                    AsyncImage(
                        model  = com.dl.lostifind.data.ImageStorage.imageModel(post.image),
                        contentDescription = post.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(cs.emoji, fontSize = 36.sp)
                }
                // Type tag overlay
                Box(Modifier.align(Alignment.TopStart).padding(6.dp)) {
                    TypeTag(post.type)
                }
                if (post.status == "resolved") {
                    Box(
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Amber100)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text("RESOLVED", fontSize = 8.sp, fontWeight = FontWeight.ExtraBold, color = Amber700)
                    }
                }
            }

            // Body
            Column(Modifier.padding(10.dp)) {
                Text(
                    post.title,
                    fontSize   = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color      = Gray900,
                    maxLines   = 2,
                    lineHeight = 16.sp
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.LocationOn, null, tint = Gray300, modifier = Modifier.size(11.dp))
                    Spacer(Modifier.width(2.dp))
                    Text(
                        if (post.location.length > 22) post.location.take(22) + "…" else post.location,
                        fontSize = 10.sp, color = Gray500
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment     = Alignment.CenterVertically
                ) {
                    ScopeBadge(post.scope)
                    Text(timeAgo(post.date), fontSize = 9.sp, color = Gray300)
                }
                Spacer(Modifier.height(7.dp))
                HorizontalDivider(color = Gray100)
                Spacer(Modifier.height(7.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment     = Alignment.CenterVertically
                ) {
                    AvatarCircle(post.reporterInitials, size = 22, background = cs.bg, textColor = cs.col)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.ChatBubbleOutline, null, tint = Green700, modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("Chat", fontSize = 10.sp, color = Green700, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}
