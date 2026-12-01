package io.appfactory.loomtag.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector

enum class LoomTagDestination(val route: String, val label: String, val icon: ImageVector) {
    SCAN("scan", "Scan", Icons.Outlined.CameraAlt),
    STAIN("stain", "Stain SOS", Icons.Outlined.Science),
    WARDROBE("wardrobe", "Wardrobe", Icons.Outlined.Checkroom),
    SETTINGS("settings", "Settings", Icons.Outlined.Settings),
}

object LoomTagSubRoutes {
    const val AUTH = "auth"
    const val SUBSCRIPTION = "subscription"
}
