package fr.esgi.cineapp.ui.screens.watched

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.esgi.cineapp.data.database.MovieEntity
import fr.esgi.cineapp.model.Movie
import fr.esgi.cineapp.ui.components.MoviePoster
import fr.esgi.cineapp.viewmodel.WatchedViewModel

@Composable
fun WatchedScreen(
    viewModel: WatchedViewModel,
    onMovieClick: (Int) -> Unit = {}
) {
    val watchedMovies by viewModel.watchedMovies.collectAsStateWithLifecycle()
    val syncErrorRes by viewModel.syncErrorRes.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val syncErrorText = syncErrorRes?.let { stringResource(it) }
    LaunchedEffect(syncErrorText) {
        if (syncErrorText != null) {
            snackbarHostState.showSnackbar(
                message = syncErrorText,
                withDismissAction = true
            )
            viewModel.dismissSyncError()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = "Mes films vus",
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(vertical = 20.dp)
            )

            if (watchedMovies.isEmpty()) {
                Text(
                    text = "Tu n'as pas encore marqué de films comme vus.",
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 24.dp)
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(
                        items = watchedMovies,
                        key = { it.movieId }
                    ) { movie ->
                        WatchedMovieCard(
                            movie = movie.toMovie(),
                            onClick = { onMovieClick(movie.movieId) },
                            onRemove = {
                                viewModel.removeFromWatched(movie.movieId)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WatchedMovieCard(
    movie: Movie,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column {
            MoviePoster(
                movie = movie,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
            )

            Text(
                text = movie.title,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(
                    start = 8.dp,
                    end = 8.dp,
                    top = 8.dp
                ),
                maxLines = 2
            )

            Text(
                text = movie.releaseDate?.take(4) ?: "Année inconnue",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            TextButton(
                onClick = onRemove,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Retirer des films vus",
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 12.sp
                )
            }
        }
    }
}

private fun MovieEntity.toMovie() = Movie(
    id = movieId,
    title = title,
    posterPath = posterPath,
    releaseDate = releaseDate,
    voteAverage = voteAverage
)
