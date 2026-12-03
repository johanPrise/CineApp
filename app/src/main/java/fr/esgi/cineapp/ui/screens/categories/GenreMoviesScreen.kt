
package fr.esgi.cineapp.ui.screens.categories

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import fr.esgi.cineapp.model.Movie
import fr.esgi.cineapp.ui.components.MoviePoster
import fr.esgi.cineapp.ui.theme.CineBackground
import fr.esgi.cineapp.ui.theme.CinePrimary
import fr.esgi.cineapp.ui.theme.CineTextPrimary
import fr.esgi.cineapp.ui.theme.CineTextSecondary
import fr.esgi.cineapp.viewmodel.CategoriesViewModel

@Composable
fun GenreMoviesScreen(
    genreId: Int,
    genreName: String,
    viewModel: CategoriesViewModel,
    modifier: Modifier = Modifier,
    onMovieClick: (Int) -> Unit = {}
) {
    val moviesFlow = remember(genreId) {
        viewModel.getMoviesByGenre(genreId)
    }

    val movies = moviesFlow.collectAsLazyPagingItems()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CineBackground)
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = genreName,
            color = CineTextPrimary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 24.dp, bottom = 16.dp)
        )

        when {
            movies.loadState.refresh is LoadState.Loading -> {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    color = CinePrimary
                )
            }

            movies.loadState.refresh is LoadState.Error -> {
                Text(
                    text = "Impossible de charger les films.",
                    color = Color.White
                )
            }

            movies.itemCount == 0 &&
                    movies.loadState.refresh is LoadState.NotLoading -> {
                Text(
                    text = "Aucun film trouvé.",
                    color = CineTextSecondary
                )
            }

            else -> {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(count = movies.itemCount) { index ->
                        val movie = movies[index]

                        if (movie != null) {
                            GenreMovieCard(
                                movie = movie,
                                onClick = { onMovieClick(movie.id) }
                            )
                        }
                    }

                    if (movies.loadState.append is LoadState.Loading) {
                        item {
                            CircularProgressIndicator(
                                color = CinePrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GenreMovieCard(
    movie: Movie,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        MoviePoster(
            movie = movie,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
        )

        Text(
            text = movie.title,
            color = CineTextPrimary,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            modifier = Modifier.padding(top = 8.dp)
        )

        Text(
            text = "★ ${String.format("%.1f", movie.voteAverage)}",
            color = CineTextSecondary,
            modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
        )
    }
}
