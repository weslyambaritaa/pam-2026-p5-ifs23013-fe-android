package org.delcom.pam_p5_ifs23013.ui.screens.todos

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    // Ambil data dari viewmodel
    val uiStateAuth by authViewModel.uiState.collectAsState()
    val uiStateTodo by todoViewModel.uiState.collectAsState()

    var isLoading by remember { mutableStateOf(false) }
    var searchQuery by remember {
        mutableStateOf(TextFieldValue(""))
    }

    // [NEW] Variabel State untuk Pagination dan Filter
    var page by remember { mutableStateOf(1) }
    var filterStatus by remember { mutableStateOf("semua") }
    var filterUrgency by remember { mutableStateOf("semua") }
    val perPage = 10

    // Muat data
    var todos by remember { mutableStateOf<List<ResponseTodoData>>(emptyList()) }
    var authToken by remember { mutableStateOf<String?>(null) }

    fun fetchTodosData() {
        isLoading = true

        authToken = (uiStateAuth.auth as AuthUIState.Success).data.authToken

        // [MODIFIED] Menyisipkan parameter pagination & filter saat fetch data
        todoViewModel.getAllTodos(
            authToken = authToken ?: "",
            search = searchQuery.text,
            page = page,
            perPage = perPage,
            filter = filterStatus,
            urgency = filterUrgency
        )
    }

    // Picu pengambilan data saat komponen pertama dimuat,
    // atau saat page/filter berubah.
    LaunchedEffect(page, filterStatus, filterUrgency) {
        if (uiStateAuth.auth !is AuthUIState.Success) {
            RouteHelper.to(
                navController,
                ConstHelper.RouteNames.Home.path,
                true
            )
            return@LaunchedEffect
        }
        fetchTodosData()
    }

    // Picu ketika terjadi perubahan data todos dari server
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
            RouteHelper.to(
                navController,
                ConstHelper.RouteNames.AuthLogin.path,
                true
            )
        }
    }

    // Tampilkan halaman loading
    if (isLoading && todos.isEmpty()) {
        LoadingUI()
        // Sengaja tidak me-return jika sedang pindah halaman namun data lama masih ada
        // agar tidak terlalu berkedip (flicker).
    }

    // Menu Top App Bar
    val menuItems = listOf(
        TopAppBarMenuItem(
            text = "Profile",
            icon = Icons.Filled.Person,
            route = ConstHelper.RouteNames.Profile.path
        ),
        TopAppBarMenuItem(
            text = "Logout",
            icon = Icons.AutoMirrored.Filled.Logout,
            route = null,
            onClick = {
                onLogout(authToken ?: "")
            }
        )
    )

    fun onOpen(todoId: String) {
        RouteHelper.to(
            navController = navController,
            destination = "todos/${todoId}"
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top App Bar
        TopAppBarComponent(
            navController = navController,
            title = "Todos",
            showBackButton = false,
            customMenuItems = menuItems,
            withSearch = true,
            searchQuery = searchQuery,
            onSearchQueryChange = { query ->
                searchQuery = query
            },
            onSearchAction = {
                // Reset ke halaman 1 ketika pencarian diubah
                page = 1
                fetchTodosData()
            }
        )

        // [NEW] Bagian Kontrol Filter Status dan Urgensi
        FilterControlsUI(
            currentFilterStatus = filterStatus,
            currentFilterUrgency = filterUrgency,
            onFilterStatusChanged = { newStatus ->
                filterStatus = newStatus
                page = 1 // reset halaman ke 1 setiap filter diubah
            },
            onFilterUrgencyChanged = { newUrgency ->
                filterUrgency = newUrgency
                page = 1
            }
        )

        // Content
        Box(
            modifier = Modifier.weight(1f)
        ) {
            TodosUI(
                todos = todos,
                page = page,
                onOpen = ::onOpen,
                onNextPage = { page++ },
                onPrevPage = { if (page > 1) page-- },
                hasNextPage = todos.size == perPage // Jika jumlah yg diterima = perPage, kemungkinan ada data selanjutya
            )

            // Floating Action Button
            FloatingActionButton(
                onClick = {
                    RouteHelper.to(
                        navController,
                        ConstHelper.RouteNames.TodosAdd.path
                    )
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Tambah Todo"
                )
            }
        }
        // Bottom Nav
        BottomNavComponent(navController = navController)
    }
}

