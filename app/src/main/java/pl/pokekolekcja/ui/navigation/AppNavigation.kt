package pl.pokekolekcja.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import pl.pokekolekcja.ui.add.AddCardScreen
import pl.pokekolekcja.ui.collection.CollectionScreen
import pl.pokekolekcja.ui.details.CardDetailsScreen
import pl.pokekolekcja.ui.details.CardDetailsViewModel
import pl.pokekolekcja.ui.stats.StatsScreen

enum class TopLevelDestination(val route: String, val label: String, val icon: ImageVector) {	// trzy główne zakładki: trasa, podpis i ikona
    COLLECTION("collection", "Kolekcja", Icons.Filled.CollectionsBookmark),
    ADD("add", "Dodaj", Icons.Filled.AddAPhoto),
    STATS("stats", "Statystyki", Icons.Filled.BarChart)
}

private const val CARD_ID_ARG = CardDetailsViewModel.CARD_ID_KEY	// nazwa argumentu z id karty
private const val DETAILS_ROUTE = "details/{$CARD_ID_ARG}"	        // trasa szczegółów z miejscem na id karty
private fun detailsRoute(cardId: Long) = "details/$cardId"	        // trasa do konkretnej karty

@Composable
fun PokeKolekcjaNavApp() {	              // szkielet aplikacji, czyli pasek nawigacji i ekrany
    val navController = rememberNavController()	                        // steruje przechodzeniem między ekranami
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route	            // aktualny ekran
    val showNavigation = TopLevelDestination.entries.any { it.route == currentRoute }	// pasek tylko na głównych zakładkach, nie w szczegółach
    val isWide = LocalConfiguration.current.screenWidthDp >= 600	    // czy ekran jest szeroki

    val navigateTo: (TopLevelDestination) -> Unit = { destination ->	// przejście na zakładkę bez dokładania kopii ekranów
        navController.navigate(destination.route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }	// czyści stos do pierwszego ekranu i zapamiętuje stan
            launchSingleTop = true
            restoreState = true
        }
    }

    if (isWide) {	// szeroki ekran: boczny pasek
        Row(Modifier.fillMaxSize()) {
            if (showNavigation) {
                NavigationRail {	// boczny pasek nawigacji
                    TopLevelDestination.entries.forEach { destination ->
                        NavigationRailItem(
                            selected = currentRoute == destination.route,
                            onClick = { navigateTo(destination) },
                            icon = { Icon(destination.icon, contentDescription = null) },
                            label = { Text(destination.label) }
                        )
                    }
                }
            }
            Box(Modifier.weight(1f)) {
                AppNavHost(navController, navigateTo, Modifier.fillMaxSize())
            }
        }
    } else {	// wąski ekran: dolny pasek
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),	// marginesy systemowe obsługują same ekrany
            bottomBar = {
                if (showNavigation) {
                    NavigationBar {	// dolny pasek nawigacji
                        TopLevelDestination.entries.forEach { destination ->
                            NavigationBarItem(
                                selected = currentRoute == destination.route,
                                onClick = { navigateTo(destination) },
                                icon = { Icon(destination.icon, contentDescription = null) },
                                label = { Text(destination.label) }
                            )
                        }
                    }
                }
            }
        ) { innerPadding: PaddingValues ->
            AppNavHost(
                navController,
                navigateTo,
                Modifier
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)	// żeby ekrany nie dodały drugi raz marginesu na pasek
            )
        }
    }
}

@Composable
private fun AppNavHost(	// lista wszystkich ekranów i tras
    navController: NavHostController,
    navigateTo: (TopLevelDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = TopLevelDestination.COLLECTION.route,	// pierwszy ekran to kolekcja
        modifier = modifier
    ) {
        composable(TopLevelDestination.COLLECTION.route) {	        // ekran kolekcji
            CollectionScreen(
                onCardClick = { id -> navController.navigate(detailsRoute(id)) },
                onAddClick = { navigateTo(TopLevelDestination.ADD) }
            )
        }
        composable(TopLevelDestination.ADD.route) {	                // ekran dodawania
            AddCardScreen(
                onCardAdded = { id -> navController.navigate(detailsRoute(id)) }	// po dodaniu otwiera szczegóły karty
            )
        }
        composable(TopLevelDestination.STATS.route) {	            // ekran statystyk
            StatsScreen(
                onCardClick = { id -> navController.navigate(detailsRoute(id)) }
            )
        }
        composable(
            route = DETAILS_ROUTE,	// ekran szczegółów karty
            arguments = listOf(navArgument(CARD_ID_ARG) { type = NavType.LongType })	// id karty przekazywane jako liczba
        ) {
            CardDetailsScreen(onBack = { navController.popBackStack() })	                    // strzałka wstecz wraca do poprzedniego ekranu
        }
    }
}
