package com.unicauca.turinauta.feature.collection

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.SubcomposeAsyncImage
import com.unicauca.turinauta.core.designsystem.DeepTeal
import com.unicauca.turinauta.core.designsystem.PlaceIllustration
import com.unicauca.turinauta.core.designsystem.PureWhite
import com.unicauca.turinauta.core.designsystem.SlateDark
import com.unicauca.turinauta.core.designsystem.SlateMedium
import com.unicauca.turinauta.core.designsystem.SubtleOutline
import com.unicauca.turinauta.core.designsystem.TurinautaBackTopBar
import com.unicauca.turinauta.core.designsystem.TurinautaDimens
import com.unicauca.turinauta.core.designsystem.TurinautaTheme
import com.unicauca.turinauta.core.designsystem.WarmIvory
import com.unicauca.turinauta.core.model.RewardBadge
import com.unicauca.turinauta.core.network.SupabaseConfig

private data class EarnedStampItem(val badge: RewardBadge, val collectionName: String)

@Composable
fun MyStampsRoute(
    viewModel: CollectionViewModel,
    onBackClick: () -> Unit,
    onStampClick: (String) -> Unit,
    onExploreClick: () -> Unit,
    onSignInClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    MyStampsScreen(
        uiState = uiState,
        onBackClick = onBackClick,
        onStampClick = onStampClick,
        onExploreClick = onExploreClick,
        onSignInClick = onSignInClick,
        onRetryClick = viewModel::refresh,
        modifier = modifier,
    )
}

@Composable
fun MyStampsScreen(
    uiState: CollectionUiState,
    onBackClick: () -> Unit,
    onStampClick: (String) -> Unit,
    onExploreClick: () -> Unit,
    onSignInClick: () -> Unit,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val stamps = remember(uiState.collections) {
        uiState.collections.sortedBy { it.sortOrder }
            .flatMap { collection ->
                collection.stamps.filter { it.isEarned }
                    .map { EarnedStampItem(it, collection.name) }
            }
            .distinctBy { it.badge.id }
            .sortedWith(compareByDescending<EarnedStampItem> { it.badge.earnedAtMillis ?: 0L }
                .thenBy { it.badge.title })
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = WarmIvory,
        topBar = { TurinautaBackTopBar("Mis sellos", onBackClick) },
    ) { innerPadding ->
        when {
            !uiState.isAuthenticated -> MyStampsMessage(
                title = "Inicia sesión para ver tus sellos",
                message = "Tus sellos obtenidos se guardan en tu cuenta.",
                actionLabel = "Iniciar sesión con Google",
                onActionClick = onSignInClick,
                modifier = Modifier.padding(innerPadding),
            )

            uiState.isLoading -> Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator(color = DeepTeal) }

            uiState.errorMessage != null && uiState.collections.isEmpty() -> MyStampsMessage(
                title = "No pudimos cargar tus sellos",
                message = uiState.errorMessage,
                actionLabel = "Reintentar",
                onActionClick = onRetryClick,
                modifier = Modifier.padding(innerPadding),
            )

            stamps.isEmpty() -> MyStampsMessage(
                title = "Aún no tienes sellos",
                message = "Explora lugares y registra una visita para obtener el primero.",
                actionLabel = "Explorar lugares",
                onActionClick = onExploreClick,
                modifier = Modifier.padding(innerPadding),
            )

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentPadding = PaddingValues(
                    start = TurinautaDimens.ScreenHorizontalPadding,
                    end = TurinautaDimens.ScreenHorizontalPadding,
                    top = 8.dp,
                    bottom = 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Text(
                        text = "${stamps.size} ${if (stamps.size == 1) "sello obtenido" else "sellos obtenidos"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateMedium,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }
                items(stamps, key = { it.badge.id }) { item ->
                    EarnedStampCard(item, onClick = { onStampClick(item.badge.id) })
                }
            }
        }
    }
}

@Composable
private fun EarnedStampCard(item: EarnedStampItem, onClick: () -> Unit) {
    val shape = RoundedCornerShape(TurinautaDimens.CardCornerRadius)
    val imageUrl = remember(item.badge.imagePath) {
        SupabaseConfig.resolvePublicMediaUrl(item.badge.imagePath)
    }
    Surface(
        color = PureWhite,
        shape = shape,
        modifier = Modifier.fillMaxWidth()
            .border(TurinautaDimens.CardBorderWidth, SubtleOutline, shape)
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (imageUrl == null) {
                PlaceIllustration(item.badge.illustrationKey, size = 72.dp, cornerRadius = 14.dp)
            } else {
                SubcomposeAsyncImage(
                    model = imageUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    loading = { PlaceIllustration(item.badge.illustrationKey, size = 72.dp, cornerRadius = 14.dp) },
                    error = { PlaceIllustration(item.badge.illustrationKey, size = 72.dp, cornerRadius = 14.dp) },
                    modifier = Modifier.size(72.dp).clip(RoundedCornerShape(14.dp)),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(item.badge.title, style = MaterialTheme.typography.titleMedium, color = SlateDark)
                Text(item.collectionName, style = MaterialTheme.typography.bodySmall, color = SlateMedium)
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = SlateMedium)
        }
    }
}

@Composable
private fun MyStampsMessage(
    title: String,
    message: String,
    actionLabel: String,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = SlateDark)
        Text(message, style = MaterialTheme.typography.bodyMedium, color = SlateMedium,
            modifier = Modifier.padding(top = 8.dp, bottom = 16.dp))
        Button(onClick = onActionClick) { Text(actionLabel) }
    }
}

@Preview(showBackground = true)
@Composable
private fun MyStampsPreview() {
    TurinautaTheme {
        MyStampsScreen(
            uiState = CollectionUiState(isAuthenticated = true, isLoading = false),
            onBackClick = {}, onStampClick = {}, onExploreClick = {},
            onSignInClick = {}, onRetryClick = {},
        )
    }
}
