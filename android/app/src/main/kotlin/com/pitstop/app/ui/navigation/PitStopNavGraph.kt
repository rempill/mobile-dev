package com.pitstop.app.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.pitstop.app.data.local.AuthStatus
import com.pitstop.app.di.AppContainer
import com.pitstop.app.ui.auth.AuthViewModel
import com.pitstop.app.ui.auth.LoginScreen
import com.pitstop.app.ui.detail.ItemDetailScreen
import com.pitstop.app.ui.detail.ItemDetailViewModel
import com.pitstop.app.ui.list.ItemListScreen
import com.pitstop.app.ui.list.ItemListViewModel

private const val ROUTE_LOGIN = "login"
private const val ROUTE_LIST = "items"
private const val ROUTE_DETAIL = "item_detail"
private const val ARG_ITEM_ID = "itemId"

@Composable
fun PitStopApp(container: AppContainer) {
    val authStatus by container.tokenManager.authStatus.collectAsStateWithLifecycle()

    if (authStatus is AuthStatus.Loading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val navController = rememberNavController()
    val startDestination = remember {
        if (authStatus is AuthStatus.Authenticated) ROUTE_LIST else ROUTE_LOGIN
    }

    LaunchedEffect(authStatus) {
        when (authStatus) {
            is AuthStatus.Authenticated -> {
                if (navController.currentDestination?.route == ROUTE_LOGIN) {
                    navController.navigate(ROUTE_LIST) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
            is AuthStatus.Unauthenticated -> {
                if (navController.currentDestination?.route != ROUTE_LOGIN) {
                    navController.navigate(ROUTE_LOGIN) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
            AuthStatus.Loading -> Unit
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(ROUTE_LOGIN) {
            val authViewModel: AuthViewModel = viewModel(
                factory = AuthViewModel.provideFactory(container.authRepository)
            )
            val reason = (authStatus as? AuthStatus.Unauthenticated)?.reason

            LoginScreen(
                viewModel = authViewModel,
                sessionMessage = reason,
                onSessionMessageShown = container.tokenManager::consumeAuthReason
            )
        }

        composable(ROUTE_LIST) {
            val listViewModel: ItemListViewModel = viewModel(
                factory = ItemListViewModel.provideFactory(
                    container.itemRepository,
                    container.authRepository
                )
            )
            val userEmail = (authStatus as? AuthStatus.Authenticated)?.email.orEmpty()

            ItemListScreen(
                viewModel = listViewModel,
                userEmail = userEmail,
                onCreateClick = { navController.navigate(ROUTE_DETAIL) },
                onItemClick = { id -> navController.navigate("$ROUTE_DETAIL?$ARG_ITEM_ID=$id") }
            )
        }

        composable(
            route = "$ROUTE_DETAIL?$ARG_ITEM_ID={$ARG_ITEM_ID}",
            arguments = listOf(
                navArgument(ARG_ITEM_ID) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val itemId = backStackEntry.arguments?.getString(ARG_ITEM_ID)
            val detailViewModel: ItemDetailViewModel = viewModel(
                factory = ItemDetailViewModel.provideFactory(
                    itemId = itemId,
                    itemRepository = container.itemRepository
                )
            )

            ItemDetailScreen(
                viewModel = detailViewModel,
                onBack = { navController.popBackStack() },
                onDone = { navController.popBackStack() }
            )
        }
    }
}
