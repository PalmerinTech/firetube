package com.palmerintech.firetube.ui

import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination

/**
 * Shows a tab. If the tab's screen is under the current page, goes back to it; otherwise switches to
 * the tab and restores what was open there. Home never uses restoreState for this: what's on top of
 * it would be saved and at once restored, leaving you where you were.
 */
internal fun NavController.selectTab(route: Any) {
    val open = runCatching { getBackStackEntry(route) }.isSuccess
    if (open) {
        // Keeps what was open in Search or Library for the return to them. The result is ignored: it's
        // false when the tab's screen is already showing, and navigating then would restore pages.
        popBackStack(route, inclusive = false, saveState = route == HomeRoute)
    } else {
        navigate(route) {
            popUpTo(graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
}
