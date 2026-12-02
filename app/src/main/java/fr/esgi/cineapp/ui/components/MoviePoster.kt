package fr.esgi.cineapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import fr.esgi.cineapp.model.Movie
import fr.esgi.cineapp.ui.theme.CineSurfaceVariant
import fr.esgi.cineapp.util.TmdbImage

@Composable
fun MoviePoster(
    movie: Movie,
    modifier: Modifier = Modifier
) {
    val imageUrl = TmdbImage.posterUrl(movie.posterPath)

    Box(
        modifier = modifier.background(CineSurfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        if (imageUrl != null) {
            AsyncImage(
                model = imageUrl,
                contentDescription = "Affiche de ${movie.title}",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Text(
                text = "🎬",
                fontSize = 38.sp,
                color = Color.White
            )
        }
    }
}
