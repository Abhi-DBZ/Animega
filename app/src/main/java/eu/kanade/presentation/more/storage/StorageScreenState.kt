package eu.kanade.presentation.more.storage

import androidx.compose.runtime.Immutable
import tachiyomi.domain.category.model.Category

sealed class StorageScreenState {
    @Immutable
    object Loading : StorageScreenState()

    /**
     * @property leftOutSize how much the titles take that are only in categories which aren't shown.
     * @property isLoading more items may follow.
     */
    @Immutable
    data class Success(
        val selectedCategory: Category,
        val items: List<StorageItem>,
        val categories: List<Category>,
        val leftOutSize: Long = 0L,
        val isLoading: Boolean = false,
    ) : StorageScreenState()
}
