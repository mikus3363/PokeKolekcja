@file:OptIn(ExperimentalMaterial3Api::class)

package pl.pokekolekcja.ui.collection

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.pokekolekcja.data.local.CardEntity
import pl.pokekolekcja.ui.AppViewModelProvider
import pl.pokekolekcja.ui.common.CardImage
import pl.pokekolekcja.ui.common.cardImageUrl
import pl.pokekolekcja.ui.common.cardNumber
import pl.pokekolekcja.ui.common.formatEur

@Composable
fun CollectionScreen(	        // ekran z listą kart i wartością kolekcji
    onCardClick: (Long) -> Unit,
    onAddClick: () -> Unit,
    viewModel: CollectionViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()	// pobiera stan z viewmodelu
    val isWide = LocalConfiguration.current.screenWidthDp >= 600

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Moja kolekcja") },	// tytuł na górnym pasku
                actions = {
                    SortMenu(current = state.sortOrder, onSelect = viewModel::setSortOrder)	// przycisk sortowania
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddClick) {	// okrągły przycisk + do dodawania karty
                Icon(Icons.Filled.Add, contentDescription = "Dodaj kartę")
            }
        }
    ) { padding ->
        Box(
            Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            when {
                state.isLoading -> CircularProgressIndicator(Modifier.align(Alignment.Center))	// kółko ładowania
                state.cards.isEmpty() -> EmptyCollection(onAddClick, Modifier.align(Alignment.Center))	// pusta kolekcja
                isWide -> WideLayout(state, onCardClick)	// układ poziomy
                else -> NarrowLayout(state, onCardClick)	// układ pionowy
            }
        }
    }
}

@Composable
private fun NarrowLayout(state: CollectionUiState, onCardClick: (Long) -> Unit) {	            // telefon pionowo
    LazyColumn(	            // lista
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),	// miejsce na dole
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item { ValueSummary(state, Modifier.fillMaxWidth()) }	// wartość kolekcji
        items(state.cards, key = { it.id }) { card ->
            CardRow(card, onClick = { onCardClick(card.id) })
        }
    }
}

@Composable
private fun WideLayout(state: CollectionUiState, onCardClick: (Long) -> Unit) {	// ekran szeroki
    Row(Modifier.fillMaxSize()) {
        ValueSummary(
            state,
            Modifier
                .width(260.dp)
                .padding(16.dp)
        )
        LazyVerticalGrid(	// siatka kart
            columns = GridCells.Adaptive(minSize = 300.dp),
            contentPadding = PaddingValues(top = 16.dp, end = 16.dp, bottom = 88.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(state.cards, key = { it.id }) { card ->
                CardRow(card, onClick = { onCardClick(card.id) })
            }
        }
    }
}

@Composable
private fun ValueSummary(state: CollectionUiState, modifier: Modifier = Modifier) {	// wartość kolekcji
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("Wartość kolekcji", style = MaterialTheme.typography.labelLarge)
            Text(
                formatEur(state.totalEur),	// łączna wartość
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Kart: ${state.cardCount} (unikalnych: ${state.cards.size})",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun CardRow(card: CardEntity, onClick: () -> Unit) {	    // jeden wiersz karty na liście
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {	// otwieranie szczegółów
        Row(
            Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CardImage(
                url = cardImageUrl(card.imageUrl),
                contentDescription = card.name,
                modifier = Modifier.size(width = 60.dp, height = 84.dp)
            )
            Column(
                Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp)
            ) {
                Text(
                    card.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${card.setName ?: card.setId ?: "?"} • ${cardNumber(card.localId, card.setCardCount)}",
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                card.rarity?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    formatEur(card.priceEur),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                if (card.quantity > 1) {
                    Text("× ${card.quantity}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun SortMenu(current: SortOrder, onSelect: (SortOrder) -> Unit) {	// menu z wyborem sortowania
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {	// ikona otwiera menu
            Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = "Sortuj")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            SortOrder.entries.forEach { order ->
                DropdownMenuItem(
                    text = {
                        Text(
                            order.label,
                            fontWeight = if (order == current) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    onClick = {
                        onSelect(order)	// przekazuje wybór do viewmodelu
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun EmptyCollection(onAddClick: () -> Unit, modifier: Modifier = Modifier) {	// komunikat, gdy nie ma kart
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Kolekcja jest pusta", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            "Dodaj pierwszą kartę, a aplikacja pobierze jej aktualną cenę.",
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = onAddClick) { Text("Dodaj kartę") }
    }
}
