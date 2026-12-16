@file:OptIn(ExperimentalMaterial3Api::class)

package pl.pokekolekcja.ui.details

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.pokekolekcja.data.local.CardEntity
import pl.pokekolekcja.data.local.PriceHistoryEntity
import pl.pokekolekcja.data.local.totalValueEur
import pl.pokekolekcja.data.remote.CardDto
import pl.pokekolekcja.ui.AppViewModelProvider
import pl.pokekolekcja.ui.common.CardImage
import pl.pokekolekcja.ui.common.ChartPoint
import pl.pokekolekcja.ui.common.PriceLineChart
import pl.pokekolekcja.ui.common.formatChange
import pl.pokekolekcja.ui.common.MarketUrls
import pl.pokekolekcja.ui.common.cardImageUrl
import pl.pokekolekcja.ui.common.cardNumber
import pl.pokekolekcja.ui.common.formatDate
import pl.pokekolekcja.ui.common.formatEur

@Composable
fun CardDetailsScreen(	// ekran szczegółów jednej karty
    onBack: () -> Unit,
    viewModel: CardDetailsViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()	// pobiera stan z viewmodelu
    val isWide = LocalConfiguration.current.screenWidthDp >= 600	// czy ekran jest szeroki
    var confirmDelete by remember { mutableStateOf(false) }	// czy pokazać okienko "usunąć kartę?"

    LaunchedEffect(state.deleted) {	// po usunięciu karty wraca do poprzedniego ekranu
        if (state.deleted) onBack()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        state.card?.name ?: "",	// nazwa karty jako tytuł
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {	// strzałka wstecz
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wstecz")
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::refresh, enabled = !state.isRefreshing) {	// przycisk odświeżania ceny
                        Icon(Icons.Filled.Refresh, contentDescription = "Odśwież cenę")
                    }
                    IconButton(onClick = { confirmDelete = true }) {	// kosz, pyta o potwierdzenie
                        Icon(Icons.Filled.Delete, contentDescription = "Usuń z kolekcji")
                    }
                }
            )
        }
    ) { padding ->
        val card = state.card
        if (card == null) {	// karta się jeszcze wczytuje
            Box(
                Modifier
                    .padding(padding)
                    .fillMaxSize(),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }
        } else {
            DetailsBody(card, state, isWide, viewModel::changeQuantity, Modifier.padding(padding))	// właściwa zawartość ekranu
        }
    }

    if (confirmDelete) {	// okienko z potwierdzeniem usunięcia
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Usunąć kartę?") },
            text = { Text("Karta i cała jej historia cen zostaną usunięte z kolekcji.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    viewModel.delete()	// usuwa kartę
                }) { Text("Usuń") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Anuluj") }
            }
        )
    }
}

