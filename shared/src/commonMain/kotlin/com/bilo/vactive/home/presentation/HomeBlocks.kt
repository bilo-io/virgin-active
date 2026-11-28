package com.bilo.vactive.home.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bilo.vactive.home.domain.HomeAction
import com.bilo.vactive.home.domain.HomeBlock
import com.bilo.vactive.home.domain.Tile
import com.bilo.vactive.resources.Res
import com.bilo.vactive.resources.home_club_hours_today
import com.bilo.vactive.resources.home_view_all
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

private val ScreenPadding = 16.dp
private val TileWidth = 168.dp

@Composable
internal fun GreetingBlock(
    block: HomeBlock.Greeting,
    modifier: Modifier = Modifier,
) {
    Text(
        text = block.title,
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        modifier = modifier.padding(horizontal = ScreenPadding),
    )
}

@Composable
internal fun HeroBlock(
    block: HomeBlock.Hero,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shape = MaterialTheme.shapes.large,
        modifier = modifier.padding(horizontal = ScreenPadding).fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(block.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            block.subtitle?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        }
    }
}

@Composable
internal fun MyClubBlock(
    block: HomeBlock.MyClub,
    modifier: Modifier = Modifier,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = modifier.padding(horizontal = ScreenPadding).fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(block.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            block.addressLine?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            block.openingHoursToday?.let {
                Text(
                    stringResource(Res.string.home_club_hours_today, it),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            block.phoneNumber?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
internal fun ClassCarouselBlock(
    block: HomeBlock.ClassCarousel,
    now: Instant,
    onAction: (HomeAction?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.testTag("home.carousel"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(start = ScreenPadding, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionTitle(block.title, Modifier.weight(1f))
            if (block.viewAll != null) {
                TextButton(onClick = { onAction(block.viewAll) }) { Text(stringResource(Res.string.home_view_all)) }
            }
        }
        TileRow(block.items, now, interactive = true, onAction = onAction)
    }
}

@Composable
internal fun RewardsBlock(
    block: HomeBlock.Rewards,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(block.title, Modifier.padding(horizontal = ScreenPadding))
        TileRow(block.items, now = null, interactive = false, onAction = {})
    }
}

@Composable
internal fun GoalsBlock(
    block: HomeBlock.Goals,
    modifier: Modifier = Modifier,
) {
    Column(modifier.padding(horizontal = ScreenPadding), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(block.title)
        block.items.forEach { tile ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TileIcon(tile.imageRef)
                    Column(Modifier.weight(1f)) {
                        Text(tile.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        tile.subtitle?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    }
                    tile.badge?.let { Badge(it) }
                }
            }
        }
    }
}

@Composable
internal fun PromotionBlock(
    block: HomeBlock.Promotion,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shape = MaterialTheme.shapes.large,
        modifier = modifier.padding(horizontal = ScreenPadding).fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Icon(painterResource(imageResFor(block.imageRef)), contentDescription = null, Modifier.size(40.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(block.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                block.subtitle?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            }
        }
    }
}

@Composable
private fun SectionTitle(
    title: String?,
    modifier: Modifier = Modifier,
) {
    if (title != null) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = modifier)
    }
}

@Composable
private fun TileRow(
    tiles: List<Tile>,
    now: Instant?,
    interactive: Boolean,
    onAction: (HomeAction?) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = ScreenPadding),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(tiles, key = { it.id }) { tile ->
            TileCard(tile, past = now != null && tile.isPast(now), interactive = interactive, onAction = onAction)
        }
    }
}

/** A tile with a `null` action (or in a non-interactive block) is a plain card: no click, no ripple. */
@Composable
private fun TileCard(
    tile: Tile,
    past: Boolean,
    interactive: Boolean,
    onAction: (HomeAction?) -> Unit,
) {
    val modifier = Modifier.width(TileWidth).alpha(if (past) 0.5f else 1f).testTag("tile.${tile.id}")
    val colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    val content: @Composable () -> Unit = { TileContent(tile, showActionLabel = interactive && tile.action != null) }
    if (interactive && tile.action != null) {
        Card(onClick = { onAction(tile.action) }, colors = colors, modifier = modifier) { content() }
    } else {
        Card(colors = colors, modifier = modifier) { content() }
    }
}

@Composable
private fun TileContent(
    tile: Tile,
    showActionLabel: Boolean,
) {
    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TileIcon(tile.imageRef)
            tile.badge?.let { Badge(it) }
        }
        tile.startsAt?.let {
            Text(
                it.displayLabel(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Text(
            tile.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        tile.subtitle?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (showActionLabel) {
            tile.actionLabel?.let {
                Text(it, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun TileIcon(imageRef: String?) {
    Box(
        Modifier.size(40.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.background, modifier = Modifier.size(40.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painterResource(imageResFor(imageRef)),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

@Composable
private fun Badge(text: String) {
    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = CircleShape) {
        Text(
            text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}
