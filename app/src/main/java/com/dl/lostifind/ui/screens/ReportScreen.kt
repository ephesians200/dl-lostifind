package com.dl.lostifind.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.dl.lostifind.data.CATEGORIES
import com.dl.lostifind.data.SCOPE_LABELS
import com.dl.lostifind.data.SCOPES
import com.dl.lostifind.ui.theme.*
import com.dl.lostifind.viewmodel.AppViewModel
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportScreen(
    vm: AppViewModel,
    onSuccess: (isEdit: Boolean) -> Unit,
    onRequireLogin: () -> Unit = {},
    onCancelEdit: () -> Unit = {}
) {
    val context = LocalContext.current
    val currentUser by vm.currentUser.collectAsState()
    val editingPost by vm.editingPost.collectAsState()
    val isEditMode = editingPost != null
    val loginRequiredMsg = stringResource(com.dl.lostifind.R.string.login_required_report)
    var type        by remember { mutableStateOf(editingPost?.type ?: "lost") }
    var title       by remember { mutableStateOf(editingPost?.title ?: "") }
    var category    by remember { mutableStateOf(editingPost?.category ?: "Electronics") }
    var description by remember { mutableStateOf(editingPost?.description ?: "") }
    var location    by remember { mutableStateOf(editingPost?.location ?: "") }
    var area        by remember { mutableStateOf(editingPost?.area ?: "") }
    var scope       by remember { mutableStateOf(editingPost?.scope ?: "community") }
    var imageUri    by remember { mutableStateOf<Uri?>(null) }
    // Tracks whether the user explicitly removed the existing photo while editing,
    // so we don't keep re-showing it after they tap the ✕ on it.
    var existingImageRemoved by remember { mutableStateOf(false) }
    var error       by remember { mutableStateOf("") }
    var saving      by remember { mutableStateOf(false) }
    var showImgSheet by remember { mutableStateOf(false) }

    var catExpanded  by remember { mutableStateOf(false) }
    var scopeExpanded by remember { mutableStateOf(false) }

    // Camera file URI
    val cameraUri = remember {
        val file = File(context.externalCacheDir, "lostifind_${System.currentTimeMillis()}.jpg")
        FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
    }

    // Gallery picker — uses the system Android Photo Picker (PickVisualMedia).
    // This is Google's recommended modern picker: it runs in a separate,
    // privileged system process and hands back a temporary, scoped URI, so the
    // app never needs READ_MEDIA_IMAGES / READ_EXTERNAL_STORAGE at all.
    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) imageUri = uri }

    // Camera launcher
    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success -> if (success) imageUri = cameraUri }

    // Camera permission launcher
    val cameraPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) cameraLauncher.launch(cameraUri) }

    fun openCamera() {
        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        if (hasPerm) cameraLauncher.launch(cameraUri)
        else cameraPermLauncher.launch(Manifest.permission.CAMERA)
        showImgSheet = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5FAF7))
    ) {
        // Top bar
        Box(
            Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(Green900, Green700)))
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isEditMode) {
                    IconButton(onClick = { vm.clearEdit(); onCancelEdit() }) {
                        Icon(Icons.Filled.ArrowBack, null, tint = White)
                    }
                    Spacer(Modifier.width(4.dp))
                }
                Column {
                    Text(
                        if (isEditMode) "Edit Report" else "Report an Item",
                        color = White, fontSize = 20.sp, fontWeight = FontWeight.Bold
                    )
                    Text(
                        if (isEditMode) "Update the details of your report" else "Open to campuses, communities, cities & countries",
                        color = White.copy(.7f), fontSize = 11.sp
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Error
            if (error.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                        .background(Coral100).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.ErrorOutline, null, tint = Coral600)
                    Spacer(Modifier.width(8.dp))
                    Text(error, color = Coral600, fontSize = 12.sp)
                }
            }

            // Type toggle
            SectionLabel("Report Type *")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf("lost" to "I Lost an Item", "found" to "I Found an Item").forEach { (t, label) ->
                    val sel = type == t
                    val bg  = if (sel) (if (t == "lost") Coral100 else Green100) else White
                    val col = if (sel) (if (t == "lost") Coral600 else Green700) else Gray500
                    val brd = if (sel) (if (t == "lost") Coral600 else Green700) else Gray300
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(bg)
                            .border(1.5.dp, brd, RoundedCornerShape(10.dp))
                            .clickable { type = t }
                            .padding(vertical = 13.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (t == "lost") Icons.Filled.WarningAmber else Icons.Filled.CheckCircle,
                                null, tint = col, modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(label, fontWeight = FontWeight.SemiBold, color = col, fontSize = 13.sp)
                        }
                    }
                }
            }

            // Item name
            SectionLabel("Item Name *")
            ReportTextField(value = title, onValue = { title = it }, placeholder = "e.g. Samsung Galaxy A54, Brown wallet…")

            // Location
            SectionLabel("Exact Location *")
            ReportTextField(value = location, onValue = { location = it }, placeholder = "e.g. Main Library 2nd Floor, Makola Market…")

            // Area
            SectionLabel("Area / City / Country")
            ReportTextField(value = area, onValue = { area = it }, placeholder = "e.g. Accra, Ghana  ·  London, UK")

            // Category & Scope
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f)) {
                    SectionLabel("Category")
                    ExposedDropdownMenuBox(expanded = catExpanded, onExpandedChange = { catExpanded = it }) {
                        OutlinedTextField(
                            value = category, onValueChange = {}, readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(catExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Green700, unfocusedBorderColor = Gray300),
                            textStyle = LocalTextStyle.current.copy(fontSize = 12.sp)
                        )
                        ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                            CATEGORIES.forEach { c ->
                                DropdownMenuItem(
                                    text = { Text(c, fontSize = 12.sp) },
                                    onClick = { category = c; catExpanded = false }
                                )
                            }
                        }
                    }
                }
                Column(Modifier.weight(1f)) {
                    SectionLabel("Scope")
                    ExposedDropdownMenuBox(expanded = scopeExpanded, onExpandedChange = { scopeExpanded = it }) {
                        OutlinedTextField(
                            value = SCOPE_LABELS[scope] ?: scope, onValueChange = {}, readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(scopeExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Green700, unfocusedBorderColor = Gray300),
                            textStyle = LocalTextStyle.current.copy(fontSize = 12.sp)
                        )
                        ExposedDropdownMenu(expanded = scopeExpanded, onDismissRequest = { scopeExpanded = false }) {
                            SCOPES.forEach { s ->
                                DropdownMenuItem(
                                    text = { Text(SCOPE_LABELS[s] ?: s, fontSize = 12.sp) },
                                    onClick = { scope = s; scopeExpanded = false }
                                )
                            }
                        }
                    }
                }
            }

            // Description + security tip
            SectionLabel("Description")
            if (type == "lost") {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFFEFCE8))
                        .border(1.dp, Color(0xFFFDE047), RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Filled.Lock, null, tint = Color(0xFFCA8A04), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Security tip: Do NOT include every detail about the item. " +
                        "Leave out one or two key identifying features (e.g. a scratch, sticker, or serial number). " +
                        "Ask the claimant to describe those missing details to verify ownership.",
                        fontSize = 11.sp, color = Color(0xFF92400E), lineHeight = 17.sp
                    )
                }
                Spacer(Modifier.height(4.dp))
            }
            ReportTextField(
                value = description,
                onValue = { description = it },
                placeholder = if (type == "lost")
                    "General description only — color, type, rough size. Omit unique marks for security."
                else
                    "Full description — color, brand, markings, contents. Help the owner identify their item.",
                minLines = 3
            )

            // Photo upload
            SectionLabel("Photo")
            val existingImageModel = if (imageUri == null && isEditMode && !existingImageRemoved)
                com.dl.lostifind.data.ImageStorage.imageModel(editingPost?.image) else null
            if (imageUri != null || existingImageModel != null) {
                Box(Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(12.dp))) {
                    AsyncImage(
                        model = imageUri ?: existingImageModel, contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    IconButton(
                        onClick = { imageUri = null; existingImageRemoved = true },
                        modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)
                            .clip(RoundedCornerShape(50.dp)).background(Color.Black.copy(.55f))
                    ) {
                        Icon(Icons.Filled.Close, null, tint = White, modifier = Modifier.size(16.dp))
                    }
                }
            }

            // Upload box / sheet
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.5.dp, Gray300, RoundedCornerShape(12.dp))
                    .background(White)
                    .clickable { showImgSheet = true }
                    .padding(vertical = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.AddPhotoAlternate, null, tint = Gray300, modifier = Modifier.size(30.dp))
                    Spacer(Modifier.height(6.dp))
                    Text(if (imageUri != null) "Change photo" else "Tap to add a photo of the item",
                        color = Gray500, fontSize = 13.sp)
                }
            }

            // Submit button
            Button(
                onClick = {
                    error = ""
                    if (currentUser == null) {
                        vm.showToast(loginRequiredMsg)
                        onRequireLogin()
                        return@Button
                    }
                    if (title.isBlank() || location.isBlank()) {
                        error = "Please fill in the Item Name and Location fields."
                        return@Button
                    }
                    saving = true
                    if (isEditMode) {
                        vm.editPost(
                            editingPost!!.id, type, title, category, description,
                            location, area, scope, imageUri, existingImageRemoved, context
                        )
                    } else {
                        vm.submitPost(type, title, category, description, location, area, scope, imageUri, context)
                    }
                    saving = false
                    onSuccess(isEditMode)
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape  = RoundedCornerShape(14.dp),
                enabled = !saving,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Green700,
                    disabledContainerColor = Gray300
                )
            ) {
                Icon(Icons.Filled.Send, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    if (saving) "Saving…" else if (isEditMode) "Save Changes" else "Submit Report",
                    fontSize = 15.sp, fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(80.dp))
        }
    }

    // Bottom sheet for image source choice
    if (showImgSheet) {
        ModalBottomSheet(onDismissRequest = { showImgSheet = false }) {
            Column(Modifier.padding(bottom = 32.dp)) {
                Text("Add Photo", fontWeight = FontWeight.Bold, fontSize = 16.sp,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
                HorizontalDivider()
                // Camera option
                ListItem(
                    headlineContent = { Text("Take a Photo", fontSize = 14.sp) },
                    supportingContent = { Text("Open your camera", fontSize = 12.sp, color = Gray500) },
                    leadingContent = {
                        Box(Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(Green100),
                            contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.CameraAlt, null, tint = Green700)
                        }
                    },
                    modifier = Modifier.clickable { openCamera() }
                )
                HorizontalDivider(Modifier.padding(horizontal = 20.dp))
                // Gallery option
                ListItem(
                    headlineContent = { Text("Choose from Gallery", fontSize = 14.sp) },
                    supportingContent = { Text("Pick an existing photo", fontSize = 12.sp, color = Gray500) },
                    leadingContent = {
                        Box(Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(BlueTint),
                            contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Photo, null, tint = BlueText)
                        }
                    },
                    modifier = Modifier.clickable {
                        galleryLauncher.launch(
                            androidx.activity.result.PickVisualMediaRequest(
                                ActivityResultContracts.PickVisualMedia.ImageOnly
                            )
                        )
                        showImgSheet = false
                    }
                )
                if (imageUri != null) {
                    HorizontalDivider(Modifier.padding(horizontal = 20.dp))
                    ListItem(
                        headlineContent = { Text("Remove Photo", fontSize = 14.sp) },
                        leadingContent = {
                            Box(Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(Coral100),
                                contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.DeleteOutline, null, tint = Coral600)
                            }
                        },
                        modifier = Modifier.clickable { imageUri = null; showImgSheet = false }
                    )
                }
            }
        }
    }
}

@Composable
fun SectionLabel(text: String) {
    Text(text, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Gray500, letterSpacing = 0.5.sp)
}

@Composable
fun ReportTextField(
    value: String, onValue: (String) -> Unit,
    placeholder: String, minLines: Int = 1
) {
    OutlinedTextField(
        value = value, onValueChange = onValue,
        placeholder = { Text(placeholder, color = Gray300, fontSize = 13.sp, lineHeight = 18.sp) },
        modifier = Modifier.fillMaxWidth(),
        shape    = RoundedCornerShape(10.dp),
        minLines = minLines,
        colors   = OutlinedTextFieldDefaults.colors(
            focusedBorderColor   = Green700,
            unfocusedBorderColor = Gray300
        )
    )
}