@Composable
private fun DetailsBody(	// układ ekranu: obrazek i informacje
    card: CardEntity,
    state: CardDetailsUiState,
    isWide: Boolean,
    onQuantityChange: (Int) -> Unit,
    modifier: Modifier
) {
    Column(modifier) {
        if (state.isRefreshing) {	// pasek ładowania w trakcie pobierania ceny
            LinearProgressIndicator(Modifier.fillMaxWidth())
        }
        if (isWide) {	// poziomo: obrazek z lewej, informacje z prawej
            Row(
                Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                CardImage(
                    url = cardImageUrl(card.imageUrl, "high"),
                    contentDescription = card.name,
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(0.716f, matchHeightConstraintsFirst = true)	// obrazek na całą wysokość z proporcjami karty
                )
                CardInfo(
                    state, onQuantityChange,
                    Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                )
            }
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CardImage(
                    url = cardImageUrl(card.imageUrl, "high"),
                    contentDescription = card.name,
                    modifier = Modifier
                        .widthIn(max = 260.dp)	// pionowo: obrazek max 260 dp szerokości
                        .fillMaxWidth()
                        .aspectRatio(0.716f)
                )
                Spacer(Modifier.height(16.dp))
                CardInfo(state, onQuantityChange, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun CardInfo(	// wszystkie informacje o karcie pod obrazkiem
    state: CardDetailsUiState,
    onQuantityChange: (Int) -> Unit,
    modifier: Modifier
) {
    val card = state.card ?: return
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column {
            Text(card.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)	// nazwa karty
            Text("${card.setName ?: "?"} • ${cardNumber(card.localId, card.setCardCount)}")	// set i numer
            card.rarity?.let {
                Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                "Dodano: ${formatDate(card.addedAt)}",	// data dodania
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        QuantityRow(card, onQuantityChange)	// zmiana liczby sztuk

        state.error?.let {	// błąd, np. brak internetu
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        PricesCard(card, state.details)	// karta z cenami

        PriceHistoryCard(state.history)	// wykres historii ceny

        MarketLinks(card, state.setCode)	// przyciski do cardmarket i ebay
    }
}

@Composable
private fun QuantityRow(card: CardEntity, onQuantityChange: (Int) -> Unit) {	// wiersz z liczbą sztuk i przyciskami - / +
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("W kolekcji:", modifier = Modifier.weight(1f))
        IconButton(onClick = { onQuantityChange(-1) }, enabled = card.quantity > 1) {	// odejmuje sztukę, nie mniej niż 1
            Icon(Icons.Filled.Remove, contentDescription = "Mniej")
        }
        Text("${card.quantity} szt.", style = MaterialTheme.typography.titleMedium)
        IconButton(onClick = { onQuantityChange(+1) }) {	// dodaje sztukę
            Icon(Icons.Filled.Add, contentDescription = "Więcej")
        }
    }
}

@Composable
private fun PricesCard(card: CardEntity, details: CardDto?) {	// karta z cenami z cardmarket
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Ceny", style = MaterialTheme.typography.titleMedium)
            Text(
                formatEur(card.priceEur),	// główna cena zapisana w bazie
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            if (card.quantity > 1) {	// wartość wszystkich sztuk
                Text("Razem za ${card.quantity} szt.: ${formatEur(card.totalValueEur())}")
            }
            Text(
                "Aktualizacja: ${formatDate(card.priceUpdatedAt)}",	// kiedy ostatnio pobrano cenę
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val cm = details?.pricing?.cardmarket	// ceny z cardmarket (tylko z internetem)
            if (cm != null) {
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                Text("Cardmarket (EUR)", fontWeight = FontWeight.SemiBold)
                PriceLine("Trend", formatEur(cm.trend ?: cm.trendHolo))	// jak nie ma zwykłej ceny, bierze holo
                PriceLine("Średnia", formatEur(cm.avg ?: cm.avgHolo))
                PriceLine("Najniższa", formatEur(cm.low ?: cm.lowHolo))
                PriceLine("Średnia 7 dni", formatEur(cm.avg7 ?: cm.avg7Holo))
                PriceLine("Średnia 30 dni", formatEur(cm.avg30 ?: cm.avg30Holo))
                ChangeLine("Trend vs średnia 7 dni", cm.trend ?: cm.trendHolo, cm.avg7 ?: cm.avg7Holo)	// zmiana ceny względem ostatniego tygodnia
                ChangeLine("Trend vs średnia 30 dni", cm.trend ?: cm.trendHolo, cm.avg30 ?: cm.avg30Holo)	// zmiana ceny względem ostatniego miesiąca
            }
            if (details != null && cm == null) {	// karta bez ceny na cardmarket
                Text(
                    "Ta karta nie jest notowana na Cardmarket.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun ChangeLine(label: String, current: Double?, base: Double?) {	// wiersz ze zmianą ceny w procentach
    if (current == null || base == null || base == 0.0) return
    PriceLine(label, formatChange((current - base) / base * 100))	// liczy procent zmiany
}

@Composable
private fun PriceLine(label: String, value: String) {	// wiersz: opis z lewej, wartość z prawej
    Row(Modifier.fillMaxWidth()) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun PriceHistoryCard(history: List<PriceHistoryEntity>) {	// wykres historii ceny i 5 ostatnich odczytów
    val points = history.mapNotNull { e -> e.priceEur?.let { ChartPoint(e.recordedAt, it) } }	// zamienia historię na punkty wykresu
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Historia ceny (Cardmarket, EUR)", style = MaterialTheme.typography.titleMedium)
            if (points.size >= 2) {	// podpowiedź tylko, gdy jest wykres
                Text(
                    "Dotknij wykresu albo przesuń palcem, aby zobaczyć wartość z danego dnia.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            PriceLineChart(	// nasz wykres liniowy
                points = points,
                formatValue = ::formatEur,
                emptyText = "Za mało odczytów do wykresu",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .padding(top = 8.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text("Ostatnie odczyty (${history.size})", style = MaterialTheme.typography.titleSmall)
            if (history.isEmpty()) {
                Text("Brak zapisanych odczytów.", style = MaterialTheme.typography.bodySmall)
            }
            history.asReversed().take(5).forEach { entry ->	// 5 ostatnich odczytów od najnowszego
                PriceLine(formatDate(entry.recordedAt), formatEur(entry.priceEur))
            }
        }
    }
}

@Composable
private fun MarketLinks(card: CardEntity, setCode: String?) {	// przyciski otwierające cardmarket i ebay
    val context = LocalContext.current	// potrzebny do uruchomienia przeglądarki

    fun open(url: String) {	// otwiera link w przeglądarce
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))	// intent: otwórz adres w przeglądarce
        } catch (e: ActivityNotFoundException) {	// nie ma przeglądarki, pokazuje toast
            Toast.makeText(context, "Brak aplikacji do otwarcia linku", Toast.LENGTH_SHORT).show()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { open(MarketUrls.cardmarket(card, setCode)) }) {	// szuka karty na cardmarket
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Cardmarket")
            }
            OutlinedButton(onClick = { open(MarketUrls.ebay(card)) }) {	// szuka karty na ebay
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("eBay")
            }
        }
        Text(
            "Cardmarket szuka: ${MarketUrls.cardmarketQuery(card, setCode)}\n" +	// pokazuje, czego szukają linki
                "eBay szuka: ${MarketUrls.ebayQuery(card)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
