package dev.kshitijk.snapsort.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import dev.kshitijk.snapsort.data.Categories
import dev.kshitijk.snapsort.data.ScreenshotEntity
import dev.kshitijk.snapsort.repository.ScreenshotRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val repository: ScreenshotRepository
) : ViewModel() {

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _permissionGranted = MutableStateFlow(false)
    val permissionGranted: StateFlow<Boolean> = _permissionGranted.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<String?>(null)
    val selectedCategory: StateFlow<String?> = _selectedCategory.asStateFlow()

    private val selectedId = MutableStateFlow<Long?>(null)

    private val _lastCategoryChange = MutableStateFlow<Pair<Long, String>?>(null)
    val lastCategoryChange: StateFlow<Pair<Long, String>?> = _lastCategoryChange.asStateFlow()

    val allScreenshots: StateFlow<List<ScreenshotEntity>> = repository.allScreenshots
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedScreenshot = combine(selectedId, allScreenshots) { id, items ->
        items.find { it.id == id }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val needsReviewScreenshots: StateFlow<List<ScreenshotEntity>> = repository.getNeedsReviewScreenshots()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalCount: StateFlow<Int> = repository.totalCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val searchResults: StateFlow<List<ScreenshotEntity>> = searchQuery.flatMapLatest { query ->
        if (query.isBlank()) {
            flowOf(emptyList())
        } else {
            repository.searchScreenshots(query)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categoryCounts: StateFlow<Map<String, Int>> = combine(
        Categories.ALL.map { cat ->
            repository.getCategoryCount(cat)
        }
    ) { counts ->
        Categories.ALL.zip(counts).toMap()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    fun updatePermissionStatus(granted: Boolean) {
        _permissionGranted.value = granted
        if (granted) {
            triggerScan()
        }
    }

    fun triggerScan() {
        if (_isScanning.value) return
        viewModelScope.launch {
            _isScanning.value = true
            try {
                repository.performScanAndProcess()
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: String?) {
        _selectedCategory.value = category
    }

    fun selectScreenshot(screenshot: ScreenshotEntity?) {
        selectedId.value = screenshot?.id
    }

    fun saveNote(id: Long, note: String) {
        viewModelScope.launch { repository.saveNote(id, note) }
    }

    fun editSelection(ids: List<Long>, favorite: Boolean?, category: String?) {
        if (category != null) _lastCategoryChange.value = null
        viewModelScope.launch { repository.editSelection(ids, favorite, category) }
    }

    fun updateCategoryManual(id: Long, newCategory: String) {
        _lastCategoryChange.value = selectedScreenshot.value?.takeIf { it.id == id }?.let { id to it.category }
        viewModelScope.launch { repository.editSelection(listOf(id), null, newCategory) }
    }

    fun undoCategoryChange() {
        val (id, category) = _lastCategoryChange.value ?: return
        editSelection(listOf(id), null, category)
    }

    fun resetIndex() {
        viewModelScope.launch {
            repository.clearIndex()
            selectedId.value = null
            _lastCategoryChange.value = null
            _selectedCategory.value = null
            _searchQuery.value = ""
        }
    }
}

class MainViewModelFactory(
    private val repository: ScreenshotRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return MainViewModel(repository) as T
    }
}
