package com.example.animetracker.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.animetracker.data.Anime
import com.example.animetracker.data.AnimeStatus
import com.example.animetracker.ui.components.AnimeCard
import com.example.animetracker.ui.components.AnimeRow
import com.example.animetracker.ui.components.HeroCarousel
import com.example.animetracker.ui.components.StatsRow
import com.example.animetracker.viewmodel.AnimeViewModel
import com.example.animetracker.viewmodel.SortOption
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(viewModel: AnimeViewModel) {
    val allAnime by viewModel.allAnime.collectAsState()
    val animeList by viewModel.filteredAnime.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val statusFilter by viewModel.statusFilter.collectAsState()
    val sortOption by viewModel.sortOption.collectAsState()
    val stats by viewModel.stats.collectAsState()

    val onlineResults by viewModel.searchResults.collectAsState()
    val isSearchingApi by viewModel.isSearchingApi.collectAsState()
    val searchApiError by viewModel.searchApiError.collectAsState()

    val syncingAnimeIds by viewModel.syncingAnimeIds.collectAsState()
    val syncMessage by viewModel.syncMessage.collectAsState()

    var showDialog by remember { mutableStateOf(false) }
    var animeBeingEdited by remember { mutableStateOf<Anime?>(null) }

    var showSearchDialog by remember { mutableStateOf(false) }
    var onlineQuery by remember { mutableStateOf("") }

    var showSortMenu by remember { mutableStateOf(false) }

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabTitles = listOf("Browse", "My List")

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(syncMessage) {
        val message = syncMessage ?: return@LaunchedEffect
        coroutineScope.launch {
            snackbarHostState.showSnackbar(message)
            viewModel.clearSyncMessage()
        }
    }

    fun closeSearchDialog() {
        showSearchDialog = false
        onlineQuery = ""
        viewModel.clearSearchResults()
    }

    fun openEditDialog(anime: Anime) {
        animeBeingEdited = anime
        showDialog = true
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("AnimeTracker") },
                actions = {
                    if (selectedTab == 1) {
                        Box {
                            IconButton(onClick = { showSortMenu = true }) {
                                Icon(Icons.Default.Sort, contentDescription = "Sort by")
                            }
                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false }
                            ) {
                                SortOption.entries.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option.label) },
                                        onClick = {
                                            viewModel.onSortOptionChange(option)
                                            showSortMenu = false
                                        },
                                        leadingIcon = if (option == sortOption) {
                                            { Text("✓") }
                                        } else null
                                    )
                                }
                            }
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = { showSearchDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add anime")
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                tabTitles.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title) }
                    )
                }
            }

            if (selectedTab == 0) {
                BrowseTab(
                    allAnime = allAnime,
                    stats = stats,
                    onCardClick = ::openEditDialog,
                    onHeroPrimaryAction = { anime ->
                        when (anime.status) {
                            AnimeStatus.PLAN_TO_WATCH -> viewModel.startWatching(anime)
                            else -> viewModel.incrementEpisode(anime)
                        }
                    },
                    onEdit = ::openEditDialog,
                    onDelete = { viewModel.deleteAnime(it) },
                    onAddFirstAnime = { showSearchDialog = true }
                )
            } else {
                MyListTab(
                    animeList = animeList,
                    searchQuery = searchQuery,
                    statusFilter = statusFilter,
                    syncingAnimeIds = syncingAnimeIds,
                    onSearchQueryChange = viewModel::onSearchQueryChange,
                    onStatusFilterChange = viewModel::onStatusFilterChange,
                    onIncrement = { viewModel.incrementEpisode(it) },
                    onEdit = ::openEditDialog,
                    onDelete = { viewModel.deleteAnime(it) },
                    onSync = { viewModel.syncAnimeFromMal(it) }
                )
            }
        }
    }

    if (showDialog) {
        val editing = animeBeingEdited
        AddEditAnimeDialog(
            anime = editing,
            onDismiss = { showDialog = false },
            onConfirm = { name, watched, total, status, rating ->
                if (editing != null) {
                    viewModel.updateAnime(
                        editing.copy(
                            name = name,
                            episodesWatched = watched,
                            totalEpisodes = total,
                            status = status,
                            rating = rating
                        )
                    )
                } else {
                    viewModel.addAnime(name, watched, total, status, rating)
                }
                showDialog = false
            }
        )
    }

    if (showSearchDialog) {
        SearchAnimeDialog(
            query = onlineQuery,
            onQueryChange = {
                onlineQuery = it
                viewModel.searchOnline(it)
            },
            results = onlineResults,
            isLoading = isSearchingApi,
            error = searchApiError,
            onDismiss = { closeSearchDialog() },
            onSelect = { result ->
                viewModel.addAnimeFromSearchResult(result)
                closeSearchDialog()
            },
            onAddManually = {
                closeSearchDialog()
                animeBeingEdited = null
                showDialog = true
            }
        )
    }
}

/**
 * Streaming-app-style browse screen: a hero carousel up top, then shelves
 * of the user's own watchlist sliced different ways (Ongoing, Popular,
 * Newly Added, Plan to Watch, Completed). Every entry here comes from the
 * local watchlist — nothing is fetched from a catalog.
 */
