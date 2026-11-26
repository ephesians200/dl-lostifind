package com.dl.lostifind.ui.screens

import android.content.Intent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.dl.lostifind.data.Post
import com.dl.lostifind.data.ReportGenerator
import com.dl.lostifind.ui.components.*
import com.dl.lostifind.ui.theme.*
import com.dl.lostifind.viewmodel.AppViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

// Admin credentials are now checked from within the regular AuthScreen sign-in form —
// there is no separate admin login screen anymore. Entering these credentials on
// the normal Sign In tab opens the Admin Dashboard instead of the user Profile.
const val ADMIN_USER = "admin"
const val ADMIN_PASS = "admin"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(vm: AppViewModel, onLogout: () -> Unit) {
    val posts by vm.posts.collectAsState()
    var postPendingDelete by remember { mutableStateOf<Post?>(null) }
    var showReportSheet by remember { mutableStateOf(false) }
    var generatingFormat by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val scope   = rememberCoroutineScope()

    fun shareReport(file: File, mime: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share LostiFind Report"))
    }

    fun generateReport(format: String) {
        generatingFormat = format
        scope.launch {
            val file = withContext(Dispatchers.IO) {
                when (format) {
                    "pdf"  -> ReportGenerator.generatePdf(context, posts)
                    "docx" -> ReportGenerator.generateDocx(context, posts)
                    else   -> ReportGenerator.generateHtml(context, posts)
                }
            }
            val mime = when (format) {
                "pdf"  -> "application/pdf"
                "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                else   -> "text/html"
            }
            generatingFormat = null
            showReportSheet = false
            shareReport(file, mime)
        }
    }

    val stats = listOf(
        Triple("Total Posts",  posts.size,                                             Gray900),
        Triple("Active",       posts.count { it.status == "active" },                  Green700),
        Triple("Resolved",     posts.count { it.status == "resolved" },                Amber700),
        Triple("Flagged",      0,                                                       Coral600)
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Admin Dashboard", fontWeight = FontWeight.Bold, color = White)
                        Text("DL LostiFind", fontSize = 11.sp, color = White.copy(.7f))
                    }
                },
                actions = {
                    TextButton(onClick = { showReportSheet = true }) {
                        Icon(Icons.Filled.Print, null, tint = White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Print Report", color = White, fontSize = 12.sp)
                    }
                    TextButton(onClick = onLogout) {
                        Icon(Icons.Filled.Logout, null, tint = White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Sign Out", color = White, fontSize = 12.sp)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Green900)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier        = Modifier.fillMaxSize().padding(padding),
            contentPadding  = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Stats grid
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    stats.forEach { (label, value, color) ->
                        Card(
                            modifier  = Modifier.weight(1f),
                            shape     = RoundedCornerShape(12.dp),
                            colors    = CardDefaults.cardColors(containerColor = White),
                            elevation = CardDefaults.cardElevation(2.dp)
                        ) {
                            Column(Modifier.padding(10.dp)) {
                                Text(label, fontSize = 9.sp, color = Gray500)
                                Spacer(Modifier.height(3.dp))
                                Text("$value", fontSize = 22.sp, fontWeight = FontWeight.Bold,
                                    color = color)
                            }
                        }
                    }
                }
            }

            // Section title
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.ListAlt, null, tint = Green700, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("All Reports", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                }
            }

            // Post rows
            if (posts.isEmpty()) {
                item {
                    Column(
                        Modifier.fillMaxWidth().padding(vertical = 40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Filled.Inbox, null, tint = Gray300, modifier = Modifier.size(44.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("No posts yet.", color = Gray500, fontSize = 13.sp)
                    }
                }
            }

            items(posts) { post ->
                val cs = getCatStyle(post.category)
                Card(
                    shape     = RoundedCornerShape(12.dp),
                    colors    = CardDefaults.cardColors(containerColor = White),
                    elevation = CardDefaults.cardElevation(1.dp)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        // Top row: photo/emoji + title + type tag
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).background(cs.bg),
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
                                    Text(cs.emoji, fontSize = 18.sp)
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(post.title, fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp, maxLines = 1)
                                Text(post.reporterName, fontSize = 10.sp, color = Gray500)
                            }
                            Spacer(Modifier.width(6.dp))
                            TypeTag(post.type)
                        }

                        Spacer(Modifier.height(8.dp))
                        HorizontalDivider(color = Gray100)
                        Spacer(Modifier.height(8.dp))

                        // Meta row
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ScopeBadge(post.scope)
                            // Status
                            Box(
                                Modifier.clip(RoundedCornerShape(20.dp))
                                    .background(if (post.status == "active") Green100 else Amber100)
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    if (post.status == "active") "● Active" else "✓ Resolved",
                                    fontSize   = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color      = if (post.status == "active") Green700 else Amber700
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            Text(timeAgo(post.date), fontSize = 9.sp, color = Gray300)
                        }

                        // Location
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.LocationOn, null, tint = Gray300,
                                modifier = Modifier.size(12.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(post.location, fontSize = 11.sp, color = Gray500, maxLines = 1)
                        }

                        Spacer(Modifier.height(10.dp))

                        // Action buttons
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (post.status == "active") {
                                OutlinedButton(
                                    onClick = { vm.resolvePost(post.id) },
                                    modifier = Modifier.weight(1f).height(36.dp),
                                    shape    = RoundedCornerShape(8.dp),
                                    border   = BorderStroke(1.dp, Green700),
                                    contentPadding = PaddingValues(horizontal = 8.dp)
                                ) {
                                    Icon(Icons.Filled.CheckCircleOutline, null,
                                        tint = Green700, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Resolve", color = Green700, fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold)
                                }
                            }
                            OutlinedButton(
                                onClick = { postPendingDelete = post },
                                modifier = Modifier.weight(1f).height(36.dp),
                                shape    = RoundedCornerShape(8.dp),
                                border   = BorderStroke(1.dp, Coral600),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Icon(Icons.Filled.DeleteOutline, null,
                                    tint = Coral600, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Remove", color = Coral600, fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(80.dp)) }
        }
    }

    // Delete confirmation — this is irreversible, so don't fire on a single tap.
    postPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { postPendingDelete = null },
            icon  = { Icon(Icons.Filled.DeleteOutline, null, tint = Coral600) },
            title = { Text(stringResource(com.dl.lostifind.R.string.delete_post_title)) },
            text  = {
                Text(
                    stringResource(com.dl.lostifind.R.string.delete_post_body, target.title),
                    fontSize = 13.sp, color = Gray700
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.deletePost(target.id)
                    postPendingDelete = null
                }) {
                    Text(stringResource(com.dl.lostifind.R.string.action_remove), color = Coral600, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { postPendingDelete = null }) {
                    Text(stringResource(com.dl.lostifind.R.string.action_cancel), color = Gray500)
                }
            }
        )
    }

    // Print Report — pick an export format. Generates a comprehensive report
    // (summary stats, status/trend/scope charts, category & scope breakdown
    // tables) and hands it off to the system share sheet so the admin can save
    // or send it.
    if (showReportSheet) {
        ModalBottomSheet(onDismissRequest = { if (generatingFormat == null) showReportSheet = false }) {
            Column(Modifier.padding(bottom = 32.dp)) {
                Text("Print Report", fontWeight = FontWeight.Bold, fontSize = 16.sp,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
                Text(
                    "Export a comprehensive report with summary stats and charts.",
                    fontSize = 12.sp, color = Gray500,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                Spacer(Modifier.height(8.dp))
                HorizontalDivider()

                listOf(
                    Triple("pdf",  "PDF Document",  "Best for printing and sharing as-is"),
                    Triple("docx", "Word Document",  "Editable in Microsoft Word / Google Docs"),
                    Triple("html", "HTML Page",      "Opens in any web browser")
                ).forEach { (format, label, desc) ->
                    ListItem(
                        headlineContent = { Text(label, fontSize = 14.sp) },
                        supportingContent = { Text(desc, fontSize = 12.sp, color = Gray500) },
                        leadingContent = {
                            Box(Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(Green100),
                                contentAlignment = Alignment.Center) {
                                if (generatingFormat == format) {
                                    CircularProgressIndicator(color = Green700, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(
                                        when (format) {
                                            "pdf"  -> Icons.Filled.PictureAsPdf
                                            "docx" -> Icons.Filled.Description
                                            else   -> Icons.Filled.Code
                                        },
                                        null, tint = Green700
                                    )
                                }
                            }
                        },
                        modifier = Modifier.clickable(enabled = generatingFormat == null) { generateReport(format) }
                    )
                    HorizontalDivider(Modifier.padding(horizontal = 20.dp))
                }
            }
        }
    }
}
