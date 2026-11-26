package com.dl.lostifind.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dl.lostifind.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val storage = AppStorage(application)

    // ── State ─────────────────────────────────────────────────────────────────

    private val _posts         = MutableStateFlow<List<Post>>(emptyList())
    val posts: StateFlow<List<Post>> = _posts

    private val _currentUser   = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser

    private val _messages      = MutableStateFlow<List<Message>>(emptyList())
    val messages: StateFlow<List<Message>> = _messages

    private val _aiMatches     = MutableStateFlow<List<AiMatch>>(emptyList())
    val aiMatches: StateFlow<List<AiMatch>> = _aiMatches

    private val _aiLoading     = MutableStateFlow(false)
    val aiLoading: StateFlow<Boolean> = _aiLoading

    private val _aiSummary     = MutableStateFlow("")
    val aiSummary: StateFlow<String> = _aiSummary

    private val _toast         = MutableStateFlow("")
    val toast: StateFlow<String> = _toast

    private val _selectedPost  = MutableStateFlow<Post?>(null)
    val selectedPost: StateFlow<Post?> = _selectedPost

    // The post currently being edited by its owner, if any. Set via [startEdit]
    // before navigating to the Report screen, which pre-fills its form from this
    // value; cleared via [clearEdit] once the edit is saved/cancelled.
    private val _editingPost   = MutableStateFlow<Post?>(null)
    val editingPost: StateFlow<Post?> = _editingPost

    // Post IDs the user has already viewed on this device — persisted so a
    // view only counts once instead of incrementing on every open.
    private val viewedPostIds = storage.getViewedPostIds().toMutableSet()

    init {
        _posts.value       = storage.getPosts()
        _currentUser.value = storage.getSession()
    }

    // ── Toast ─────────────────────────────────────────────────────────────────

    fun showToast(msg: String) {
        _toast.value = msg
        viewModelScope.launch {
            delay(3000)
            _toast.value = ""
        }
    }

    // ── Auth ──────────────────────────────────────────────────────────────────

    fun login(username: String, password: String): String? {
        val user = storage.getUsers().find {
            it.username == username.trim() && it.password == password
        } ?: return "Invalid username or password."
        storage.saveSession(user)
        _currentUser.value = user
        return null
    }

    fun register(
        name: String, username: String, password: String,
        securityQuestion: String, securityAnswer: String
    ): String? {
        if (name.isBlank() || username.isBlank() || password.isBlank())
            return "Please fill in all fields."
        if (password.length < 6)
            return "Password must be at least 6 characters."
        if (securityQuestion.isBlank() || securityAnswer.isBlank())
            return "Please choose a security question and answer (used to recover your password)."
        val users = storage.getUsers()
        if (users.any { it.username == username.trim() })
            return "Username already taken. Choose another."
        val initials = name.trim().split(" ")
            .mapNotNull { it.firstOrNull()?.toString() }
            .take(2).joinToString("").uppercase()
        val user = User(
            name             = name.trim(),
            username         = username.trim(),
            password         = password,
            initials         = initials,
            securityQuestion = securityQuestion,
            securityAnswer   = securityAnswer.trim().lowercase()
        )
        storage.saveUsers(users + user)
        storage.saveSession(user)
        _currentUser.value = user
        return null
    }

    fun logout() {
        storage.clearSession()
        _currentUser.value = null
        _selectedPost.value = null
    }

    fun changePassword(oldPw: String, newPw: String, confirmPw: String): String? {
        val user  = _currentUser.value ?: return "Not logged in."
        val users = storage.getUsers()
        val me    = users.find { it.id == user.id } ?: return "User not found."
        if (me.password != oldPw) return "Current password is incorrect."
        if (newPw.length < 6)    return "New password must be at least 6 characters."
        if (newPw != confirmPw)  return "Passwords do not match."
        val updated = users.map { if (it.id == user.id) it.copy(password = newPw) else it }
        storage.saveUsers(updated)
        showToast("✓ Password changed successfully!")
        return null
    }

    // ── Forgot password ──────────────────────────────────────────────────────

    /** Returns the stored security question for [username], or null if no such account exists. */
    fun getSecurityQuestion(username: String): String? {
        val user = storage.getUsers().find { it.username == username.trim() } ?: return null
        return user.securityQuestion.ifBlank { null }
    }

    /**
     * Verifies [answer] against the stored security answer for [username] and,
     * if correct, sets their password to [newPassword]. Returns null on success,
     * or a user-facing error message otherwise.
     */
    fun resetPassword(username: String, answer: String, newPassword: String): String? {
        if (newPassword.length < 6) return "New password must be at least 6 characters."
        val users = storage.getUsers()
        val user  = users.find { it.username == username.trim() }
            ?: return "No account found with that username."
        if (user.securityAnswer.isBlank() || user.securityAnswer != answer.trim().lowercase())
            return "That answer doesn't match what we have on file."
        val updated = users.map { if (it.id == user.id) it.copy(password = newPassword) else it }
        storage.saveUsers(updated)
        showToast("✓ Password reset. You can now sign in.")
        return null
    }

    // ── Posts ─────────────────────────────────────────────────────────────────

    fun selectPost(post: Post) {
        val alreadyViewed = viewedPostIds.contains(post.id)
        val updated = if (!alreadyViewed) {
            viewedPostIds.add(post.id)
            storage.saveViewedPostIds(viewedPostIds)
            _posts.value.map { if (it.id == post.id) it.copy(views = it.views + 1) else it }
        } else {
            _posts.value
        }
        _posts.value = updated
        storage.savePosts(updated)
        _selectedPost.value = updated.find { it.id == post.id }
            ?: (if (!alreadyViewed) post.copy(views = post.views + 1) else post)
        loadMessages(post.id)
        _aiMatches.value  = emptyList()
        _aiSummary.value  = ""
        _aiLoading.value  = false
    }

    fun submitPost(
        type: String, title: String, category: String,
        description: String, location: String, area: String,
        scope: String, imageUri: Uri?, context: Context
    ) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            val imagePath = imageUri?.let { compressAndSaveImage(it, context) }
            val normalizedArea = area.trim().ifBlank { "Ghana" }
            // Best-effort: turn the typed location into map coordinates. If this
            // fails (offline, or the text is too vague/room-level to geocode) the
            // post is still saved — it just won't show a pin on the Map tab.
            val coords = GeocodingService.geocodeLocation(location.trim(), normalizedArea)
            val post = Post(
                type             = type,
                title            = title.trim(),
                category         = category,
                description      = description.trim(),
                location         = location.trim(),
                area             = normalizedArea,
                scope            = scope,
                reporterName     = user.name,
                reporterInitials = user.initials,
                reporterId       = user.id,
                image            = imagePath,
                latitude         = coords?.first,
                longitude        = coords?.second
            )
            val updated = listOf(post) + _posts.value
            _posts.value = updated
            storage.savePosts(updated)
            if (coords != null) {
                showToast("✓ Report submitted and pinned on the map!")
            } else {
                showToast("✓ Report submitted. Couldn't pin the exact spot on the map — try a more specific location next time.")
            }
        }
    }

    /**
     * Marks [id] as resolved. Only the report's owner or an administrator should
     * ever be able to reach this — callers are responsible for that check (see
     * DetailScreen, which only shows the button to the owner, and AdminDashboardScreen).
     */
    fun resolvePost(id: String) {
        val updated = _posts.value.map {
            if (it.id == id) it.copy(status = "resolved") else it
        }
        _posts.value = updated
        storage.savePosts(updated)
        _selectedPost.value = _selectedPost.value?.let {
            if (it.id == id) it.copy(status = "resolved") else it
        }
        showToast("✓ Marked as resolved")
    }

    fun deletePost(id: String) {
        val target  = _posts.value.find { it.id == id }
        val updated = _posts.value.filter { it.id != id }
        _posts.value = updated
        storage.savePosts(updated)
        target?.image?.let { ImageStorage.deleteImage(it) }
        showToast("Post removed")
    }

    // ── Editing a post (owner-only) ──────────────────────────────────────────

    /** Call before navigating to the Report screen to edit an existing post. */
    fun startEdit(post: Post) {
        _editingPost.value = post
    }

    /** Call when leaving the Report screen without saving, or after a successful save. */
    fun clearEdit() {
        _editingPost.value = null
    }

    fun editPost(
        id: String, type: String, title: String, category: String,
        description: String, location: String, area: String,
        scope: String, imageUri: Uri?, removeImage: Boolean, context: Context
    ) {
        val user = _currentUser.value ?: return
        val existing = _posts.value.find { it.id == id } ?: return
        if (existing.reporterId != user.id) return // owner-only safety check
        viewModelScope.launch {
            val imagePath = if (imageUri != null) {
                // A new photo was picked — compress/save it and drop the old one.
                val newPath = compressAndSaveImage(imageUri, context)
                if (newPath != null) existing.image?.let { ImageStorage.deleteImage(it) }
                newPath ?: existing.image
            } else if (removeImage) {
                existing.image?.let { ImageStorage.deleteImage(it) }
                null
            } else {
                existing.image
            }
            val normalizedArea = area.trim().ifBlank { "Ghana" }
            val locationChanged = location.trim() != existing.location || normalizedArea != existing.area
            val coords = if (locationChanged) {
                GeocodingService.geocodeLocation(location.trim(), normalizedArea) ?: (existing.latitude to existing.longitude)
            } else {
                existing.latitude to existing.longitude
            }
            val updatedPost = existing.copy(
                type        = type,
                title       = title.trim(),
                category    = category,
                description = description.trim(),
                location    = location.trim(),
                area        = normalizedArea,
                scope       = scope,
                image       = imagePath,
                latitude    = coords.first,
                longitude   = coords.second
            )
            val updated = _posts.value.map { if (it.id == id) updatedPost else it }
            _posts.value = updated
            storage.savePosts(updated)
            _selectedPost.value = _selectedPost.value?.let { if (it.id == id) updatedPost else it }
            _editingPost.value = null
            showToast("✓ Report updated")
        }
    }

    // ── Messages ──────────────────────────────────────────────────────────────

    fun loadMessages(postId: String) {
        _messages.value = storage.getMessages(postId)
    }

    fun sendMessage(postId: String, content: String) {
        val user = _currentUser.value ?: return
        val msg  = Message(
            postId     = postId,
            content    = content.trim(),
            senderName = user.name,
            senderId   = user.id,
            mine       = true
        )
        val updated = _messages.value + msg
        _messages.value = updated
        storage.saveMessages(postId, updated)
    }

    // ── AI Matching ───────────────────────────────────────────────────────────

    fun findMatches(post: Post) {
        viewModelScope.launch {
            _aiLoading.value  = true
            _aiMatches.value  = emptyList()
            _aiSummary.value  = ""
            val opp        = if (post.type == "lost") "found" else "lost"
            val candidates = _posts.value.filter {
                it.type == opp && it.status == "active" && it.id != post.id
            }
            if (candidates.isEmpty()) {
                _aiSummary.value = "No $opp items to compare against yet."
                _aiLoading.value = false
                return@launch
            }
            try {
                val (matches, summary) = callClaudeApi(post, candidates)
                _aiMatches.value = matches
                _aiSummary.value = summary
                if (matches.isNotEmpty()) {
                    NotificationHelper.showMatchesFoundNotification(
                        getApplication(), post.title, matches.size
                    )
                }
            } catch (e: IOException) {
                // Thrown by OkHttp for connectivity failures (no network, DNS, timeout, etc.)
                // — distinct from a malformed/unexpected response, so give a more useful message.
                _aiSummary.value = "No internet connection. Please check your network and try again."
            } catch (e: Exception) {
                _aiSummary.value = "Unable to find matches right now. Please try again."
            }
            _aiLoading.value = false
        }
    }

    private suspend fun callClaudeApi(
        post: Post,
        candidates: List<Post>
    ): Pair<List<AiMatch>, String> = withContext(Dispatchers.IO) {

        val candidateText = candidates.mapIndexed { i, p ->
            "${i + 1}. [${p.type.uppercase()}] \"${p.title}\" | ${p.category} | \"${p.description}\" | ${p.location}"
        }.joinToString("\n")

        val prompt = """You are a lost-and-found matching assistant for DL LostiFind, a platform for campuses, communities and countries.

TARGET [${post.type.uppercase()}]:
Title: "${post.title}"
Category: ${post.category}
Description: "${post.description}"
Location: ${post.location}, ${post.area}

CANDIDATES:
$candidateText

Respond ONLY with valid JSON — no markdown, no extra text:
{"matches":[{"index":1,"confidence":85,"reason":"brief reason"}],"summary":"one sentence finding"}"""

        val requestBody = JSONObject().apply {
            put("model", "claude-sonnet-4-20250514")
            put("max_tokens", 900)
            put("messages", JSONArray().put(
                JSONObject().apply {
                    put("role", "user")
                    put("content", prompt)
                }
            ))
        }.toString().toRequestBody("application/json".toMediaType())

        val request = Request.Builder()
            .url("https://api.anthropic.com/v1/messages")
            .post(requestBody)
            .header("Content-Type", "application/json")
            .header("x-api-key", "YOUR_ANTHROPIC_API_KEY_HERE")
            .header("anthropic-version", "2023-06-01")
            .build()

        val response  = NetworkClient.client.newCall(request).execute()
        val body      = response.body?.string() ?: throw Exception("Empty response")
        val json      = JSONObject(body)
        val contentTxt = json.getJSONArray("content").getJSONObject(0).getString("text")
            .replace("```json", "").replace("```", "").trim()
        val parsed    = JSONObject(contentTxt)
        val summary   = parsed.optString("summary", "Matching complete.")
        val arr       = parsed.optJSONArray("matches") ?: JSONArray()
        val matches   = mutableListOf<AiMatch>()

        for (i in 0 until arr.length()) {
            val m    = arr.getJSONObject(i)
            val idx  = m.getInt("index") - 1
            val conf = m.getInt("confidence")
            val rsn  = m.getString("reason")
            if (idx in candidates.indices && conf >= 30) {
                matches.add(AiMatch(candidates[idx], conf, rsn))
            }
        }
        Pair(matches.take(4), summary)
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private suspend fun compressAndSaveImage(uri: Uri, context: Context): String? =
        withContext(Dispatchers.IO) {
            ImageStorage.saveCompressedImage(context, uri)
        }
}
