package io.github.kalikylee.gaminghub.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.kalikylee.gaminghub.R
import io.github.kalikylee.gaminghub.data.covers.CoverPaths
import io.github.kalikylee.gaminghub.domain.classify.ProvenanceBadge
import io.github.kalikylee.gaminghub.domain.classify.provenanceOf
import io.github.kalikylee.gaminghub.domain.model.Game

/**
 * Capa de um jogo. Ordem de preferência: a capa escolhida pelo usuário, o ícone do
 * app associado (lido do Android) e, por último, a inicial do nome.
 */
@Composable
fun CoverImage(
    coverPath: String?,
    packageName: String?,
    name: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val coverFile = remember(coverPath) {
        coverPath?.let { CoverPaths.resolve(context.filesDir, it) }?.takeIf { it.exists() }
    }
    val initial: @Composable () -> Unit = {
        Text(
            text = name.trim().firstOrNull()?.uppercase() ?: "?",
            style = MaterialTheme.typography.displayMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            textAlign = TextAlign.Center,
        )
    }
    val background = if (coverFile == null) {
        Modifier.background(
            Brush.verticalGradient(
                listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.surfaceContainerHigh),
            ),
        )
    } else {
        Modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest)
    }
    Box(modifier.then(background), contentAlignment = Alignment.Center) {
        when {
            coverFile != null -> AsyncImage(
                model = coverFile,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            packageName != null -> AppIconImage(
                packageName = packageName,
                modifier = Modifier.fillMaxSize(0.5f),
                fallback = initial,
            )
            else -> initial()
        }
    }
}

@Composable
fun GameCover(game: Game, modifier: Modifier = Modifier) =
    CoverImage(game.coverPath, game.packageName, game.name, modifier)

/** Cartão de jogo da grade da biblioteca e das prateleiras do Início. */
@Composable
fun GameTile(
    game: Game,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onToggleFavorite: (() -> Unit)? = null,
    /** Selo já verificado. Enquanto não chega, mostra o selo conservador (sem verificação). */
    badge: ProvenanceBadge? = null,
) {
    Card(onClick = onClick, modifier = modifier, shape = MaterialTheme.shapes.large) {
        Box {
            GameCover(game, Modifier.fillMaxWidth().aspectRatio(3f / 4f))
            ProvenanceChip(
                badge = badge ?: provenanceOf(game).badge,
                compact = true,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp),
            )
            FavoriteMark(
                favorite = game.isFavorite,
                onToggle = onToggleFavorite,
                modifier = Modifier.align(Alignment.TopEnd).padding(4.dp),
            )
        }
        Text(
            text = game.name,
            style = MaterialTheme.typography.titleSmall,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        )
    }
}

@Composable
private fun FavoriteMark(favorite: Boolean, onToggle: (() -> Unit)?, modifier: Modifier) {
    // Sem ação (prateleiras do Início): só mostra a estrela quando for favorito.
    if (onToggle == null && !favorite) return
    val icon = painterResource(if (favorite) R.drawable.ic_star else R.drawable.ic_star_border)
    val tint = if (favorite) MaterialTheme.colorScheme.tertiary else Color.White
    val description = stringResource(if (favorite) R.string.favorite_remove else R.string.favorite_add)
    Surface(modifier = modifier, shape = CircleShape, color = Color.Black.copy(alpha = 0.5f)) {
        if (onToggle != null) {
            IconButton(onClick = onToggle) { Icon(icon, contentDescription = description, tint = tint) }
        } else {
            Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.padding(8.dp))
        }
    }
}

@Composable
fun ClippedCover(game: Game, modifier: Modifier = Modifier) {
    GameCover(game, modifier.clip(MaterialTheme.shapes.large))
}
