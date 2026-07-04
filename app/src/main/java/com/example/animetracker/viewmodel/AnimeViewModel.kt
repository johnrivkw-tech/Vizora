package com.example.animetracker.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.animetracker.data.Anime
import com.example.animetracker.data.AnimeDatabase
import com.example.animetracker.data.AnimeRepository
import com.example.animetracker.data.AnimeStatus
import com.example.animetracker.data.network.JikanAnimeResult
import com.example.animetracker.data.network.JikanNotFoundException
import com.example.animetracker.data.network.JikanRateLimitException
import com.example.animetracker.data.network.JikanRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** How the watchlist should be ordered. Applied after search + status filtering. */
enum class SortOption(val label: String) {
    TITLE("Title"),
    RECENTLY_UPDATED("Recently updated"),
    RATING("Rating"),
    PROGRESS("Progress")
}

/** Aggregate counts shown in the stats row at the top of the home screen. */
data class WatchStats(
    val totalAnime: Int = 0,
    val totalEpisodesWatched: Int = 0,
    val watchingCount: Int = 0,
    val completedCount: Int = 0,
    val planToWatchCount: Int = 0,
    val averageRating: Double? = null
)

/**
 * Holds UI state for the watchlist and exposes the actions the UI can trigger.
 * Extends AndroidViewModel (instead of plain ViewModel) so it can grab an
 * Application context to build the Room database, without needing a separate
 * ViewModelFactory or a DI framework — the simplest thing that works.
 */
class AnimeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: AnimeRepository
    private val jikanRepository = JikanRepository()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // null means "no status filter, show everything"
    private val _statusFilter = MutableStateFlow<AnimeStatus?>(null)
    val statusFilter: StateFlow<AnimeStatus?> = _statusFilter.asStateFlow()

    private val _sortOption = MutableStateFlow(SortOption.TITLE)
    val sortOption: StateFlow<SortOption> = _sortOption.asStateFlow()

    /** The list the UI should actually render: search + status filter + sort already applied. */
    val filteredAnime: StateFlow<List<Anime>>

    /**
     * The full, unfiltered watchlist — used by the Browse tab's "Continue
     * Watching" / "Newly Added" / "Popular" / etc. rows, which each apply
     * their own slice on top of everything rather than the search/status
     * filter the "My List" tab uses.
     */
    val allAnime: StateFlow<List<Anime>>

    /** Aggregate stats over the *whole* watchlist, unaffected by search/filter. */
    val stats: StateFlow<WatchStats>

    // --- Online anime search (Jikan) ---
    private val _searchResults = MutableStateFlow<List<JikanAnimeResult>>(emptyList())
    val searchResults: StateFlow<List<JikanAnimeResult>> = _searchResults.asStateFlow()

    private val _isSearchingApi = MutableStateFlow(false)
    val isSearchingApi: StateFlow<Boolean> = _isSearchingApi.asStateFlow()

    private val _searchApiError = MutableStateFlow<String?>(null)
    val searchApiError: StateFlow<String?> = _searchApiError.asStateFlow()

    private var searchJob: Job? = null

    // --- MAL re-sync for existing entries ---
    private val _syncingAnimeIds = MutableStateFlow<Set<Int>>(emptySet())
    val syncingAnimeIds: StateFlow<Set<Int>> = _syncingAnimeIds.asStateFlow()

    private val _syncMessage = MutableStateFlow<String?>(null)
    val syncMessage: StateFlow<String?> = _syncMessage.asStateFlow()

    init {
        val dao = AnimeDatabase.getDatabase(application).animeDao()
        repository = AnimeRepository(dao)

        filteredAnime = combine(
            repository.allAnime,
            _searchQuery,
            _statusFilter,
            _sortOption
        ) { list, query, statusFilter, sort ->
            list.filter { anime ->
                val matchesQuery = query.isBlank() ||
                    anime.name.contains(query, ignoreCase = true)
                val matchesStatus = statusFilter == null || anime.status == statusFilter
                matchesQuery && matchesStatus
            }.sortedWith(comparatorFor(sort))
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

        stats = repository.allAnime
            .map { list -> list.toWatchStats() }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = WatchStats()
            )

        allAnime = repository.allAnime.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )
    }

    /**
     * Marks a Plan to Watch entry as started: flips it to Watching and logs
     * episode 1, in one tap from the Browse tab's hero banner.
     */
    fun startWatching(anime: Anime) {
        viewModelScope.launch {
            repository.update(
                anime.copy(
                    status = AnimeStatus.WATCHING,
                    episodesWatched = if (anime.episodesWatched == 0) 1 else anime.episodesWatched,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    private fun List<Anime>.toWatchStats(): WatchStats {
        val rated = filter { it.rating > 0 }
        return WatchStats(
            totalAnime = size,
            totalEpisodesWatched = sumOf { it.episodesWatched },
            watchingCount = count { it.status == AnimeStatus.WATCHING },
            completedCount = count { it.status == AnimeStatus.COMPLETED },
            planToWatchCount = count { it.status == AnimeStatus.PLAN_TO_WATCH },
            averageRating = if (rated.isEmpty()) null else rated.map { it.rating }.average()
        )
    }

    private fun comparatorFor(sort: SortOption): Comparator<Anime> = when (sort) {
        SortOption.TITLE -> compareBy { it.name.lowercase() }
        SortOption.RECENTLY_UPDATED -> compareByDescending { it.updatedAt }
        SortOption.RATING -> compareByDescending { it.rating }
        SortOption.PROGRESS -> compareByDescending {
            if (it.totalEpisodes > 0) it.episodesWatched.toFloat() / it.totalEpisodes else 0f
        }
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onStatusFilterChange(status: AnimeStatus?) {
        _statusFilter.value = status
    }

    fun onSortOptionChange(sort: SortOption) {
        _sortOption.value = sort
    }

    /** Debounced online search against the Jikan API, used by the "add via search" dialog. */
    fun searchOnline(query: String) {
        searchJob?.cancel()
        if (query.isBlank()) {
            _searchResults.value = emptyList()
            _searchApiError.value = null
            return
        }
        searchJob = viewModelScope.launch {
            delay(400) // wait for the user to stop typing before hitting the network
            _isSearchingApi.value = true
            _searchApiError.value = null
            jikanRepository.searchAnime(query)
                .onSuccess { _searchResults.value = it }
                .onFailure { _searchApiError.value = it.toSearchErrorMessage() }
            _isSearchingApi.value = false
        }
    }

    fun clearSearchResults() {
        searchJob?.cancel()
        _searchResults.value = emptyList()
        _searchApiError.value = null
        _isSearchingApi.value = false
    }

    fun addAnimeFromSearchResult(result: JikanAnimeResult) {
        viewModelScope.launch {
            repository.insert(
                Anime(
                    name = result.title,
                    totalEpisodes = result.episodes ?: 0,
                    imageUrl = result.images.jpg.large_image_url ?: result.images.jpg.image_url,
                    malId = result.mal_id
                )
            )
        }
    }

    fun addAnime(
        name: String,
        episodesWatched: Int,
        totalEpisodes: Int,
        status: AnimeStatus,
        rating: Int
    ) {
        viewModelScope.launch {
            repository.insert(
                Anime(
                    name = name,
                    episodesWatched = episodesWatched,
                    totalEpisodes = totalEpisodes,
                    status = status,
                    rating = rating
                )
            )
        }
    }

    fun updateAnime(anime: Anime) {
        viewModelScope.launch {
            repository.update(anime.copy(updatedAt = System.currentTimeMillis()))
        }
    }

    fun incrementEpisode(anime: Anime) {
        viewModelScope.launch {
            repository.update(
                anime.copy(
                    episodesWatched = anime.episodesWatched + 1,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun deleteAnime(anime: Anime) {
        viewModelScope.launch {
            repository.delete(anime)
        }
    }

    /**
     * Re-fetches an entry from MAL by its stored [Anime.malId] and refreshes
     * total episode count and poster art. Only available for entries added
     * via online search — manually-added entries have no malId to look up.
     */
    fun syncAnimeFromMal(anime: Anime) {
        val malId = anime.malId ?: return
        if (anime.id in _syncingAnimeIds.value) return // already syncing, ignore double-tap

        viewModelScope.launch {
            _syncingAnimeIds.value = _syncingAnimeIds.value + anime.id
            jikanRepository.getAnimeDetails(malId)
                .onSuccess { result ->
                    repository.update(
                        anime.copy(
                            totalEpisodes = result.episodes ?: anime.totalEpisodes,
                            imageUrl = result.images.jpg.large_image_url
                                ?: result.images.jpg.image_url
                                ?: anime.imageUrl,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                    _syncMessage.value = "Updated \"${anime.name}\" from MyAnimeList"
                }
                .onFailure { _syncMessage.value = it.toSyncErrorMessage(anime.name) }
            _syncingAnimeIds.value = _syncingAnimeIds.value - anime.id
        }
    }

    fun clearSyncMessage() {
        _syncMessage.value = null
    }

    private fun Throwable.toSearchErrorMessage(): String = when (this) {
        is JikanRateLimitException -> "The anime database is busy right now — try again in a few seconds."
        is JikanNotFoundException -> "No results found."
        else -> "Couldn't reach the anime database. Check your connection."
    }

    private fun Throwable.toSyncErrorMessage(name: String): String = when (this) {
        is JikanRateLimitException -> "The anime database is busy — couldn't update \"$name\". Try again shortly."
        is JikanNotFoundException -> "\"$name\" no longer exists on MyAnimeList."
        else -> "Couldn't update \"$name\". Check your connection."
    }
}
