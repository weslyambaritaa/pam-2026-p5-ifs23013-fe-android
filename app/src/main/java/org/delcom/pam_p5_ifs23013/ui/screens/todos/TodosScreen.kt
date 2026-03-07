package org.delcom.pam_p5_ifs23013.ui.screens.todos

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import org.delcom.pam_p5_ifs23013.R
import org.delcom.pam_p5_ifs23013.helper.ConstHelper
import org.delcom.pam_p5_ifs23013.helper.RouteHelper
import org.delcom.pam_p5_ifs23013.helper.ToolsHelper
import org.delcom.pam_p5_ifs23013.network.todos.data.ResponseTodoData
import org.delcom.pam_p5_ifs23013.ui.components.BottomNavComponent
import org.delcom.pam_p5_ifs23013.ui.components.LoadingUI
import org.delcom.pam_p5_ifs23013.ui.components.TopAppBarComponent
import org.delcom.pam_p5_ifs23013.ui.components.TopAppBarMenuItem
import org.delcom.pam_p5_ifs23013.ui.viewmodels.AuthLogoutUIState
import org.delcom.pam_p5_ifs23013.ui.viewmodels.AuthUIState
import org.delcom.pam_p5_ifs23013.ui.viewmodels.AuthViewModel
import org.delcom.pam_p5_ifs23013.ui.viewmodels.TodoViewModel
import org.delcom.pam_p5_ifs23013.ui.viewmodels.TodosUIState

@Composable
fun TodosScreen(
    navController: NavHostController,
    authViewModel: AuthViewModel,
    todoViewModel: TodoViewModel
) {
    val uiStateAuth by authViewModel.uiState.collectAsState()
    val uiStateTodo by todoViewModel.uiState.collectAsState()

    var isLoading by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf(TextFieldValue("")) }

    // State Filters
    var filterStatus by remember { mutableStateOf<Boolean?>(null) }
    var filterUrgency by remember { mutableStateOf<String?>(null) }

    var todos by remember { mutableStateOf<List<ResponseTodoData>>(emptyList()) }
    var authToken by remember { mutableStateOf<String?>(null) }

    // List Scroll State untuk Paginasi
    val listState = rememberLazyListState()
    val isScrolledToEnd by remember {
        derivedStateOf {
            listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index == listState.layoutInfo.totalItemsCount - 1
        }
    }

    fun fetchTodosData() {
        isLoading = true
        authToken = (uiStateAuth.auth as AuthUIState.Success).data.authToken
        todoViewModel.getAllTodos(authToken ?: "", searchQuery.text, filterStatus, filterUrgency, true)
    }

    LaunchedEffect(Unit) {
        isLoading = true
        if (uiStateAuth.auth !is AuthUIState.Success) {
            RouteHelper.to(navController, ConstHelper.RouteNames.Home.path, true)
            return@LaunchedEffect
        }
        fetchTodosData()
    }

    // Trigger ketika filter berubah
    LaunchedEffect(filterStatus, filterUrgency) {
        if(authToken != null) fetchTodosData()
    }

    // Trigger ketika user scroll ke paling bawah
    LaunchedEffect(isScrolledToEnd) {
        if (isScrolledToEnd && !isLoading && authToken != null) {
            todoViewModel.loadNextPage(authToken!!)
        }
    }

    LaunchedEffect(uiStateTodo.todos) {
        if (uiStateTodo.todos !is TodosUIState.Loading) {
            isLoading = false
            todos = if (uiStateTodo.todos is TodosUIState.Success) {
                (uiStateTodo.todos as TodosUIState.Success).data
            } else {
                emptyList()
            }
        }
    }

    fun onLogout(token: String){
        isLoading = true
        authViewModel.logout(token)
    }

    LaunchedEffect(uiStateAuth.authLogout) {
        if (uiStateAuth.authLogout !is AuthLogoutUIState.Loading) {
            RouteHelper.to(navController, ConstHelper.RouteNames.AuthLogin.path, true)
        }
    }

    val menuItems = listOf(
        TopAppBarMenuItem(text = "Profile", icon = Icons.Filled.Person, route = ConstHelper.RouteNames.Profile.path),
        TopAppBarMenuItem(text = "Logout", icon = Icons.AutoMirrored.Filled.Logout, route = null, onClick = { onLogout(authToken ?: "") })
    )

    fun onOpen(todoId: String) {
        RouteHelper.to(navController = navController, destination = "todos/${todoId}")
    }

    Column(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background)) {
        TopAppBarComponent(
            navController = navController, title = "Todos", showBackButton = false,
            customMenuItems = menuItems, withSearch = true, searchQuery = searchQuery,
            onSearchQueryChange = { query -> searchQuery = query },
            onSearchAction = { fetchTodosData() }
        )

        // Filter Chips Row
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = filterStatus == null && filterUrgency == null,
                onClick = { filterStatus = null; filterUrgency = null },
                label = { Text("Semua") }
            )
            FilterChip(
                selected = filterStatus == true,
                onClick = { filterStatus = if (filterStatus == true) null else true },
                label = { Text("Selesai") }
            )
            FilterChip(
                selected = filterStatus == false,
                onClick = { filterStatus = if (filterStatus == false) null else false },
                label = { Text("Belum Selesai") }
            )
            FilterChip(
                selected = filterUrgency == "Low",
                onClick = { filterUrgency = if (filterUrgency == "Low") null else "Low" },
                label = { Text("Low") }
            )
            FilterChip(
                selected = filterUrgency == "Medium",
                onClick = { filterUrgency = if (filterUrgency == "Medium") null else "Medium" },
                label = { Text("Medium") }
            )
            FilterChip(
                selected = filterUrgency == "High",
                onClick = { filterUrgency = if (filterUrgency == "High") null else "High" },
                label = { Text("High") }
            )
        }

        Box(modifier = Modifier.weight(1f)) {
            if (isLoading && todos.isEmpty()) {
                LoadingUI()
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    items(todos) { todo ->
                        TodoItemUI(todo, ::onOpen)
                    }
                    if (isLoading && todos.isNotEmpty()) {
                        item { CircularProgressIndicator(modifier = Modifier.padding(16.dp)) }
                    }
                    if (todos.isEmpty() && !isLoading) {
                        item { Text("Tidak ada data", modifier = Modifier.padding(16.dp)) }
                    }
                }
            }

            FloatingActionButton(
                onClick = { RouteHelper.to(navController, ConstHelper.RouteNames.TodosAdd.path) },
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Tambah Todo")
            }
        }
        BottomNavComponent(navController = navController)
    }
}

@Composable
fun TodoItemUI(todo: ResponseTodoData, onOpen: (String) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).clickable { onOpen(todo.id) },
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.cardElevation(4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
            AsyncImage(
                model = ToolsHelper.getTodoImage(todo.id, todo.updatedAt),
                contentDescription = todo.title,
                placeholder = painterResource(R.drawable.img_placeholder),
                error = painterResource(R.drawable.img_placeholder),
                modifier = Modifier.size(70.dp).clip(MaterialTheme.shapes.medium),
                contentScale = ContentScale.Crop
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(text = todo.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = todo.description, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(modifier = Modifier.height(4.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.clip(RoundedCornerShape(50)).background(if (todo.isDone) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.tertiaryContainer).padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (todo.isDone) "Selesai" else "Belum",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (todo.isDone) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.errorContainer).padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = todo.urgency,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
        }
    }
}