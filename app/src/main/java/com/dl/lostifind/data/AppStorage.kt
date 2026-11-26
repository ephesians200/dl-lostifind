package com.dl.lostifind.data

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class AppStorage(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("dl_lostifind_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    // ── Posts ─────────────────────────────────────────────────────────────────

    fun getPosts(): List<Post> {
        val json = prefs.getString("posts", null) ?: return SEED_POSTS.also { savePosts(it) }
        val type = object : TypeToken<List<Post>>() {}.type
        return try { gson.fromJson(json, type) ?: SEED_POSTS } catch (e: Exception) { SEED_POSTS }
    }

    fun savePosts(posts: List<Post>) {
        prefs.edit().putString("posts", gson.toJson(posts)).apply()
    }

    // ── Users ─────────────────────────────────────────────────────────────────

    fun getUsers(): List<User> {
        val json = prefs.getString("users", null) ?: return emptyList()
        val type = object : TypeToken<List<User>>() {}.type
        return try { gson.fromJson(json, type) ?: emptyList() } catch (e: Exception) { emptyList() }
    }

    fun saveUsers(users: List<User>) {
        prefs.edit().putString("users", gson.toJson(users)).apply()
    }

    // ── Session ───────────────────────────────────────────────────────────────

    fun getSession(): User? {
        val json = prefs.getString("session", null) ?: return null
        return try { gson.fromJson(json, User::class.java) } catch (e: Exception) { null }
    }

    fun saveSession(user: User) {
        prefs.edit().putString("session", gson.toJson(user)).apply()
    }

    fun clearSession() {
        prefs.edit().remove("session").apply()
    }

    // ── Messages ──────────────────────────────────────────────────────────────

    fun getMessages(postId: String): List<Message> {
        val json = prefs.getString("msgs_$postId", null) ?: return emptyList()
        val type = object : TypeToken<List<Message>>() {}.type
        return try { gson.fromJson(json, type) ?: emptyList() } catch (e: Exception) { emptyList() }
    }

    fun saveMessages(postId: String, messages: List<Message>) {
        prefs.edit().putString("msgs_$postId", gson.toJson(messages)).apply()
    }

    // ── Viewed posts (so opening the same report twice doesn't re-count a view) ──

    fun getViewedPostIds(): Set<String> =
        prefs.getStringSet("viewed_post_ids", emptySet()) ?: emptySet()

    fun saveViewedPostIds(ids: Set<String>) {
        prefs.edit().putStringSet("viewed_post_ids", ids).apply()
    }
}
