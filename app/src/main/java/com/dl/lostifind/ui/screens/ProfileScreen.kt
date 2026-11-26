package com.dl.lostifind.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.dl.lostifind.ui.components.*
import com.dl.lostifind.ui.theme.*
import com.dl.lostifind.viewmodel.AppViewModel
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ProfileScreen(
    vm: AppViewModel,
    onNavigateToFeed: () -> Unit,
    onPostClick: (com.dl.lostifind.data.Post) -> Unit = {}
) {
    val currentUser by vm.currentUser.collectAsState()
    val allPosts    by vm.posts.collectAsState()

    val user = currentUser ?: return
    val myPosts = allPosts.filter { it.reporterId == user.id }

    var tab     by remember { mutableStateOf("posts") }   // "posts" | "password"
    var oldPw   by remember { mutableStateOf("") }
    var newPw   by remember { mutableStateOf("") }
    var confPw  by remember { mutableStateOf("") }
    var showOld by remember { mutableStateOf(false) }
    var showNew by remember { mutableStateOf(false) }
    var showCon by remember { mutableStateOf(false) }
    var pwErr   by remember { mutableStateOf("") }

    LazyColumn(
        modifier        = Modifier.fillMaxSize().background(android.graphics.Color.parseColor("#F5FAF7").let {
            androidx.compose.ui.graphics.Color(it)
        }.let { androidx.compose.ui.graphics.Color(0xFFF5FAF7) }),
        contentPadding  = PaddingValues(bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        // ── Hero header ───────────────────────────────────────────────────────
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Green900, Green700)))
                    .padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 32.dp)
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Avatar
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(White.copy(.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                user.initials,
                                fontSize   = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color      = White
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(user.name, color = White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Text("@${user.username}", color = White.copy(.7f), fontSize = 12.sp)
                            Text(
                                "Joined ${SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(Date(user.joined))}",
                                color = White.copy(.55f), fontSize = 11.sp
                            )
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    // Stats row
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(
                            "Lost"     to myPosts.count { it.type == "lost" },
                            "Found"    to myPosts.count { it.type == "found" },
                            "Resolved" to myPosts.count { it.status == "resolved" },
                            "Total"    to myPosts.size
                        ).forEach { (label, count) ->
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(White.copy(.18f))
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("$count", color = White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                                Text(label, color = White.copy(.75f), fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }

        // ── Tab bar ───────────────────────────────────────────────────────────
        item {
            Row(
                Modifier.fillMaxWidth().background(White),
                horizontalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                listOf(
                    "posts"    to Pair(Icons.Filled.ListAlt,  "My Reports"),
                    "password" to Pair(Icons.Filled.Lock,     "Change Password")
                ).forEach { (id, data) ->
                    val (icon, label) = data
                    val selected = tab == id
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { tab = id; pwErr = "" }
                            .padding(vertical = 13.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            icon, null,
                            tint = if (selected) Green700 else Gray300,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(label, fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color      = if (selected) Green700 else Gray500)
                        Spacer(Modifier.height(4.dp))
                        if (selected) {
                            Box(Modifier.width(36.dp).height(2.dp)
                                .background(Green700, RoundedCornerShape(2.dp)))
                        }
                    }
                }
            }
            HorizontalDivider(color = Gray100)
        }

        // ── My Reports tab ────────────────────────────────────────────────────
        if (tab == "posts") {
            if (myPosts.isEmpty()) {
                item {
                    Column(
                        Modifier.fillMaxWidth().padding(vertical = 56.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Outlined.Inbox, null, tint = Gray300,
                            modifier = Modifier.size(52.dp))
                        Spacer(Modifier.height(10.dp))
                        Text("You haven't posted any reports yet.", color = Gray500, fontSize = 13.sp)
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onNavigateToFeed,
                            shape   = RoundedCornerShape(20.dp),
                            border  = BorderStroke(1.dp, Green700)
                        ) {
                            Icon(Icons.Filled.Add, null, tint = Green700, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Report a lost or found item", color = Green700, fontSize = 12.sp)
                        }
                    }
                }
            } else {
                items(myPosts) { post ->
                    val cs = getCatStyle(post.category)
                    Spacer(Modifier.height(1.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPostClick(post) }
                            .background(White)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Thumbnail
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(cs.bg),
                            contentAlignment = Alignment.Center
                        ) {
                            if (post.image != null) {
                                AsyncImage(
                                    model = com.dl.lostifind.data.ImageStorage.imageModel(post.image),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(cs.emoji, fontSize = 24.sp)
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(post.title, fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp, maxLines = 1)
                            Spacer(Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.LocationOn, null, tint = Gray300,
                                    modifier = Modifier.size(11.dp))
                                Spacer(Modifier.width(2.dp))
                                Text(post.location, fontSize = 10.sp, color = Gray500, maxLines = 1)
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(timeAgo(post.date), fontSize = 9.sp, color = Gray300)
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            TypeTag(post.type)
                            // Status badge
                            Box(
                                Modifier.clip(RoundedCornerShape(20.dp))
                                    .background(if (post.status == "active") Green100 else Amber100)
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    if (post.status == "active") "Active" else "Resolved",
                                    fontSize   = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color      = if (post.status == "active") Green700 else Amber700
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = Gray100, modifier = Modifier.padding(horizontal = 16.dp))
                }
            }
        }

        // ── Change Password tab ───────────────────────────────────────────────
        if (tab == "password") {
            item {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Error
                    if (pwErr.isNotEmpty()) {
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                .background(Coral100).padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.ErrorOutline, null, tint = Coral600)
                            Spacer(Modifier.width(8.dp))
                            Text(pwErr, color = Coral600, fontSize = 12.sp)
                        }
                    }

                    Card(
                        shape     = RoundedCornerShape(14.dp),
                        colors    = CardDefaults.cardColors(containerColor = White),
                        elevation = CardDefaults.cardElevation(2.dp)
                    ) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {

                            Text("Update Password", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            HorizontalDivider(color = Gray100)

                            // Current password
                            PwField("Current Password", oldPw, { oldPw = it }, showOld, { showOld = !showOld })
                            // New password
                            PwField("New Password (min. 6 chars)", newPw, { newPw = it }, showNew, { showNew = !showNew })
                            // Confirm
                            PwField("Confirm New Password", confPw, { confPw = it }, showCon, { showCon = !showCon },
                                imeAction = ImeAction.Done)

                            Button(
                                onClick = {
                                    pwErr = ""
                                    val err = vm.changePassword(oldPw, newPw, confPw)
                                    if (err != null) pwErr = err
                                    else { oldPw = ""; newPw = ""; confPw = "" }
                                },
                                modifier = Modifier.fillMaxWidth().height(50.dp),
                                shape    = RoundedCornerShape(12.dp),
                                colors   = ButtonDefaults.buttonColors(containerColor = Green700)
                            ) {
                                Icon(Icons.Filled.LockReset, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Save New Password", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                        }
                    }
                }
            }
        }

        // ── Sign Out button ───────────────────────────────────────────────────
        item {
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { vm.logout() },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(50.dp),
                shape  = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Coral600)
            ) {
                Icon(Icons.Filled.Logout, null, tint = Coral600, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Sign Out", color = Coral600, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun PwField(
    label: String,
    value: String,
    onValue: (String) -> Unit,
    show: Boolean,
    onToggle: () -> Unit,
    imeAction: ImeAction = ImeAction.Next
) {
    Column {
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold,
            color = Gray500, letterSpacing = 0.5.sp)
        Spacer(Modifier.height(4.dp))
        OutlinedTextField(
            value = value, onValueChange = onValue,
            placeholder = { Text("••••••••", color = Gray300) },
            singleLine  = true,
            modifier    = Modifier.fillMaxWidth(),
            shape       = RoundedCornerShape(10.dp),
            visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(imeAction = imeAction),
            trailingIcon = {
                IconButton(onClick = onToggle) {
                    Icon(
                        if (show) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        null, tint = Gray300
                    )
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor   = Green700,
                unfocusedBorderColor = Gray300
            )
        )
    }
}
