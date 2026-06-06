package com.example.lostlink

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.example.lostlink.ui.auth.AuthViewModel
import com.example.lostlink.ui.home.HomeViewModel
import com.example.lostlink.ui.navigation.NavGraph
import com.example.lostlink.ui.theme.LostLinkTheme

class MainActivity : ComponentActivity() {

    private val authViewModel: AuthViewModel by viewModels()
    private val homeViewModel: HomeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LostLinkTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    NavGraph(
                        authViewModel = authViewModel,
                        homeViewModel = homeViewModel
                    )
                }
            }
        }
    }
}