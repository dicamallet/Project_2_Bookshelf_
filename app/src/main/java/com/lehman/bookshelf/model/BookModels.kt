package com.lehman.bookshelf.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable


@Serializable
data class OpenLibraryResponse(
    val docs: List<BookDocDto> = emptyList()
)

@Serializable
data class BookDocDto(
    val key: String,
    val title: String = "Unknown Title",
    @property:SerialName("author_name") val authorNames: List<String> = emptyList(),
    @property:SerialName("cover_i") val coverId: Int? = null
) {
    fun toDomain(): BookItem = BookItem(
        id = key,
        title = title,
        author = authorNames.firstOrNull() ?: "Unknown Author",
        coverUrl = coverId?.let { "https://covers.openlibrary.org/b/id/$it-L.jpg" }
    )
}


data class BookItem(
    val id: String,
    val title: String,
    val author: String,
    val coverUrl: String?,
    val isCompleted: Boolean = false
)


@Entity(tableName = "saved_books")
data class BookEntity(
    @PrimaryKey val id: String,
    val title: String,
    val author: String,
    val coverUrl: String?,
    val isCompleted: Boolean = false
)

fun BookItem.toEntity() = BookEntity(id, title, author, coverUrl, isCompleted)
