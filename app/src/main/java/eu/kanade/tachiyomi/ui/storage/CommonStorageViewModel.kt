package eu.kanade.tachiyomi.ui.storage

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import eu.kanade.presentation.more.storage.StorageItem
import eu.kanade.presentation.more.storage.StorageScreenState
import eu.kanade.tachiyomi.ui.library.SecretCategoryLock
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.library.service.LibraryPreferences
import kotlin.random.Random

abstract class CommonStorageViewModel<T>(
    private val downloadCacheChanges: SharedFlow<Unit>,
    private val downloadCacheIsInitializing: StateFlow<Boolean>,
    private val libraries: Flow<List<T>>,
    private val categories: Flow<List<Category>>,
    private val getDownloadSize: T.() -> Long,
    private val getDownloadCount: T.() -> Int,
    private val getId: T.() -> Long,
    private val getCategoryId: T.() -> Long,
    private val getTitle: T.() -> String,
    private val getThumbnail: T.() -> String?,
    private val libraryPreferences: LibraryPreferences,
) : ViewModel() {

    val state: StateFlow<StorageScreenState>
        field = MutableStateFlow<StorageScreenState>(StorageScreenState.Loading)

    private val selectedCategory = MutableStateFlow(AllCategory)

    init {
        viewModelScope.launchIO {
            val hideHiddenCategories = libraryPreferences.hideHiddenCategoriesSettings.get()

            val titles = combine(
                libraries,
                categories,
                selectedCategory,
                SecretCategoryLock.unlocked,
            ) { libraries, categories, selectedCategory, unlocked ->
                storageTitles(
                    allCategories = categories,
                    rows = libraries,
                    selectedId = selectedCategory.id,
                    hideHidden = hideHiddenCategories,
                    unlocked = unlocked,
                    entryId = getId,
                    categoryId = getCategoryId,
                )
            }
            combine(downloadCacheChanges, downloadCacheIsInitializing, titles) { _, _, titles -> titles }
                .collectLatest(::show)
        }
    }

    /** Adds the titles one by one, as it can take a while to see how much each takes. */
    private suspend fun show(titles: StorageTitles<T>) {
        var shown = StorageScreenState.Success(
            selectedCategory = titles.selected ?: AllCategory,
            categories = listOf(AllCategory) + titles.categories,
            items = emptyList(),
            isLoading = true,
        )
        state.value = shown
        titles.shown.forEach { title ->
            currentCoroutineContext().ensureActive()
            val size = title.getDownloadSize()
            if (size <= 0L) return@forEach
            shown = shown.copy(items = (shown.items + title.toItem(size)).sortedByDescending { it.size })
            state.value = shown
        }
        val leftOutSize = if (titles.selected == null) {
            titles.leftOut.sumOf {
                currentCoroutineContext().ensureActive()
                it.getDownloadSize()
            }
        } else {
            0L
        }
        state.value = shown.copy(leftOutSize = leftOutSize, isLoading = false)
    }

    private fun T.toItem(size: Long): StorageItem {
        val random = Random(getId())
        return StorageItem(
            id = getId(),
            title = getTitle(),
            size = size,
            thumbnail = getThumbnail(),
            entriesCount = getDownloadCount(),
            color = Color(random.nextInt(255), random.nextInt(255), random.nextInt(255)),
        )
    }

    fun setSelectedCategory(category: Category) {
        selectedCategory.update { category }
    }

    abstract fun deleteEntry(id: Long)

    companion object {
        /**
         * A dummy category used to display all entries irrespective of the category.
         */
        private val AllCategory = Category(
            id = -1L,
            name = "All",
            order = 0L,
            flags = 0L,
            hidden = false,
        )
    }
}
