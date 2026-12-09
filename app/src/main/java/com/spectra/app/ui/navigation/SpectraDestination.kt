package com.spectra.app.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.ui.graphics.vector.ImageVector
import com.spectra.app.R

enum class SpectraDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
) {
    Create("create", R.string.nav_create, Icons.Rounded.QrCode2),
    Scan("scan", R.string.nav_scan, Icons.Rounded.QrCodeScanner),
    Saved("saved", R.string.nav_saved, Icons.Rounded.Bookmarks),
}
