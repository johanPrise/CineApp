package fr.esgi.cineapp.ui.screens.details

import android.content.Intent
import androidx.core.net.toUri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import fr.esgi.cineapp.data.mapper.bestTrailer
import fr.esgi.cineapp.viewmodel.DetailsViewModel
import fr.esgi.cineapp.util.TmdbImage

@Composable
fun DetailsScreen(
    movieId: Int,
    viewModel: DetailsViewModel,
    modifier: Modifier = Modifier
) {
    val movie by viewModel.movie.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val isFavorite by viewModel.isFavorite.collectAsStateWithLifecycle()
    val isInWatchlist by viewModel.isInWatchlist.collectAsStateWithLifecycle()
    val isWatched by viewModel.isWatched.collectAsStateWithLifecycle()
    val watchedSyncErrorRes by viewModel.watchedSyncErrorRes.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(movieId) {
        viewModel.loadMovieDetails(movieId)
    }

    val watchedSyncErrorText = watchedSyncErrorRes?.let { stringResource(it) }
    LaunchedEffect(watchedSyncErrorText) {
        if (watchedSyncErrorText != null) {
            snackbarHostState.showSnackbar(
                message = watchedSyncErrorText,
                withDismissAction = true
            )
            viewModel.dismissWatchedSyncError()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.Center
        ) {
        when {
            isLoading -> CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)

            error != null -> Text(
                text = error ?: "Une erreur est survenue.",
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(24.dp)
            )

            movie == null -> Text(
                text = "Aucun film à afficher.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            else -> {
                val currentMovie = movie!!

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    val backdropUrl = TmdbImage.backdropUrl(
                        currentMovie.backdropPath
                    )

                    if (backdropUrl != null) {
                        AsyncImage(
                            model = backdropUrl,
                            contentDescription = "Image de ${currentMovie.title}",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp),
                            contentScale = ContentScale.Crop
                        )
                    }



                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {


                        Text(
                            text = currentMovie.title,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            currentMovie.releaseDate?.take(4)?.let {
                                Text(
                                    text = it,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            val locale = LocalConfiguration.current.locales[0]
                            Text(
                                text = "★ ${
                                    String.format(locale, "%.1f", currentMovie.voteAverage)
                                } / 10",
                                color = MaterialTheme.colorScheme.tertiary,
                                fontWeight = FontWeight.Bold
                            )

                            currentMovie.runtime?.let {
                                Text(
                                    text = "$it min",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Button(
                            onClick = { viewModel.toggleFavorite() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (isFavorite) {
                                    "♥ Retirer des favoris"
                                } else {
                                    "♡ Ajouter aux favoris"
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Button(
                            onClick = { viewModel.toggleWatchlist() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (isInWatchlist) {
                                    "✓ Retirer de ma Watchlist"
                                } else {
                                    "＋ Ajouter à ma Watchlist"
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Button(
                            onClick = { viewModel.toggleWatched() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (isWatched) {
                                    "✓ Retirer des films vus"
                                } else {
                                    "✓ Marquer comme vu"
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Text(
                            text = "Synopsis",
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = currentMovie.overview.ifBlank {
                                "Aucun synopsis disponible."
                            },
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 22.sp
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        if (currentMovie.genres.isNotEmpty()) {
                            Text(
                                text = "Genres",
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = currentMovie.genres.joinToString(" • ") {
                                    it.name
                                },
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        val trailer = currentMovie.videos.bestTrailer()

                        if (trailer != null) {
                            val context = LocalContext.current

                            Button(
                                onClick = {
                                    val intent = Intent(
                                        Intent.ACTION_VIEW,
                                        trailer.youtubeUrl.toUri()
                                    )
                                    context.startActivity(intent)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("▶  Voir la bande-annonce")
                            }
                        }
                    }

                }
            }
        }
        }
    }
}
