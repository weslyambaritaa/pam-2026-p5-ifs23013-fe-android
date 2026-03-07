package org.delcom.pam_p5_ifs23013.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import org.delcom.pam_p5_ifs23013.R
import org.delcom.pam_p5_ifs23013.helper.ConstHelper
import org.delcom.pam_p5_ifs23013.helper.RouteHelper
import org.delcom.pam_p5_ifs23013.helper.SuspendHelper
import org.delcom.pam_p5_ifs23013.helper.ToolsHelper
import org.delcom.pam_p5_ifs23013.network.todos.data.ResponseUserData
import org.delcom.pam_p5_ifs23013.ui.components.BottomNavComponent
import org.delcom.pam_p5_ifs23013.ui.components.LoadingUI
import org.delcom.pam_p5_ifs23013.ui.components.TopAppBarComponent
import org.delcom.pam_p5_ifs23013.ui.components.TopAppBarMenuItem
import org.delcom.pam_p5_ifs23013.ui.viewmodels.*
import kotlin.time.Clock

@Composable
fun ProfileScreen(
    navController: NavHostController,
    authViewModel: AuthViewModel,
    todoViewModel: TodoViewModel,
    snackbarHost: SnackbarHostState = remember { SnackbarHostState() }
) {
    val uiStateAuth by authViewModel.uiState.collectAsState()
    val uiStateTodo by todoViewModel.uiState.collectAsState()

    var isLoading by remember { mutableStateOf(false) }
    var profile by remember { mutableStateOf<ResponseUserData?>(null) }
    var authToken by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        isLoading = true
        if(uiStateAuth.auth !is AuthUIState.Success){
            RouteHelper.to(navController, ConstHelper.RouteNames.Home.path, true)
            return@LaunchedEffect
        }
        authToken = (uiStateAuth.auth as AuthUIState.Success).data.authToken
        uiStateTodo.profileChange = TodoActionUIState.Loading
        uiStateTodo.passwordChange = TodoActionUIState.Loading
        uiStateTodo.photoChange = TodoActionUIState.Loading
        todoViewModel.getProfile(authToken ?: "")
    }

    LaunchedEffect(uiStateTodo.profile) {
        if(uiStateTodo.profile !is ProfileUIState.Loading){
            isLoading = false
            if(uiStateTodo.profile is ProfileUIState.Success){
                profile = (uiStateTodo.profile as ProfileUIState.Success).data
            }else{
                RouteHelper.to(navController, ConstHelper.RouteNames.Home.path, true)
            }
        }
    }

    // Tangani aksi berhasil untuk pembaruan profil, kata sandi, atau foto
    LaunchedEffect(uiStateTodo.profileChange, uiStateTodo.passwordChange, uiStateTodo.photoChange) {
        val states = listOf(uiStateTodo.profileChange, uiStateTodo.passwordChange, uiStateTodo.photoChange)
        states.forEach { state ->
            if (state is TodoActionUIState.Success) {
                todoViewModel.getProfile(authToken ?: "") // Refresh profil
                uiStateTodo.profileChange = TodoActionUIState.Loading // Reset
                uiStateTodo.passwordChange = TodoActionUIState.Loading
                uiStateTodo.photoChange = TodoActionUIState.Loading
                isLoading = false
            } else if (state is TodoActionUIState.Error) {
                isLoading = false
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

    if(isLoading || profile == null){
        LoadingUI()
        return
    }

    val menuItems = listOf(
        TopAppBarMenuItem(text = "Profile", icon = Icons.Filled.Person, route = ConstHelper.RouteNames.Profile.path),
        TopAppBarMenuItem(text = "Logout", icon = Icons.AutoMirrored.Filled.Logout, route = null, onClick = { onLogout(authToken ?: "") })
    )

    Column(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background)) {
        TopAppBarComponent(navController = navController, title = "Profile", showBackButton = false, customMenuItems = menuItems)

        Box(modifier = Modifier.weight(1f)) {
            ProfileUI(
                profile = profile!!,
                onChangePhoto = { file ->
                    isLoading = true
                    val filePart = ToolsHelper.uriToMultipart(context, file, "file")
                    todoViewModel.putUserMePhoto(authToken!!, filePart)
                },
                onEditProfile = { name, username, about ->
                    isLoading = true
                    todoViewModel.putUserMe(authToken!!, name, username, about)
                },
                onChangePassword = { oldPass, newPass ->
                    isLoading = true
                    todoViewModel.putUserMePassword(authToken!!, oldPass, newPass)
                }
            )
        }
        BottomNavComponent(navController = navController)
    }
}

@Composable
fun ProfileUI(
    profile: ResponseUserData,
    onChangePhoto: (Uri) -> Unit,
    onEditProfile: (String, String, String) -> Unit,
    onChangePassword: (String, String) -> Unit
){
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showPasswordDialog by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onChangePhoto(uri)
        }
    }

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Box(modifier = Modifier.fillMaxWidth().padding(top = 32.dp, bottom = 16.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {

                // Foto Profil dapat di-klik untuk diubah
                Box(contentAlignment = Alignment.BottomEnd) {
                    AsyncImage(
                        model = ToolsHelper.getUserImage(profile.id), // Cache issue workaround: add timestamp if needed
                        contentDescription = "Photo Profil",
                        placeholder = painterResource(R.drawable.img_placeholder),
                        error = painterResource(R.drawable.img_placeholder),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(110.dp)
                            .clip(CircleShape)
                            .border(3.dp, Color.White, CircleShape)
                            .clickable {
                                imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                    )
                    // Ikon pensil kecil di pojok foto
                    Box(modifier = Modifier.background(MaterialTheme.colorScheme.primary, CircleShape).padding(4.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Photo", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(text = profile.name, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(text = "@${profile.username}", fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

                Spacer(modifier = Modifier.height(24.dp))

                // Tentang
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "Tentang", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (!profile.about.isNullOrBlank()) profile.about else "Belum ada informasi tentang profil ini.",
                        fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(32.dp))

                // Tombol Aksi
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    OutlinedButton(onClick = { showEditProfileDialog = true }) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Profil", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Edit Profil")
                    }
                    OutlinedButton(onClick = { showPasswordDialog = true }) {
                        Icon(Icons.Default.Lock, contentDescription = "Ubah Sandi", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Ubah Sandi")
                    }
                }
            }
        }
    }

    if (showEditProfileDialog) {
        EditProfileDialog(
            profile = profile,
            onDismiss = { showEditProfileDialog = false },
            onSave = { name, username, about ->
                onEditProfile(name, username, about)
                showEditProfileDialog = false
            }
        )
    }

    if (showPasswordDialog) {
        EditPasswordDialog(
            onDismiss = { showPasswordDialog = false },
            onSave = { oldPass, newPass ->
                onChangePassword(oldPass, newPass)
                showPasswordDialog = false
            }
        )
    }
}

@Composable
fun EditProfileDialog(profile: ResponseUserData, onDismiss: () -> Unit, onSave: (String, String, String) -> Unit) {
    var name by remember { mutableStateOf(profile.name) }
    var username by remember { mutableStateOf(profile.username) }
    var about by remember { mutableStateOf(profile.about ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Profil") },
        text = {
            Column {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Username") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = about, onValueChange = { about = it }, label = { Text("Tentang") }, modifier = Modifier.fillMaxWidth(), maxLines = 3)
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name, username, about) }) { Text("Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
fun EditPasswordDialog(onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var oldPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ubah Kata Sandi") },
        text = {
            Column {
                OutlinedTextField(value = oldPassword, onValueChange = { oldPassword = it }, label = { Text("Sandi Lama") }, modifier = Modifier.fillMaxWidth(), visualTransformation = PasswordVisualTransformation())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = newPassword, onValueChange = { newPassword = it }, label = { Text("Sandi Baru") }, modifier = Modifier.fillMaxWidth(), visualTransformation = PasswordVisualTransformation())
            }
        },
        confirmButton = {
            Button(onClick = { onSave(oldPassword, newPassword) }, enabled = oldPassword.isNotBlank() && newPassword.isNotBlank()) { Text("Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}