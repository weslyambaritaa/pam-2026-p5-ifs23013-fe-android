package org.delcom.pam_p5_ifs23013.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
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
import org.delcom.pam_p5_ifs23013.ui.viewmodels.AuthLogoutUIState
import org.delcom.pam_p5_ifs23013.ui.viewmodels.AuthUIState
import org.delcom.pam_p5_ifs23013.ui.viewmodels.AuthViewModel
import org.delcom.pam_p5_ifs23013.ui.viewmodels.ProfileUIState
import org.delcom.pam_p5_ifs23013.ui.viewmodels.TodoActionUIState
import org.delcom.pam_p5_ifs23013.ui.viewmodels.TodoViewModel
import java.io.File
import java.io.FileOutputStream

@Composable
fun ProfileScreen(
    navController: NavHostController,
    snackbarHost: SnackbarHostState,
    authViewModel: AuthViewModel,
    todoViewModel: TodoViewModel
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
        todoViewModel.getProfile(authToken ?: "")
    }

    LaunchedEffect(uiStateTodo.profile) {
        if(uiStateTodo.profile !is ProfileUIState.Loading){
            isLoading = false
            if(uiStateTodo.profile is ProfileUIState.Success){
                profile = (uiStateTodo.profile as ProfileUIState.Success).data
            }
        }
    }

    // Handle Response Update
    // Handle Response Update
    LaunchedEffect(uiStateTodo.userChange, uiStateTodo.userPhotoChange) {
        // Jika Update Info / Update Password Sukses
        if (uiStateTodo.userChange is TodoActionUIState.Success) {
            val msg = (uiStateTodo.userChange as TodoActionUIState.Success).message
            SuspendHelper.showSnackBar(snackbarHost, SuspendHelper.SnackBarType.SUCCESS, msg)
            todoViewModel.getProfile(authToken ?: "") // Refresh
            todoViewModel.resetActionStates() // Reset state
        }
        // Jika Update Foto Sukses
        else if (uiStateTodo.userPhotoChange is TodoActionUIState.Success) {
            val msg = (uiStateTodo.userPhotoChange as TodoActionUIState.Success).message
            SuspendHelper.showSnackBar(snackbarHost, SuspendHelper.SnackBarType.SUCCESS, msg)
            todoViewModel.getProfile(authToken ?: "") // Refresh
            todoViewModel.resetActionStates() // Reset state
        }
        // Jika Update Info / Password Error
        else if (uiStateTodo.userChange is TodoActionUIState.Error) {
            val err = (uiStateTodo.userChange as TodoActionUIState.Error).message
            SuspendHelper.showSnackBar(snackbarHost, SuspendHelper.SnackBarType.ERROR, err)
            todoViewModel.resetActionStates() // Reset state
        }
        // Jika Update Foto Error
        else if (uiStateTodo.userPhotoChange is TodoActionUIState.Error) {
            val err = (uiStateTodo.userPhotoChange as TodoActionUIState.Error).message
            SuspendHelper.showSnackBar(snackbarHost, SuspendHelper.SnackBarType.ERROR, err)
            todoViewModel.resetActionStates() // Reset state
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

    // Ubah File URI ke File Fisik untuk Multipart Upload
    fun getFileFromUri(uri: Uri): File? {
        val inputStream = context.contentResolver.openInputStream(uri) ?: return null
        val file = File(context.cacheDir, "temp_profile.jpg")
        val outputStream = FileOutputStream(file)
        inputStream.copyTo(outputStream)
        return file
    }

    val launcherPhoto = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            val file = getFileFromUri(it)
            if (file != null && authToken != null) {
                val reqFile = file.asRequestBody("image/jpeg".toMediaTypeOrNull())
                val part = MultipartBody.Part.createFormData("file", file.name, reqFile)
                todoViewModel.putUserMePhoto(authToken!!, part)
            }
        }
    }

    if(isLoading || profile == null){
        LoadingUI()
        return
    }

    val menuItems = listOf(
        TopAppBarMenuItem(text = "Logout", icon = Icons.AutoMirrored.Filled.Logout, route = null, onClick = { onLogout(authToken ?: "") })
    )

    Column(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background)) {
        TopAppBarComponent(navController = navController, title = "Profile", showBackButton = false, customMenuItems = menuItems)

        Box(modifier = Modifier.weight(1f)) {
            ProfileUI(
                profile = profile!!,
                onChangePhoto = { launcherPhoto.launch("image/*") },
                onSaveInfo = { name, username, about ->
                    todoViewModel.putUserMe(authToken!!, name, username, about)
                },
                onSavePassword = { old, new ->
                    todoViewModel.putUserMePassword(authToken!!, old, new)
                }
            )
        }
        BottomNavComponent(navController = navController)
    }
}

@Composable
fun ProfileUI(
    profile: ResponseUserData,
    onChangePhoto: () -> Unit,
    onSaveInfo: (String, String, String) -> Unit,
    onSavePassword: (String, String) -> Unit
){
    var name by remember { mutableStateOf(profile.name) }
    var username by remember { mutableStateOf(profile.username) }
    var about by remember { mutableStateOf(profile.about ?: "") }

    var oldPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)
    ) {
        // Foto Profil Header
        Box(
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AsyncImage(
                    model = ToolsHelper.getUserImage(profile.id, profile.updatedAt),
                    contentDescription = "Photo Profil",
                    placeholder = painterResource(R.drawable.img_placeholder),
                    error = painterResource(R.drawable.img_placeholder),
                    modifier = Modifier
                        .size(110.dp).clip(CircleShape).border(3.dp, Color.LightGray, CircleShape)
                        .clickable { onChangePhoto() }
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text("Ketuk foto untuk mengubah", fontSize = 12.sp, color = Color.Gray)
            }
        }

        HorizontalDivider()
        Spacer(modifier = Modifier.height(16.dp))

        // Form Info Akun
        Text("Informasi Akun", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Username") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(value = about, onValueChange = { about = it }, label = { Text("Tentang (About)") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = { onSaveInfo(name, username, about) }, modifier = Modifier.fillMaxWidth()) {
            Text("Simpan Informasi")
        }

        Spacer(modifier = Modifier.height(24.dp))
        HorizontalDivider()
        Spacer(modifier = Modifier.height(16.dp))

        // Form Ganti Password
        Text("Ganti Sandi", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = oldPassword, onValueChange = { oldPassword = it },
            label = { Text("Sandi Lama") }, modifier = Modifier.fillMaxWidth(),
            visualTransformation = PasswordVisualTransformation()
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = newPassword, onValueChange = { newPassword = it },
            label = { Text("Sandi Baru") }, modifier = Modifier.fillMaxWidth(),
            visualTransformation = PasswordVisualTransformation()
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = { onSavePassword(oldPassword, newPassword) },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
        ) {
            Text("Perbarui Sandi")
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}