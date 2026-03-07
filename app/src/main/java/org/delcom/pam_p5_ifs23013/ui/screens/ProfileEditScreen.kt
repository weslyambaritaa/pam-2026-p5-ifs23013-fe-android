package org.delcom.pam_p5_ifs23013.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import org.delcom.pam_p5_ifs23013.helper.AlertHelper
import org.delcom.pam_p5_ifs23013.helper.AlertState
import org.delcom.pam_p5_ifs23013.helper.AlertType
import org.delcom.pam_p5_ifs23013.helper.ConstHelper
import org.delcom.pam_p5_ifs23013.helper.RouteHelper
import org.delcom.pam_p5_ifs23013.helper.SuspendHelper
import org.delcom.pam_p5_ifs23013.ui.components.LoadingUI
import org.delcom.pam_p5_ifs23013.ui.components.TopAppBarComponent
import org.delcom.pam_p5_ifs23013.ui.viewmodels.*

@Composable
fun ProfileEditScreen(
    navController: NavHostController,
    snackbarHost: SnackbarHostState,
    authViewModel: AuthViewModel,
    todoViewModel: TodoViewModel
) {
    val uiStateAuth by authViewModel.uiState.collectAsState()
    val uiStateTodo by todoViewModel.uiState.collectAsState()

    var isLoading by remember { mutableStateOf(false) }
    var authToken by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if(uiStateAuth.auth !is AuthUIState.Success){
            RouteHelper.to(navController, ConstHelper.RouteNames.Home.path, true)
            return@LaunchedEffect
        }
        authToken = (uiStateAuth.auth as AuthUIState.Success).data.authToken
    }

    LaunchedEffect(uiStateTodo.userChange) {
        when (val state = uiStateTodo.userChange) {
            is TodoActionUIState.Success -> {
                isLoading = false
                SuspendHelper.showSnackBar(snackbarHost, SuspendHelper.SnackBarType.SUCCESS, state.message)
                todoViewModel.getProfile(authToken ?: "")
                todoViewModel.resetActionStates() // RESET DI SINI
                RouteHelper.back(navController)
            }
            is TodoActionUIState.Error -> {
                isLoading = false
                SuspendHelper.showSnackBar(snackbarHost, SuspendHelper.SnackBarType.ERROR, state.message)
                todoViewModel.resetActionStates() // RESET DI SINI
            }
            else -> {}
        }
    }

    val profileState = uiStateTodo.profile
    if (profileState !is ProfileUIState.Success || isLoading) {
        LoadingUI()
        return
    }

    val profile = profileState.data
    var dataName by remember { mutableStateOf(profile.name) }
    var dataUsername by remember { mutableStateOf(profile.username) }
    var dataAbout by remember { mutableStateOf(profile.about ?: "") }
    val alertState = remember { mutableStateOf(AlertState()) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopAppBarComponent(navController = navController, title = "Edit Profil", showBackButton = true)

        Box(modifier = Modifier.weight(1f)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                OutlinedTextField(
                    value = dataName, onValueChange = { dataName = it },
                    label = { Text("Nama Lengkap") }, modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = dataUsername, onValueChange = { dataUsername = it },
                    label = { Text("Username") }, modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = dataAbout, onValueChange = { dataAbout = it },
                    label = { Text("Tentang Saya (About)") },
                    modifier = Modifier.fillMaxWidth().height(120.dp),
                    maxLines = 4, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done)
                )
            }

            FloatingActionButton(
                onClick = {
                    if (dataName.isEmpty() || dataUsername.isEmpty()) {
                        AlertHelper.show(alertState, AlertType.ERROR, "Nama dan Username tidak boleh kosong!")
                        return@FloatingActionButton
                    }
                    isLoading = true
                    todoViewModel.putUserMe(authToken ?: "", dataName, dataUsername, dataAbout)
                },
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Save, contentDescription = "Simpan")
            }
        }
    }

    if (alertState.value.isVisible) {
        AlertDialog(
            onDismissRequest = { AlertHelper.dismiss(alertState) },
            title = { Text(alertState.value.type.title) },
            text = { Text(alertState.value.message) },
            confirmButton = { TextButton(onClick = { AlertHelper.dismiss(alertState) }) { Text("OK") } }
        )
    }
}