package com.dl.lostifind.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.dl.lostifind.data.Post
import com.dl.lostifind.ui.components.*
import com.dl.lostifind.ui.theme.*
import com.dl.lostifind.viewmodel.AppViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    vm: AppViewModel,
    onBack: () -> Unit,
    onRequireLogin: () -> Unit = {},
    onEditPost: (Post) -> Unit = {}
) {
    val post        by vm.selectedPost.collectAsState()
    val messages    by vm.messages.collectAsState()
    val aiMatches   by vm.aiMatches.collectAsState()
    val aiLoading   by vm.aiLoading.collectAsState()
    val aiSummary   by vm.aiSummary.collectAsState()
    val currentUser by vm.currentUser.collectAsState()
    var chatInput   by remember { mutableStateOf("") }
    val focus       = LocalFocusManager.current
    val listState   = rememberLazyListState()

    // Sign-in tooltips for signed-out users trying members-only actions.
    var showChatTip    by remember { mutableStateOf(false) }
    var showResolveTip by remember { mutableStateOf(false) }
    var showAiTip       by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val p = post ?: return
    val isOwner = currentUser != null && currentUser?.id == p.reporterId

    fun sendChatMessage() {
        if (chatInput.isBlank()) return
        if (currentUser == null) {
            // Browsing and viewing details doesn't require an account, but
            // messaging another user to claim/verify an item does — show a
            // tooltip instead of performing the action.
            showChatTip = true
            return
        }
        vm.sendMessage(p.id, chatInput)
        chatInput = ""
        focus.clearFocus()
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
    }

    val cs = getCatStyle(p.category)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(p.title, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1)
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, null)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Green900,
                    titleContentColor = White,
                    navigationIconContentColor = White
                )
            )
        }
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Image / icon hero
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().height(200.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(cs.bg),
                    contentAlignment = Alignment.Center
                ) {
                    if (p.image != null) {
                        AsyncImage(
                            model = p.image, contentDescription = p.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(cs.emoji, fontSize = 64.sp)
                    }
                    Row(
                        Modifier.align(Alignment.BottomEnd).padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        TypeTag(p.type)
                        ScopeBadge(p.scope)
                    }
                }
            }

            // Title and meta
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = White),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(p.title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Gray900)
                        Spacer(Modifier.height(10.dp))
                        listOf(
                            Icons.Filled.LocationOn    to p.location,
                            Icons.Filled.Public        to (p.area.ifBlank { "Ghana" }),
                            Icons.Filled.CalendarToday to SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(p.date)),
                            Icons.Filled.Person        to p.reporterName,
                            Icons.Filled.RemoveRedEye  to "${p.views} views"
                        ).forEach { (icon, text) ->
                            Row(
                                Modifier.padding(vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(icon, null, tint = Gray300, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(7.dp))
                                Text(text, fontSize = 12.sp, color = Gray700)
                            }
                        }
                    }
                }
            }

            // Description
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = White),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Description", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = Gray500)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            p.description.ifBlank { "No description provided." },
                            fontSize = 14.sp, color = Gray700, lineHeight = 21.sp
                        )
                    }
                }
            }

            // Resolve button — only the report's owner (or an administrator, via
            // the separate Admin Dashboard) can mark it resolved. Signed-out
            // users see a sign-in tooltip instead of resolving.
            if (p.status == "active") {
                if (currentUser == null) {
                    item {
                        LoginTooltipAnchor(show = showResolveTip, onDismiss = { showResolveTip = false }) {
                            OutlinedButton(
                                onClick = { showResolveTip = true },
                                modifier = Modifier.fillMaxWidth(),
                                shape    = RoundedCornerShape(12.dp),
                                border   = BorderStroke(1.dp, Green700)
                            ) {
                                Icon(Icons.Filled.CheckCircleOutline, null, tint = Green700)
                                Spacer(Modifier.width(6.dp))
                                Text("Mark as Resolved", color = Green700, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                } else if (isOwner) {
                    item {
                        OutlinedButton(
                            onClick = { vm.resolvePost(p.id) },
                            modifier = Modifier.fillMaxWidth(),
                            shape    = RoundedCornerShape(12.dp),
                            border   = BorderStroke(1.dp, Green700)
                        ) {
                            Icon(Icons.Filled.CheckCircleOutline, null, tint = Green700)
                            Spacer(Modifier.width(6.dp))
                            Text("Mark as Resolved", color = Green700, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                // Logged-in users who are not the owner see no resolve control at all.
            } else {
                item {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(Green100).padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.CheckCircle, null, tint = Green700)
                        Spacer(Modifier.width(8.dp))
                        Text("This report has been resolved", color = Green700, fontWeight = FontWeight.Medium)
                    }
                }
            }

            // Edit / Delete — owner only.
            if (isOwner) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { vm.startEdit(p); onEditPost(p) },
                            modifier = Modifier.weight(1f),
                            shape    = RoundedCornerShape(12.dp),
                            border   = BorderStroke(1.dp, Gray300)
                        ) {
                            Icon(Icons.Filled.Edit, null, tint = Gray700, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Edit", color = Gray700, fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.weight(1f),
                            shape    = RoundedCornerShape(12.dp),
                            border   = BorderStroke(1.dp, Coral600)
                        ) {
                            Icon(Icons.Filled.DeleteOutline, null, tint = Coral600, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Delete", color = Coral600, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // AI Match Finder
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = White),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.AutoAwesome, null, tint = Amber700)
                            Spacer(Modifier.width(6.dp))
                            Text("AI Match Finder", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Scan all ${if (p.type == "lost") "found" else "lost"} reports using AI to find potential matches.",
                            fontSize = 12.sp, color = Gray500, lineHeight = 18.sp
                        )
                        Spacer(Modifier.height(10.dp))
                        LoginTooltipAnchor(show = showAiTip, onDismiss = { showAiTip = false }) {
                            Button(
                                onClick = {
                                    if (currentUser == null) {
                                        showAiTip = true
                                    } else {
                                        vm.findMatches(p)
                                    }
                                },
                                enabled = !aiLoading,
                                shape   = RoundedCornerShape(10.dp),
                                colors  = ButtonDefaults.buttonColors(
                                    containerColor        = Amber700,
                                    disabledContainerColor = Gray300
                                )
                            ) {
                                if (aiLoading) {
                                    CircularProgressIndicator(color = White, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Filled.Search, null, modifier = Modifier.size(16.dp))
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(if (aiLoading) "Searching…" else "Find Potential Matches",
                                    fontWeight = FontWeight.SemiBold)
                            }
                        }

                        if (aiSummary.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Text(aiSummary, fontSize = 12.sp, color = Gray500, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
                            Spacer(Modifier.height(6.dp))
                            if (aiMatches.isEmpty()) {
                                Text("No strong matches found in current reports.", fontSize = 12.sp, color = Gray300)
                            } else {
                                aiMatches.forEach { match ->
                                    Spacer(Modifier.height(8.dp))
                                    val confColor = if (match.confidence >= 70) Green700 else Amber700
                                    val confBg    = if (match.confidence >= 70) Green100 else Amber100
                                    Row(
                                        Modifier.fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Green50)
                                            .border(1.dp, Gray100, RoundedCornerShape(10.dp))
                                            .padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(match.post.title, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                            Spacer(Modifier.height(3.dp))
                                            Text(match.reason, fontSize = 11.sp, color = Gray500)
                                            Spacer(Modifier.height(4.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                                TypeTag(match.post.type)
                                                ScopeBadge(match.post.scope)
                                            }
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Box(
                                            Modifier.clip(RoundedCornerShape(20.dp)).background(confBg)
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text("${match.confidence}%", fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold, color = confColor)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // In-app Chat
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = White),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Chat, null, tint = Green700)
                            Spacer(Modifier.width(6.dp))
                            Text("Chat with ${p.reporterName}", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                        Spacer(Modifier.height(10.dp))

                        if (messages.isEmpty()) {
                            Box(
                                Modifier.fillMaxWidth().padding(vertical = 20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Filled.ChatBubbleOutline, null, tint = Gray300, modifier = Modifier.size(36.dp))
                                    Spacer(Modifier.height(6.dp))
                                    Text("Send a message to verify or claim this item.", color = Gray300, fontSize = 12.sp)
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                messages.forEach { msg ->
                                    val tf = SimpleDateFormat("hh:mm a", Locale.getDefault())
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = if (msg.mine) Arrangement.End else Arrangement.Start
                                    ) {
                                        Column(horizontalAlignment = if (msg.mine) Alignment.End else Alignment.Start) {
                                            Box(
                                                Modifier.clip(
                                                    RoundedCornerShape(
                                                        topStart = 12.dp, topEnd = 12.dp,
                                                        bottomEnd = if (msg.mine) 0.dp else 12.dp,
                                                        bottomStart = if (msg.mine) 12.dp else 0.dp
                                                    )
                                                ).background(if (msg.mine) Green700 else Gray100)
                                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                                    .widthIn(max = 240.dp)
                                            ) {
                                                Text(
                                                    msg.content,
                                                    color = if (msg.mine) White else Gray900,
                                                    fontSize = 13.sp, lineHeight = 19.sp
                                                )
                                            }
                                            Spacer(Modifier.height(2.dp))
                                            Text(tf.format(Date(msg.time)), fontSize = 9.sp, color = Gray300)
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(color = Gray100)
                        Spacer(Modifier.height(10.dp))

                        // Chat input
                        LoginTooltipAnchor(show = showChatTip, onDismiss = { showChatTip = false }) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = chatInput,
                                    onValueChange = {
                                        if (currentUser == null) showChatTip = true else chatInput = it
                                    },
                                    placeholder = { Text("Type a message…", fontSize = 13.sp) },
                                    modifier = Modifier.weight(1f),
                                    shape    = RoundedCornerShape(24.dp),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                    keyboardActions = KeyboardActions(onSend = { sendChatMessage() }),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = Green700, unfocusedBorderColor = Gray300
                                    )
                                )
                                FloatingActionButton(
                                    onClick = { sendChatMessage() },
                                    containerColor = Green700,
                                    modifier = Modifier.size(46.dp)
                                ) {
                                    Icon(Icons.Filled.Send, null, tint = White, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(80.dp)) }
        }
    }

    // Delete confirmation — owner only, irreversible.
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            icon  = { Icon(Icons.Filled.DeleteOutline, null, tint = Coral600) },
            title = { Text("Remove this report?") },
            text  = {
                Text(
                    "\u201C${p.title}\u201D will be permanently removed, along with its photo and chat history. This can't be undone.",
                    fontSize = 13.sp, color = Gray700
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    vm.deletePost(p.id)
                    onBack()
                }) {
                    Text("Remove", color = Coral600, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = Gray500)
                }
            }
        )
    }
}