// [NEW] UI Komponen untuk Filter Status dan Urgensi
@Composable
fun FilterControlsUI(
    currentFilterStatus: String,
    currentFilterUrgency: String,
    onFilterStatusChanged: (String) -> Unit,
    onFilterUrgencyChanged: (String) -> Unit
) {
    var expandedStatus by remember { mutableStateOf(false) }
    var expandedUrgency by remember { mutableStateOf(false) }

    val statusOptions = listOf("semua", "selesai", "belum")
    val urgencyOptions = listOf("semua", "high", "medium", "low")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Dropdown Status
        Box(modifier = Modifier.weight(1f)) {
            OutlinedButton(
                onClick = { expandedStatus = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "Status: ${currentFilterStatus.replaceFirstChar { it.uppercase() }}",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 12.sp
                )
                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
            }
            DropdownMenu(
                expanded = expandedStatus,
                onDismissRequest = { expandedStatus = false }
            ) {
                statusOptions.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option.replaceFirstChar { it.uppercase() }) },
                        onClick = {
                            onFilterStatusChanged(option)
                            expandedStatus = false
                        }
                    )
                }
            }
        }

        // Dropdown Urgensi
        Box(modifier = Modifier.weight(1f)) {
            OutlinedButton(
                onClick = { expandedUrgency = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "Urgensi: ${currentFilterUrgency.replaceFirstChar { it.uppercase() }}",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 12.sp
                )
                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
            }
            DropdownMenu(
                expanded = expandedUrgency,
                onDismissRequest = { expandedUrgency = false }
            ) {
                urgencyOptions.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option.replaceFirstChar { it.uppercase() }) },
                        onClick = {
                            onFilterUrgencyChanged(option)
                            expandedUrgency = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun TodosUI(
    todos: List<ResponseTodoData>,
    page: Int,
    onOpen: (String) -> Unit,
    onNextPage: () -> Unit,
    onPrevPage: () -> Unit,
    hasNextPage: Boolean
) {
    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            items(todos) { todo ->
                TodoItemUI(
                    todo,
                    onOpen
                )
            }

            // Jarak tambahan untuk Floating Action Button agar item tidak tertutup
            item {
                Spacer(modifier = Modifier.height(80.dp))
            }
        }

        if (todos.isEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = MaterialTheme.shapes.medium,
                elevation = CardDefaults.cardElevation(4.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Text(
                    text = "Tidak ada data!",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                )
            }
        }

        // [NEW] Kontrol Pagination di bagian bawah
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onPrevPage,
                enabled = page > 1, // Disable jika di halaman 1
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Sebelumnya")
            }

            Text("Halaman $page", fontWeight = FontWeight.SemiBold)

            Button(
                onClick = onNextPage,
                enabled = hasNextPage, // Disable jika data yang diterima kurang dari perPage (berarti halaman terakhir)
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Selanjutnya")
            }
        }
    }
}

@Composable
fun TodoItemUI(
    todo: ResponseTodoData,
    onOpen: (String) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .clickable {
                onOpen(todo.id)
            },
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.cardElevation(4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {

            AsyncImage(
                model = ToolsHelper.getTodoImage(todo.id, todo.updatedAt),
                contentDescription = todo.title,
                placeholder = painterResource(R.drawable.img_placeholder),
                error = painterResource(R.drawable.img_placeholder),
                modifier = Modifier
                    .size(70.dp)
                    .clip(MaterialTheme.shapes.medium),
                contentScale = ContentScale.Crop
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
            ) {
                Text(
                    text = todo.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = todo.description,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Badge Status Selesai / Belum Selesai
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (todo.isDone)
                                    MaterialTheme.colorScheme.secondaryContainer
                                else
                                    MaterialTheme.colorScheme.tertiaryContainer
                            )
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (todo.isDone) "Selesai" else "Belum",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (todo.isDone)
                                MaterialTheme.colorScheme.onSecondaryContainer
                            else
                                MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }

                    // [NEW] Badge Tingkat Urgensi (SUDAH DIPERBAIKI ANTI-NULL)
                    val safeUrgency = todo.urgency ?: "low" // Pelindung jika data dari server kosong

                    val (urgencyColor, urgencyTextColor) = when (safeUrgency.lowercase()) {
                        "high" -> Pair(Color(0xFFFFCDD2), Color(0xFFC62828))
                        "medium" -> Pair(Color(0xFFFFE0B2), Color(0xFFEF6C00))
                        else -> Pair(Color(0xFFE0E0E0), Color(0xFF424242))
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(urgencyColor)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = safeUrgency.replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = urgencyTextColor
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Light Mode")
@Composable
fun PreviewTodosUI() {
    // DelcomTheme { ... }
}