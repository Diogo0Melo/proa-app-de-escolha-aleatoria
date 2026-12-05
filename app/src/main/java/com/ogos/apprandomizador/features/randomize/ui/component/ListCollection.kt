package com.ogos.apprandomizador.features.randomize.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ogos.apprandomizador.R
import com.ogos.apprandomizador.core.entropy.SystemWallClock
import com.ogos.apprandomizador.core.entropy.WallClock
import com.ogos.apprandomizador.core.model.ItemList
import com.ogos.apprandomizador.core.model.ListVisibility
import com.ogos.apprandomizador.core.ui.format.ColorUtils
import com.ogos.apprandomizador.core.ui.format.TimeAgoFormatter
import com.ogos.apprandomizador.core.ui.navigation.NavigationSharedKey
import com.ogos.apprandomizador.core.ui.navigation.navigationSharedContainer

private const val MAX_STACK_SLICES = 6
private const val COLLAPSED_WITH_MORE_SLICES = 5

@Composable
fun ListCollection(
    onNavigateToActive: (index: Long) -> Unit,
    modifier: Modifier = Modifier,
    allItemsList: List<ItemList>,
    onEdit: (Long) -> Unit = {},
    wallClock: WallClock = SystemWallClock,
    bottomContentPadding: Dp = 0.dp,
    mode: ListVisibility = ListVisibility.DRAW
) {
    val now = remember(allItemsList) { wallClock.now() }
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 14.dp + bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        items(
            items = allItemsList,
            key = { it.id }
        ) { item ->
            val scrollState = rememberScrollState()
            var expanded by remember(item.id) { mutableStateOf(false) }
            val uses = if (mode == ListVisibility.SHUFFLE) item.shuffleUses else item.uses
            val lastUsedAt = if (mode == ListVisibility.SHUFFLE) item.shuffleLastUsedAt else item.lastUsedAt
            val lastUse = TimeAgoFormatter.formatLastUse(lastUsedAt, now)
            val createdAt = TimeAgoFormatter.formatCreatedAt(item.createdAt)
            val hasMore = item.items.size > MAX_STACK_SLICES
            val visibleSlices = when {
                item.items.isEmpty() -> 0
                expanded -> item.items.size
                hasMore -> COLLAPSED_WITH_MORE_SLICES
                else -> item.items.size
            }
            val hiddenSlices = (item.items.size - visibleSlices).coerceAtLeast(0)

            Card(
                onClick = { onNavigateToActive(item.id) },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                ),
                modifier = Modifier
                    .navigationSharedContainer(NavigationSharedKey.ListCard(item.id))
                    .fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(
                        modifier = Modifier
                            .width(112.dp)
                            .fillMaxHeight(),
                    ) {
                        val stackModifier = if (expanded) {
                            Modifier
                                .matchParentSize()
                                .verticalScroll(scrollState)
                        } else {
                            Modifier.fillMaxSize()
                        }
                        Column(
                            modifier = stackModifier,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            repeat(visibleSlices) { index ->
                                val subItem = item.items[index]
                                val baseColor = ColorUtils.baseColorFor(subItem, index)
                                val contentColor = if (ColorUtils.isLightBase(baseColor)) Color.Black else Color.White
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(if (expanded) Modifier.height(22.dp) else Modifier.weight(1f)),
                                    color = Color(baseColor),
                                ) {
                                    Text(
                                        text = subItem.name,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 4.dp)
                                            .wrapContentHeight(Alignment.CenterVertically),
                                        style = TextStyle(
                                            fontSize = 9.sp,
                                            lineHeight = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            color = contentColor,
                                        ),
                                    )
                                }
                            }
                            if (hiddenSlices > 0 || expanded) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(if (expanded) Modifier.height(22.dp) else Modifier.weight(1f))
                                        .clickable { expanded = !expanded },
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                ) {
                                    Text(
                                        text = if (expanded) "-" else "+$hiddenSlices",
                                        maxLines = 1,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .wrapContentHeight(Alignment.CenterVertically),
                                        style = TextStyle(
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        ),
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Text(
                                text = item.topic,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .clickable(
                                        role = Role.Button,
                                        onClickLabel = stringResource(R.string.edit_item),
                                        onClick = { onEdit(item.id) },
                                    ),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = stringResource(R.string.edit_item),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                            ) {
                                Text(
                                    text = pluralStringResource(
                                        R.plurals.list_card_items_count,
                                        item.items.size,
                                        item.items.size,
                                    ),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                )
                            }

                            val hasUses = uses > 0
                            Surface(
                                shape = CircleShape,
                                color = if (hasUses) {
                                    MaterialTheme.colorScheme.tertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                },
                            ) {
                                Text(
                                    text = pluralStringResource(
                                        R.plurals.list_card_uses_count,
                                        uses,
                                        uses,
                                    ),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = if (hasUses) {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                )
                            }
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            val lastUseColor = if (lastUsedAt != null) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.History,
                                    contentDescription = null,
                                    tint = lastUseColor,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = stringResource(R.string.last_use, lastUse),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = lastUseColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CalendarToday,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = stringResource(R.string.created_at, createdAt),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
