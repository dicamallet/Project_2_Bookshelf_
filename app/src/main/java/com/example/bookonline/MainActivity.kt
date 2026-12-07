package com.example.bookonline

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.ViewModelProvider
import com.example.bookonline.ui.theme.BookonlineTheme
import com.lehman.bookshelf.ui.BookShelfApp
import com.lehman.bookshelf.ui.BookShelfViewModel
import com.lehman.bookshelf.BookShelfApplication

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as BookShelfApplication).container
        val viewModel = ViewModelProvider(
            this,
            BookShelfViewModel.provideFactory(appContainer.bookRepository)
        )[BookShelfViewModel::class.java]

        setContent {
            BookonlineTheme {
                BookShelfApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    BookonlineTheme {
        Greeting("Android ")
    }
}