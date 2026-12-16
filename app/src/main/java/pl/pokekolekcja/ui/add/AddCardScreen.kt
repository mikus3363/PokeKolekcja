@file:OptIn(ExperimentalMaterial3Api::class)

package pl.pokekolekcja.ui.add

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.pokekolekcja.data.remote.CardBriefDto
import pl.pokekolekcja.data.remote.bestEur
import pl.pokekolekcja.ui.AppViewModelProvider
import pl.pokekolekcja.ui.common.CardImage
import pl.pokekolekcja.ui.common.cardImageUrl
import pl.pokekolekcja.ui.common.cardNumber
import pl.pokekolekcja.ui.common.formatEur

@Composable
fun AddCardScreen(	        // ekran dodawania karty
    onCardAdded: (Long) -> Unit,
    viewModel: AddCardViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isWide = LocalConfiguration.current.screenWidthDp >= 600

    LaunchedEffect(state.addedCardId) {	// gdy karta została dodana
        state.addedCardId?.let { id ->
            viewModel.onAddedHandled()
            onCardAdded(id)
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("Dodaj kartę") }) }) { padding ->	// górny pasek z tytułem
        if (isWide) {
            Row(
                Modifier
                    .padding(padding)
                    .fillMaxSize()
            ) {
                SearchForm(
                    state, viewModel,
                    Modifier
                        .width(320.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                )
                SearchResults(state, viewModel::openPreview, Modifier.weight(1f))
            }
        } else {
            Column(
                Modifier
                    .padding(padding)
                    .fillMaxSize()
            ) {
                SearchForm(state, viewModel, Modifier.padding(16.dp))
                SearchResults(state, viewModel::openPreview, Modifier.weight(1f))
            }
        }
    }

    state.preview?.let { preview ->	// jak wybrano kartę, pokazuje okienko podglądu
        PreviewDialog(
            preview = preview,
            onAdd = viewModel::addPreviewedCard,
            onDismiss = viewModel::closePreview
        )
    }
}

@Composable
private fun SearchForm(state: AddCardUiState, viewModel: AddCardViewModel, modifier: Modifier) {	// formularz
    val focusManager = LocalFocusManager.current	// do chowania klawiatury
    val doSearch = {	// chowa klawiaturę i szuka
        focusManager.clearFocus()
        viewModel.search()
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) {	// przycisk skanera
            Icon(Icons.Filled.CameraAlt, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Skanuj aparatem (wkrótce)")
        }
        Text(
            "Albo wpisz dane z karty: nazwę z góry karty i numer z dolnego rogu.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = state.name,	                                            // pole z nazwą karty
            onValueChange = viewModel::onNameChange,
            label = { Text("Nazwa karty") },
            placeholder = { Text("np. Pikachu") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),	// enter przechodzi do pola numeru
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = state.number,	// pole z numerem karty
            onValueChange = viewModel::onNumberChange,
            label = { Text("Numer (opcjonalnie)") },
            placeholder = { Text("np. 136/189") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { doSearch() }),	// enter na klawiaturze szuka
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = doSearch,
            enabled = !state.isSearching,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.Search, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Szukaj w TCGdex")
        }
        state.error?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        if (state.numberMatched == false) {	// numer nie pasował
            Text(
                "Nie znaleziono karty o tym numerze - pokazuję wszystkie wyniki dla nazwy.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.tertiary
            )
        }
    }
}

@Composable
private fun SearchResults(	// siatka z wynikami wyszukiwania
    state: AddCardUiState,
    onSelect: (CardBriefDto) -> Unit,
    modifier: Modifier
) {
    Box(modifier.fillMaxWidth()) {
        when {
            state.isSearching -> CircularProgressIndicator(Modifier.align(Alignment.Center))
            state.hasSearched && state.results.isEmpty() -> Text(
                "Brak wyników. Sprawdź pisownię nazwy (po angielsku).",
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
                textAlign = TextAlign.Center
            )
            else -> LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 110.dp),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.results, key = { it.id }) { card ->
                    Card(
                        onClick = { onSelect(card) },	// otwiera podgląd karty
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        CardImage(
                            url = cardImageUrl(card.image),
                            contentDescription = card.name,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.716f)
                                .padding(4.dp)
                        )
                        Text(
                            card.id,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewDialog(	// podgląd karty przed dodaniem
    preview: PreviewState,
    onAdd: () -> Unit,
    onDismiss: () -> Unit
) {
    val details = preview.details
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(details?.name ?: preview.brief.name ?: preview.brief.id) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CardImage(
                    url = cardImageUrl(preview.brief.image, "high"),
                    contentDescription = preview.brief.name,
                    modifier = Modifier.size(width = 180.dp, height = 251.dp)
                )
                Spacer(Modifier.height(12.dp))
                when {
                    preview.isLoading -> CircularProgressIndicator()
                    details != null -> {
                        Text(
                            "${details.cardSet?.name ?: "?"} • " +
                                cardNumber(details.localId ?: "?", details.cardSet?.cardCount?.official)
                        )
                        details.rarity?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Cardmarket: ${formatEur(details.pricing?.cardmarket?.bestEur())}",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
                preview.error?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onAdd,
                enabled = details != null && !preview.isAdding	// aktywny dopiero po wczytaniu danych
            ) {
                Text(if (preview.isAdding) "Dodawanie…" else "Dodaj do kolekcji")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Anuluj") }	// zamyka okienko bez dodawania
        }
    )
}