@Composable
private fun BrowseTab(
    allAnime: List<Anime>,
    stats: com.example.animetracker.viewmodel.WatchStats,
    onCardClick: (Anime) -> Unit,
    onHeroPrimaryAction: (Anime) -> Unit,
    onEdit: (Anime) -> Unit,
    onDelete: (Anime) -> Unit,
    onAddFirstAnime: () -> Unit
) {
    if (allAnime.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Your watchlist is empty",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Tap + to search for your first anime",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    val ongoing = remember(allAnime) {
        allAnime.filter { it.status == AnimeStatus.WATCHING }.sortedByDescending { it.updatedAt }
    }
    val popular = remember(allAnime) {
        allAnime.filter { it.rating > 0 }.sortedByDescending { it.rating }
    }
    val newlyAdded = remember(allAnime) {
        allAnime.sortedByDescending { it.id }.take(15)
    }
    val planToWatch = remember(allAnime) {
        allAnime.filter { it.status == AnimeStatus.PLAN_TO_WATCH }.sortedByDescending { it.updatedAt }
    }
    val completed = remember(allAnime) {
        allAnime.filter { it.status == AnimeStatus.COMPLETED }.sortedByDescending { it.updatedAt }
    }

    // Hero slots: whatever's actively being watched first, then the
    // highest-rated entries fill out the rest so the banner has variety.
    val featured = remember(allAnime) {
        val highlyRated = allAnime.filter { it.rating >= 7 }.sortedByDescending { it.rating }
        (ongoing + highlyRated).distinctBy { it.id }.ifEmpty { allAnime.sortedByDescending { it.updatedAt } }
            .take(8)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item(key = "hero") {
            HeroCarousel(
                animeList = featured,
                onPrimaryAction = onHeroPrimaryAction,
                onEdit = onEdit,
                onDelete = onDelete,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        item(key = "stats") {
            StatsRow(stats = stats)
        }
        item(key = "row_ongoing") {
            AnimeRow(
                title = "Ongoing",
                subtitle = "Currently watching",
                animeList = ongoing,
                onCardClick = onCardClick,
                onCardLongClick = onDelete
            )
        }
        item(key = "row_popular") {
            AnimeRow(
                title = "Popular",
                subtitle = "Your highest-rated picks",
                animeList = popular,
                onCardClick = onCardClick,
                onCardLongClick = onDelete
            )
        }
        item(key = "row_new") {
            AnimeRow(
                title = "Newly Added",
                animeList = newlyAdded,
                onCardClick = onCardClick,
                onCardLongClick = onDelete
            )
        }
        item(key = "row_plan") {
            AnimeRow(
                title = "Plan to Watch",
                animeList = planToWatch,
                onCardClick = onCardClick,
                onCardLongClick = onDelete
            )
        }
        item(key = "row_completed") {
            AnimeRow(
                title = "Completed",
                animeList = completed,
                onCardClick = onCardClick,
                onCardLongClick = onDelete
            )
        }
    }
}

/** The original flat, filterable/sortable watchlist view, kept as a second tab. */
@Composable
private fun MyListTab(
    animeList: List<Anime>,
    searchQuery: String,
    statusFilter: AnimeStatus?,
    syncingAnimeIds: Set<Int>,
    onSearchQueryChange: (String) -> Unit,
    onStatusFilterChange: (AnimeStatus?) -> Unit,
    onIncrement: (Anime) -> Unit,
    onEdit: (Anime) -> Unit,
    onDelete: (Anime) -> Unit,
    onSync: (Anime) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            placeholder = { Text("Search your watchlist") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = statusFilter == null,
                onClick = { onStatusFilterChange(null) },
                label = { Text("All") }
            )
            AnimeStatus.entries.forEach { status ->
                FilterChip(
                    selected = statusFilter == status,
                    onClick = { onStatusFilterChange(status) },
                    label = { Text(status.label) }
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        val isFiltering = searchQuery.isNotEmpty() || statusFilter != null

        if (animeList.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (isFiltering) "No matches" else "Your watchlist is empty",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (isFiltering) {
                            "Try a different search or filter"
                        } else {
                            "Tap + to search for your first anime"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            // Group by status when there's no active status filter, so
            // "All" reads as sections instead of one undifferentiated
            // list. A single filter chip already scopes to one status,
            // so grouping there would just produce one redundant header.
            val groupedSections: List<Pair<AnimeStatus?, List<Anime>>> =
                if (statusFilter == null) {
                    listOf(AnimeStatus.WATCHING, AnimeStatus.PLAN_TO_WATCH, AnimeStatus.COMPLETED)
                        .map { status -> status to animeList.filter { it.status == status } }
                        .filter { (_, list) -> list.isNotEmpty() }
                } else {
                    listOf(null to animeList)
                }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                groupedSections.forEach { (status, sectionList) ->
                    if (status != null) {
                        item(key = "header_${status.name}") {
                            Text(
                                text = "${status.label} (${sectionList.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(
                                    horizontal = 16.dp,
                                    vertical = 4.dp
                                )
                            )
                        }
                    }
                    items(sectionList, key = { it.id }) { anime ->
                        AnimeCard(
                            anime = anime,
                            isSyncing = anime.id in syncingAnimeIds,
                            onIncrement = { onIncrement(anime) },
                            onEdit = { onEdit(anime) },
                            onDelete = { onDelete(anime) },
                            onSync = { onSync(anime) },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        }
    }
}
