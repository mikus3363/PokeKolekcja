@file:OptIn(ExperimentalMaterial3Api::class)

package pl.pokekolekcja.ui.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.pokekolekcja.data.local.CardEntity
import java.util.Locale
import pl.pokekolekcja.ui.AppViewModelProvider
import pl.pokekolekcja.ui.common.CardImage
import pl.pokekolekcja.ui.common.ChartPoint
import pl.pokekolekcja.ui.common.PriceLineChart
import pl.pokekolekcja.ui.common.cardImageUrl
import pl.pokekolekcja.ui.common.formatEur
import pl.pokekolekcja.ui.common.formatPln

@Composable
fun StatsScreen(	// ekran statystyk kolekcji
    onCardClick: (Long) -> Unit,
    viewModel: StatsViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()	// pobiera stan z viewmodelu

    Scaffold(topBar = { TopAppBar(title = { Text("Statystyki") }) }) { padding ->
        Box(
            Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            when {
                state.isLoading -> CircularProgressIndicator(Modifier.align(Alignment.Center))	// kółko ładowania
                state.totalCards == 0 -> Text(	// pusta kolekcja
                    "Dodaj karty, aby zobaczyć statystyki.",
                    modifier = Modifier.align(Alignment.Center)
                )
                else -> LazyVerticalGrid(	// siatka kafelków i sekcji
                    columns = GridCells.Adaptive(minSize = 160.dp),	// pionowo 2 kafelki w rzędzie, poziomo więcej
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item { StatTile("Wartość (EUR)", formatEur(state.totalEur), "wg Cardmarket") }	// wartość kolekcji w euro
                    item {
                        StatTile(
                            "Wartość (PLN)",	// wartość w złotówkach po kursie nbp
                            formatPln(state.totalPln),
                            state.eurRate?.let {
                                "kurs NBP ${String.format(Locale.forLanguageTag("pl-PL"), "%.4f", it.plnPerEur)}"	// kurs z 4 miejscami po przecinku
                            } ?: "brak kursu - połącz z internetem"	// nie ma jeszcze kursu
                        )
                    }
                    item { StatTile("Liczba kart", state.totalCards.toString()) }	// wszystkie sztuki
                    item { StatTile("Unikalne karty", state.uniqueCards.toString()) }	// różne karty

                    fullWidth { ValueHistorySection(state.valueHistory) }	// wykres wartości kolekcji na całą szerokość

                    fullWidth { SectionTitle("Najcenniejsze karty") }
                    state.mostValuable.forEach { card ->	// 5 najdroższych kart, kliknięcie otwiera szczegóły
                        fullWidth { ValuableCardRow(card, onClick = { onCardClick(card.id) }) }
                    }

                    fullWidth { GroupSection("Karty według setów", state.bySet) }	// ile kart z każdego setu
                    fullWidth { GroupSection("Karty według rzadkości", state.byRarity) }	// ile kart każdej rzadkości
                }
            }
        }
    }
}

private fun LazyGridScope.fullWidth(content: @Composable () -> Unit) {	// element siatki na całą szerokość
    item(span = { GridItemSpan(maxLineSpan) }) { content() }
}

@Composable
private fun StatTile(label: String, value: String, caption: String? = null) {	// kafelek: opis, wartość i mały podpis
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        )
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            caption?.let { Text(it, style = MaterialTheme.typography.labelSmall) }	// podpis tylko, jeśli jest
        }
    }
}

@Composable
private fun ValueHistorySection(points: List<ChartPoint>) {	// karta z wykresem wartości kolekcji
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Wartość kolekcji w czasie (EUR)", style = MaterialTheme.typography.titleMedium)
            Text(
                "Obejmuje zmiany cen i dodawanie kart. Dotknij wykresu, aby zobaczyć wartość.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            PriceLineChart(	// nasz wykres liniowy
                points = points,
                formatValue = ::formatEur,
                emptyText = "Za mało odczytów do wykresu",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .padding(top = 8.dp)
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {	// nagłówek sekcji
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 8.dp)
    )
}

@Composable
private fun ValuableCardRow(card: CardEntity, onClick: () -> Unit) {	// wiersz z jedną z najdroższych kart
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            CardImage(
                url = cardImageUrl(card.imageUrl),
                contentDescription = card.name,
                modifier = Modifier.size(width = 40.dp, height = 56.dp)
            )
            Text(
                card.name,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(formatEur(card.priceEur), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun GroupSection(title: String, groups: List<GroupStat>) {	// lista grup z poziomymi paskami
    val max = groups.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1	// największa grupa, do niej porównujemy paski
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            groups.forEach { group ->
                Column {
                    Row {
                        Text(
                            group.label,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${group.count} szt. • ${formatEur(group.valueEur)}",	// ile sztuk i za ile
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    LinearProgressIndicator(
                        progress = { group.count.toFloat() / max },	// długość paska względem największej grupy
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                    )
                }
            }
        }
    }
}
