package com.lehman.bookshelf.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.lehman.bookshelf.model.BookEntity
import com.lehman.bookshelf.model.BookItem


@Composable
fun BookShelfApp(viewModel: BookShelfViewModel) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(title = { Text("PROJECT2\nBOOKSHELF LIBRARY") })
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                    label = { Text("Book Search") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.Book, contentDescription = "My Library") },
                    label = { Text("My Library") }
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (selectedTab) {
                0 -> BookSearchScreen(viewModel)
                1 -> MyLibraryScreen(viewModel)
            }
        }
    }
}

@Composable
fun BookSearchScreen(viewModel: BookShelfViewModel) {
    val query by viewModel.searchQuery.collectAsState()
    val uiState by viewModel.searchUiState.collectAsState()
    val savedIds by viewModel.savedBookIds.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = viewModel::onQueryChanged,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Search titles or authors") },
            trailingIcon = {
                IconButton(onClick = viewModel::executeSearch) {
                    Icon(Icons.Default.Search, contentDescription = "Execute Search")
                }
            }
        )

        Spacer(modifier = Modifier.height(16.dp))

        when (val state = uiState) {
            is SearchUiState.Idle -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "Search for a book title or author to explore the catalog.",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }

            is SearchUiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            is SearchUiState.Error -> {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            text = state.message,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = viewModel::executeSearch) {
                            Text("Retry")
                        }
                    }
                }
            }

            is SearchUiState.Success -> {
                if (state.books.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No books found for \"$query\".")
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(state.books, key = { it.id }) { book ->
                            val isSaved = book.id in savedIds
                            SearchBookCard(
                                book = book,
                                isSaved = isSaved,
                                onAddClick = { viewModel.addToLibrary(book) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchBookCard(
    book: BookItem,
    isSaved: Boolean,
    onAddClick: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BookCoverImage(coverUrl = book.coverUrl, title = book.title)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = book.author,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (isSaved) {
                    OutlinedButton(onClick = {}, enabled = false) {
                        Icon(Icons.Default.Check, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Saved in Library")
                    }
                } else {
                    Button(onClick = onAddClick) {
                        Text("Add to Library")
                    }
                }
            }
        }
    }
}

@Composable
fun MyLibraryScreen(viewModel: BookShelfViewModel) {
    val savedBooks by viewModel.savedBooks.collectAsState()

    if (savedBooks.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Your library is empty. Switch to Book Search to save books offline!",
                style = MaterialTheme.typography.bodyLarge
            )
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(savedBooks, key = { it.id }) { book ->
                LibraryBookCard(
                    book = book,
                    onToggleStatus = { viewModel.toggleReadStatus(book) },
                    onDelete = { viewModel.removeFromLibrary(book) }
                )
            }
        }
    }
}

@Composable
private fun LibraryBookCard(
    book: BookEntity,
    onToggleStatus: () -> Unit,
    onDelete: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BookCoverImage(coverUrl = book.coverUrl, title = book.title)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = book.author,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = book.isCompleted,
                        onCheckedChange = { onToggleStatus() }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (book.isCompleted) "Completed" else "Reading",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete Book",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun BookCoverImage(coverUrl: String?, title: String) {
    AsyncImage(
        model = coverUrl,
        contentDescription = "Cover for $title",
        placeholder = ColorPainter(Color.LightGray),
        error = ColorPainter(Color.DarkGray),
        contentScale = ContentScale.Crop,
        modifier = Modifier.size(width = 64.dp, height = 96.dp)
    )
}
