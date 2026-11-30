package com.mymangalite

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.mymangalite.ui.AppNavigation
import com.mymangalite.ui.theme.MyMangaLiteTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyMangaLiteTheme {
                AppNavigation()
            }
        }
    }
}
