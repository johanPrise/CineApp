package fr.esgi.cineapp.ui.navigation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import fr.esgi.cineapp.R
import fr.esgi.cineapp.ui.components.CineLogo

@Composable
fun NavigationDrawerContent(
    onCloseDrawer: () -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToCategories: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToFavorites: () -> Unit,
    onNavigateToWatchlist: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    ModalDrawerSheet(
        modifier = modifier.width(300.dp),
        drawerContainerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CineLogo()
                IconButton(onClick = onCloseDrawer) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.cd_close_menu),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            DrawerItem(
                icon = Icons.Outlined.Home,
                title = stringResource(R.string.menu_home),
                onClick = {
                    onCloseDrawer()
                    onNavigateToHome()
                }
            )

            DrawerItem(
                icon = Icons.Outlined.Search,
                title = stringResource(R.string.menu_search),
                onClick = {
                    onCloseDrawer()
                    onNavigateToSearch()
                }
            )

            DrawerItem(
                icon = Icons.Outlined.Category,
                title = stringResource(R.string.menu_categories),
                onClick = {
                    onCloseDrawer()
                    onNavigateToCategories()
                }
            )

            DrawerItem(
                icon = Icons.Outlined.Person,
                title = stringResource(R.string.menu_profile),
                onClick = {
                    onCloseDrawer()
                    onNavigateToProfile()
                }
            )

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
            Spacer(modifier = Modifier.height(16.dp))

            DrawerItem(
                icon = Icons.Outlined.FavoriteBorder,
                title = stringResource(R.string.profile_menu_favorites),
                onClick = {
                    onCloseDrawer()
                    onNavigateToFavorites()
                }
            )

            DrawerItem(
                icon = Icons.Outlined.BookmarkBorder,
                title = stringResource(R.string.profile_menu_watchlist),
                onClick = {
                    onCloseDrawer()
                    onNavigateToWatchlist()
                }
            )

            Spacer(modifier = Modifier.weight(1f))

            DrawerItem(
                icon = Icons.AutoMirrored.Outlined.ExitToApp,
                title = stringResource(R.string.profile_logout_button),
                onClick = {
                    onCloseDrawer()
                    onLogout()
                }
            )
        }
    }
}

@Composable
private fun DrawerItem(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}
