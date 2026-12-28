package com.palmerintech.firetube.ui

import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class TabNavigationTest {

    @get:Rule val compose = createComposeRule()

    private lateinit var nav: NavHostController

    @Before
    fun showApp() {
        compose.setContent {
            nav = rememberNavController()
            NavHost(nav, startDestination = HomeRoute) {
                composable<HomeRoute> { Text("Home") }
                composable<SearchRoute> { Text("Search") }
                composable<LibraryRoute> { Text("Library") }
                composable<SettingsRoute> { Text("Settings") }
                composable<PlaylistRoute> { Text("Playlist") }
            }
        }
        compose.waitForIdle()
    }

    private fun open(route: Any) {
        compose.runOnUiThread { nav.navigate(route) }
        compose.waitForIdle()
    }

    private fun tap(tab: Any) {
        compose.runOnUiThread { nav.selectTab(tab) }
        compose.waitForIdle()
    }

    private inline fun <reified T : Any> assertShowing() {
        val destination = nav.currentBackStackEntry!!.destination
        assertTrue("showing ${destination.route}", destination.hasRoute(T::class))
    }

    private fun assertShowingPlaylist(id: String) {
        assertShowing<PlaylistRoute>()
        assertEquals(id, nav.currentBackStackEntry!!.toRoute<PlaylistRoute>().id)
    }

    private fun openPlaylist() {
        tap(LibraryRoute)
        open(PlaylistRoute("mix"))
    }

    @Test
    fun homeFromSettingsShowsHome() {
        open(SettingsRoute)
        tap(HomeRoute)
        assertShowing<HomeRoute>()
    }

    @Test
    fun homeAfterSettingsAndSearchShowsHome() {
        open(SettingsRoute)
        tap(SearchRoute)
        tap(HomeRoute)
        assertShowing<HomeRoute>()
    }

    @Test
    fun homeTappedTwiceAfterSettingsStillShowsHome() {
        open(SettingsRoute)
        tap(HomeRoute)
        tap(HomeRoute)
        assertShowing<HomeRoute>()
    }

    @Test
    fun libraryTabFromAPlaylistShowsLibrary() {
        openPlaylist()
        tap(LibraryRoute)
        assertShowing<LibraryRoute>()
    }

    @Test
    fun libraryKeepsItsPlaylistAcrossHome() {
        openPlaylist()
        tap(HomeRoute)
        tap(LibraryRoute)
        assertShowingPlaylist("mix")
    }

    @Test
    fun libraryKeepsItsPlaylistAcrossSearch() {
        openPlaylist()
        tap(SearchRoute)
        tap(LibraryRoute)
        assertShowingPlaylist("mix")
    }

    @Test
    fun backFromSearchShowsHome() {
        tap(SearchRoute)
        compose.runOnUiThread { nav.popBackStack() }
        compose.waitForIdle()
        assertShowing<HomeRoute>()
    }
}
