package kevin.narvaez.com.approstrosister.pages

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import kevin.narvaez.com.approstrosister.AuthState
import kevin.narvaez.com.approstrosister.AuthViewModel
import kevin.narvaez.com.approstrosister.ui.theme.Black
import kevin.narvaez.com.approstrosister.ui.theme.Blue
import kevin.narvaez.com.approstrosister.ui.theme.Celeste
import kevin.narvaez.com.approstrosister.ui.theme.Grey
import kevin.narvaez.com.approstrosister.ui.theme.TextGrey
import kevin.narvaez.com.approstrosister.ui.theme.White

@Composable
fun ForgotPassword(modifier: Modifier = Modifier, navController: NavController, authViewModel: AuthViewModel) {
    var email by remember {
        mutableStateOf("")
    }

    val authState = authViewModel.authState.observeAsState()
    val context = LocalContext.current
    val canSendPasswordReset by authViewModel.canSendPasswordReset.observeAsState(true)
    val passwordResetRemainingTime by authViewModel.passwordResetRemainingTime.observeAsState(0)


    LaunchedEffect(authState.value) {
        when(authState.value) {
            is AuthState.Error -> Toast.makeText(context, (authState.value as AuthState.Error).message, Toast.LENGTH_SHORT).show()
            else -> Unit
        }
    }

    Column(modifier = Modifier.background(Celeste)) {
        Column(modifier = Modifier.weight(0.10f).fillMaxSize()) {

        }
        Column(
            modifier = Modifier
                .weight(0.90f)
                .fillMaxSize()
                .clip(
                    RoundedCornerShape(
                        topStart = 30.dp,
                        topEnd = 30.dp
                    )
                )
                .background(Grey)
                .padding(35.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                IconButton(onClick = {
                    authViewModel.clearAuthState()
                    navController.navigate("login")
                }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Default.ArrowBack,
                        contentDescription = "Atrás",
                        tint = Blue
                    )
                }
                TextButton(
                    contentPadding = PaddingValues(0.dp),
                    onClick = {
                        authViewModel.clearAuthState()
                        navController.navigate("login")
                    }
                ) {
                    Text(text = "Regresar", color = Blue, fontSize = 17.sp)
                }
            }

            Column(
                modifier = Modifier.padding(top = 30.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // TÍTULO PRINCIPAL
                Text(
                    text = "Recuperar contraseña",
                    color = Celeste,
                    fontSize = 37.sp,
                    lineHeight = 24.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(18.dp))

                // SUBTÍTULO
                Text(
                    text = "Ingresa tu correo electrónico para recibir un link de acceso temporal",
                    color = TextGrey,
                    fontSize = 26.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                Spacer(modifier = Modifier.height(32.dp))

                // CAMPO EMAIL
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = email,
                    onValueChange = {
                        email = it
                    },
                    label = null,
                    placeholder = { Text("Email") },
                    shape = RoundedCornerShape(40.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = White,
                        focusedBorderColor = Celeste,
                        focusedContainerColor = White,
                        unfocusedContainerColor = White,
                        focusedTextColor = Black,
                        unfocusedTextColor = Black
                    ),
                )

                Spacer(modifier = Modifier.height(24.dp))

                // BOTÓN ENVIAR
                Button(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        authViewModel.resetPassword(email)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Blue,
                        disabledContentColor = White,
                        disabledContainerColor = TextGrey
                    ),
                    enabled = authState.value != AuthState.Loading && canSendPasswordReset && email.isNotEmpty()
                ) {
                    Text(
                        text = when {
                            authState.value == AuthState.Loading -> "Enviando..."
                            !canSendPasswordReset && passwordResetRemainingTime > 0 -> "Esperar ${passwordResetRemainingTime}s"
                            !canSendPasswordReset -> "Enviado recientemente"
                            else -> "Enviar link de recuperación"
                        },
                        color = White
                    )
                }

                // MANEJO DE ESTADOS
                when (authState.value) {
                    is AuthState.AccountCreated -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(top = 24.dp)
                        ) {
                            Text(
                                text = "Link de recuperación enviado",
                                color = Celeste,
                                fontSize = 18.sp,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Revisa tu email y sigue las instrucciones",
                                color = TextGrey,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 8.dp)
                            )

                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }

                    is AuthState.Error -> {
                        Text(
                            text = (authState.value as AuthState.Error).message,
                            color = Color.Red,
                            fontSize = 16.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 16.dp)
                        )
                    }

                    else -> Unit
                }


            }
        }
    }
}
