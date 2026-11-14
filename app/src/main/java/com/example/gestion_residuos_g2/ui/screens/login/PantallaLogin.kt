package com.example.gestion_residuos_g2.ui.screens.login

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.gestion_residuos_g2.data.model.SesionConductor
import com.example.gestion_residuos_g2.data.network.ApiConductor
import com.example.gestion_residuos_g2.ui.theme.Gestion_residuos_g2Theme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PantallaLogin(onLoginCorrecto: (SesionConductor) -> Unit) {
    var correo by rememberSaveable { mutableStateOf("") }
    var contrasena by rememberSaveable { mutableStateOf("") }
    var cargando by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val contexto = LocalContext.current
    val scope = rememberCoroutineScope()

    val ejecutarLogin: () -> Unit = {
        if (!cargando) {
            cargando = true
            error = ""
            scope.launch {
                try {
                    val nuevaSesion = withContext(Dispatchers.IO) {
                        ApiConductor.iniciarSesion(correo.trim(), contrasena)
                    }
                    contrasena = ""
                    onLoginCorrecto(nuevaSesion)
                } catch (excepcion: Exception) {
                    error = ApiConductor.mensajeDeError(excepcion)
                } finally {
                    cargando = false
                }
            }
        }
    }

    val permisoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) ejecutarLogin()
        else error = "Permite el acceso a la red local para probar la conexión con Laravel."
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                "RSU CONDUCTOR",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Sistema de Gestión de Residuos Sólidos Urbanos",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(32.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Iniciar sesión", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text("Ingrese sus credenciales de acceso", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(22.dp))
                    OutlinedTextField(
                        value = correo,
                        onValueChange = { correo = it; error = "" },
                        label = { Text("Correo electrónico") },
                        singleLine = true,
                        enabled = !cargando,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(14.dp))
                    OutlinedTextField(
                        value = contrasena,
                        onValueChange = { contrasena = it; error = "" },
                        label = { Text("Contraseña") },
                        singleLine = true,
                        enabled = !cargando,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (error.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Text(error, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                    }
                    Spacer(Modifier.height(24.dp))
                    Button(
                        onClick = {
                            if (ApiConductor.necesitaPermisoRedLocal(contexto)) {
                                permisoLauncher.launch(ApiConductor.PERMISO_RED_LOCAL)
                            } else ejecutarLogin()
                        },
                        enabled = !cargando && correo.isNotBlank() && contrasena.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (cargando) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                        else Text("Iniciar sesión", fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(28.dp))
            Text("Municipalidad Distrital de José Leonardo Ortiz", style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text("Acceso exclusivo para personal autorizado", style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun PreviewPantallaLogin() {
    Gestion_residuos_g2Theme {
        PantallaLogin(onLoginCorrecto = {})
    }
}