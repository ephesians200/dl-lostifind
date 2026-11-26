package com.dl.lostifind.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dl.lostifind.data.Post
import com.dl.lostifind.ui.theme.*
import kotlinx.coroutines.delay

// ── Sign-in required tooltip ────────────────────────────────────────────────
// Wraps a guarded control (Resolve, AI Match Finder, Chat, etc). When [show] is
// true, a small dark tooltip appears just below the control telling a signed-out
// user to sign in, then auto-dismisses via [onDismiss] after a few seconds.

@Composable
fun LoginTooltipAnchor(
    show: Boolean,
    onDismiss: () -> Unit,
    message: String = "Sign in to use this feature",
    content: @Composable () -> Unit
) {
    Column {
        content()
        AnimatedVisibility(visible = show, enter = fadeIn(), exit = fadeOut()) {
            LaunchedEffect(show) {
                if (show) {
                    delay(2500)
                    onDismiss()
                }
            }
            Row(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Gray900)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Lock, null, tint = White, modifier = Modifier.size(12.dp))
                Spacer(Modifier.width(6.dp))
                Text(message, color = White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

// ── Tag chip (Lost / Found) ───────────────────────────────────────────────────

@Composable
fun TypeTag(type: String, modifier: Modifier = Modifier) {
    val bg  = if (type == "lost") Coral100  else Green100
    val col = if (type == "lost") Coral600  else Green700
    val txt = if (type == "lost") "⚠ LOST"  else "✓ FOUND"
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(txt, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = col)
    }
}

// ── Scope badge ───────────────────────────────────────────────────────────────

@Composable
fun ScopeBadge(scope: String, modifier: Modifier = Modifier) {
    val (bg, col) = when (scope) {
        "campus"        -> BlueTint  to BlueText
        "community"     -> Green100  to Green900
        "city"          -> Amber100  to Amber700
        "national"      -> PurpleTint to PurpleText
        "international" -> Coral100  to Coral600
        else            -> Gray100   to Gray500
    }
    val label = when (scope) {
        "campus"        -> "Campus"
        "community"     -> "Community"
        "city"          -> "City/Town"
        "national"      -> "National"
        "international" -> "International"
        else            -> scope
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(label, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = col)
    }
}

// ── Avatar circle ─────────────────────────────────────────────────────────────

@Composable
fun AvatarCircle(
    initials: String,
    size: Int = 36,
    background: Color = Green100,
    textColor: Color  = Green700
) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(background),
        contentAlignment = Alignment.Center
    ) {
        Text(
            initials.take(2).uppercase(),
            fontSize    = (size * 0.32f).sp,
            fontWeight  = FontWeight.Bold,
            color       = textColor
        )
    }
}

// ── Stat card ─────────────────────────────────────────────────────────────────

@Composable
fun StatCard(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(White)
            .padding(12.dp)
    ) {
        Text(label, fontSize = 10.sp, color = Gray500)
        Spacer(Modifier.height(4.dp))
        Text(value, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = valueColor)
    }
}

// ── Category display data ─────────────────────────────────────────────────────

data class CatStyle(val bg: Color, val col: Color, val emoji: String)

fun getCatStyle(category: String): CatStyle = when (category) {
    "Electronics"        -> CatStyle(Coral100,   Coral600,   "📱")
    "ID / Documents"     -> CatStyle(Green100,   Green700,   "🪪")
    "Bags & Accessories" -> CatStyle(BlueTint,   BlueText,   "🎒")
    "Keys"               -> CatStyle(Amber100,   Amber700,   "🔑")
    "Books & Stationery" -> CatStyle(GreenTint2, GreenText2, "📚")
    "Clothing"           -> CatStyle(PurpleTint, PurpleText, "👕")
    "Wallet / Money"     -> CatStyle(Gray100,    Gray700,    "👛")
    "Pets"               -> CatStyle(Color(0xFFFBEAF0), Color(0xFF72243E), "🐾")
    "Jewelry"            -> CatStyle(Amber100,   Color(0xFF633806), "💍")
    "Bicycle"            -> CatStyle(BlueTint,   Color(0xFF0C447C), "🚲")
    "Vehicle"            -> CatStyle(Coral100,   Color(0xFF712B13), "🚗")
    else                 -> CatStyle(Gray100,    Gray500,    "📦")
}

// ── Time ago ──────────────────────────────────────────────────────────────────

fun timeAgo(timestamp: Long): String {
    val diff = System.currentTimeMillis() - timestamp
    val mins = diff / 60000
    if (mins < 1)  return "just now"
    if (mins < 60) return "${mins}m ago"
    val hrs = mins / 60
    if (hrs < 24)  return "${hrs}h ago"
    return "${hrs / 24}d ago"
}
