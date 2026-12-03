package io.appfactory.loomtag.ui

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import io.appfactory.loomtag.R

enum class LoomTagDestination(
    val route: String,
    val label: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
) {
    SCAN("scan", "Scan", R.string.nav_scan, Icons.Outlined.CameraAlt),
    STAIN("stain", "Stain SOS", R.string.nav_stain, Icons.Outlined.Science),
    WARDROBE("wardrobe", "Wardrobe", R.string.nav_wardrobe, Icons.Outlined.Checkroom),
    SETTINGS("settings", "Settings", R.string.nav_settings, Icons.Outlined.Settings),
}

object LoomTagSubRoutes {
    const val AUTH = "auth"
    const val SUBSCRIPTION = "subscription"
}
