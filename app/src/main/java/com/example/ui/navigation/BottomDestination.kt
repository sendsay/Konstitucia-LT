package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Style
import androidx.compose.ui.graphics.vector.ImageVector

object AppRoutes {
    const val SETTINGS = "settings"
    const val MARKER_DICTIONARY = "marker_dictionary"
}

enum class BottomDestination(
    val route: String,
    val labelRu: String,
    val testTag: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    Constitution(
        route = "constitution",
        labelRu = "Конституция",
        testTag = "nav_constitution",
        selectedIcon = Icons.AutoMirrored.Filled.MenuBook,
        unselectedIcon = Icons.AutoMirrored.Outlined.MenuBook
    ),
    Terms(
        route = "terms",
        labelRu = "Термины",
        testTag = "nav_terms",
        selectedIcon = Icons.Filled.Style,
        unselectedIcon = Icons.Outlined.Style
    ),
    Mistakes(
        route = "mistakes",
        labelRu = "Ошибки",
        testTag = "nav_mistakes",
        selectedIcon = Icons.Filled.ErrorOutline,
        unselectedIcon = Icons.Outlined.ErrorOutline
    ),
    Exam(
        route = "exam",
        labelRu = "Экзамен",
        testTag = "nav_exam",
        selectedIcon = Icons.Filled.AssignmentTurnedIn,
        unselectedIcon = Icons.Outlined.AssignmentTurnedIn
    ),
    Stats(
        route = "stats",
        labelRu = "Прогресс",
        testTag = "nav_stats",
        selectedIcon = Icons.Filled.Assessment,
        unselectedIcon = Icons.Outlined.Assessment
    )
}
