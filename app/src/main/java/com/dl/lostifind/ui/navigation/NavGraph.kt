package com.dl.lostifind.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector
import com.dl.lostifind.R

sealed class Screen(val route: String) {
    object Auth    : Screen("auth")
    object Feed    : Screen("feed")
    object Report  : Screen("report")
    object Detail  : Screen("detail")
    object Map     : Screen("map")
    object Profile : Screen("profile")
    object Admin   : Screen("admin")
}

data class BottomNavItem(
    @StringRes val labelRes: Int,
    val icon:  ImageVector,
    val route: String
)

val bottomNavItems = listOf(
    BottomNavItem(R.string.nav_browse,  Icons.Filled.Search,    Screen.Feed.route),
    BottomNavItem(R.string.nav_map,     Icons.Filled.Map,       Screen.Map.route),
    BottomNavItem(R.string.nav_report,  Icons.Filled.AddCircle, Screen.Report.route),
    BottomNavItem(R.string.nav_profile, Icons.Filled.Person,    Screen.Profile.route),
)
