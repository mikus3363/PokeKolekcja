package pl.pokekolekcja.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage

@Composable
fun CardImage(	// obrazek karty używany na wszystkich ekranach
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier
) {
    val shaped = modifier.clip(RoundedCornerShape(6.dp))	// zaokrągla rogi obrazka
    if (url == null) {	    // nie ma adresu, więc pokazuje szary prostokąt z ikoną
        Box(
            modifier = shaped.background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Outlined.Style,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        AsyncImage(	    // pobiera obrazek z internetu - Coil
            model = url,
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = shaped
        )
    }
}
