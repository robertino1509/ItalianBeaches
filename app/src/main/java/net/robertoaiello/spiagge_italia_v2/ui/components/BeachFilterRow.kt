package net.robertoaiello.spiagge_italia_v2.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.robertoaiello.spiagge_italia_v2.R
import net.robertoaiello.spiagge_italia_v2.domain.model.BeachFilter

@Composable
fun BeachFilterRow(
    selectedFilter: BeachFilter,
    onFilterSelected: (BeachFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val filters = listOf(
        BeachFilter.ALL to R.string.filter_all,
        BeachFilter.BEACH to R.string.filter_beach,
        BeachFilter.COVE to R.string.filter_cove,
        BeachFilter.CLIFF to R.string.filter_cliff,
        BeachFilter.FREE to R.string.filter_free,
        BeachFilter.MANAGED to R.string.filter_managed,
    )

    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(filters, key = { it.first.name }) { (filter, labelRes) ->
            FilterChip(
                selected = selectedFilter == filter,
                onClick = { onFilterSelected(filter) },
                label = { Text(stringResource(labelRes)) },
            )
        }
    }
}
