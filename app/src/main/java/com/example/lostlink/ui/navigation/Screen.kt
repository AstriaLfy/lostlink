package com.example.lostlink.ui.navigation

sealed class Screen(val route: String) {
    object Login : Screen("login")
    object Register : Screen("register")
    object Home : Screen("home")
    object Detail : Screen("detail/{reportId}") {
        fun createRoute(reportId: String) = "detail/$reportId"
    }
    object FormCreate : Screen("form")
    object FormEdit : Screen("form_edit/{reportId}") {
        fun createRoute(reportId: String) = "form_edit/$reportId"
    }
    object Profile : Screen("profile")
    object EditProfile : Screen("edit_profile")
}