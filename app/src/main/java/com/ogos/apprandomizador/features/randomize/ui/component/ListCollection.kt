package com.ogos.apprandomizador.features.randomize.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ogos.apprandomizador.R
import com.ogos.apprandomizador.core.model.ItemList
import com.ogos.apprandomizador.core.entropy.SystemWallClock
import com.ogos.apprandomizador.core.entropy.WallClock
import com.ogos.apprandomizador.core.ui.format.ColorUtils
import com.ogos.apprandomizador.core.ui.format.TimeAgoFormatter

private const val MaxVisibleChips = 7

@Composable
fun ListCollection(
    onNavigateToActive: (index: Long) -> Unit,
    modifier: Modifier = Modifier,
    allItemsList: List<ItemList>,
    onEdit: (Long) -> Unit = {},
    wallClock: WallClock = SystemWallClock
) {
    val now = remember(allItemsList) { wallClock.now() }
    LazyColumn(
        modifier = modifier
    ) {
        items(
            items = allItemsList,
            key = { it.id }
        ) { item ->
            val scrollState = rememberScrollState()
            var expanded by remember(item.id) { mutableStateOf(false) }
            val lastUse = TimeAgoFormatter.formatLastUse(item.lastUsedAt, now)
            val createdAt = TimeAgoFormatter.formatCreatedAt(item.createdAt)
            val totalChips = if (item.items.isEmpty()) 0 else maxOf(MaxVisibleChips, item.items.size)
            val visibleChips = if (expanded) totalChips else minOf(totalChips, MaxVisibleChips)
            val hiddenChips = totalChips - visibleChips
            Card(
                onClick = { onNavigateToActive(item.id) },
                modifier = Modifier
                    .padding(12.dp, 8.dp)
                    .heightIn(min = 136.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalAlignment = Alignment.Top
                    ) {
                        val chipsColumnModifier = if (expanded) {
                            Modifier
                                .height(160.dp)
                                .verticalScroll(scrollState)
                        } else {
                            Modifier.fillMaxHeight()
                        }
                        Column(
                            modifier = chipsColumnModifier,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            repeat(
                                times = visibleChips,
                            ) { currentIndex ->
                                val circularIndex = currentIndex % item.items.size
                                val currentSubItem = item.items[circularIndex]
                                val baseColor = ColorUtils.baseColorFor(currentSubItem, circularIndex)
                                val contentColor = if (ColorUtils.isLightBase(baseColor)) Color.Black else Color.White
                                Box(
                                    modifier = Modifier
                                        .width(108.dp)
                                        .then(if (expanded) Modifier else Modifier.weight(1f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(if (expanded) Modifier.defaultMinSize(minHeight = 16.dp) else Modifier.fillMaxHeight()),
                                        color = Color(baseColor)
                                    ) {
                                        Text(
                                            text = currentSubItem.name,
                                            modifier = Modifier
                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                                .wrapContentHeight(Alignment.CenterVertically),
                                            style = TextStyle(
                                                fontSize = 8.sp,
                                                lineHeight = 10.sp,
                                                fontWeight = FontWeight.Black,
                                                textAlign = TextAlign.Center,
                                                color = contentColor
                                            )
                                        )
                                    }
                                }
                            }
                            if (hiddenChips > 0 || expanded) {
                                Surface(
                                    modifier = Modifier
                                        .width(108.dp)
                                        .then(if (expanded) Modifier.height(16.dp) else Modifier.weight(1f))
                                        .clickable { expanded = !expanded },
                                    color = Color.Gray
                                ) {
                                    Text(
                                        text = if (expanded) "-" else "+$hiddenChips",
                                        maxLines = 1,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .wrapContentHeight(Alignment.CenterVertically),
                                        style = TextStyle(
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Black,
                                            textAlign = TextAlign.Center,
                                            color = Color.White
                                        )
                                    )
                                }
                            }
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = item.topic,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = stringResource(R.string.items_count, item.items.size),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.uses_count, item.uses),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.last_use, lastUse),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.created_at, createdAt),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = { onEdit(item.id) }) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = stringResource(R.string.edit_item),
                        )
                    }
                }
            }
        }
    }
}