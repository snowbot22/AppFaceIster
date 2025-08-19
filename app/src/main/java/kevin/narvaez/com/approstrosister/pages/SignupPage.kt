package kevin.narvaez.com.approstrosister.pages

import android.widget.Button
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import kevin.narvaez.com.approstrosister.AuthViewModel
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import kevin.narvaez.com.approstrosister.AuthState
import kevin.narvaez.com.approstrosister.ui.theme.Black
import kevin.narvaez.com.approstrosister.ui.theme.Blue
import kevin.narvaez.com.approstrosister.ui.theme.Celeste
import kevin.narvaez.com.approstrosister.ui.theme.Grey
import kevin.narvaez.com.approstrosister.ui.theme.TextGrey
import kevin.narvaez.com.approstrosister.ui.theme.White
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowBackIos
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.filled.Email
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation


@Composable
fun SignupPage(modifier: Modifier= Modifier, navController: NavController, authViewModel: AuthViewModel) {
    var email by remember{
        mutableStateOf("")
    }

    var password by remember {
        mutableStateOf("")
    }
    
    var confirmPassword by remember {
        mutableStateOf("")
    }

    var phone by remember {
        mutableStateOf("")
    }

    var isPasswordVisible by remember {
        mutableStateOf(false)
    }

    var isConfirmPasswordVisible by remember {
        mutableStateOf(false)
    }


    val authState= authViewModel.authState.observeAsState()
    val context = LocalContext.current
    val canResendEmail by authViewModel.canResendEmail.observeAsState(true)
    val remainingTime by authViewModel.remainingTime.observeAsState(0)


    LaunchedEffect(authState.value) {
        when(authState.value){
            is AuthState.Authenticated -> navController.navigate("home")
            else -> Unit
        }
    }

    Column (modifier = Modifier.background(Celeste)) {
        Column(modifier = Modifier
            .weight(0.10f)
            .fillMaxSize()) {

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
                .padding(35.dp), horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row (modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                IconButton(onClick = {
                    authViewModel.clearTempCredentials()
                    authViewModel.clearAuthState()
                    navController.navigate("login")
                }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Default.ArrowBack,
                        contentDescription = "Atrás",
                        tint = Blue
                    )
                }
                TextButton(contentPadding = PaddingValues(0.dp),onClick = {
                    authViewModel.clearTempCredentials()
                    authViewModel.clearAuthState()
                    navController.navigate("login")
                }) {
                    Text(text = "Regresar", color= Blue, fontSize = 17.sp)

                }
            }
            Column (modifier = Modifier.padding(top = 30.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Registrarme",
                    color = Celeste,
                    fontSize = 37.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(18.dp))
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
                Spacer(modifier = Modifier.height(18.dp))
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = password,
                    onValueChange = {
                        password = it
                    },
                    label = null,
                    placeholder = { Text("Contraseña") },
                    shape = RoundedCornerShape(40.dp),
                    visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = {
                            isPasswordVisible = !isPasswordVisible
                        }) {
                            Icon(
                                imageVector = if (isPasswordVisible) Icons.Default.RemoveRedEye else Icons.Default.VisibilityOff,
                                contentDescription = if (isPasswordVisible) "Ocultar contraseña" else "Mostrar contraseña",
                                tint = if (isPasswordVisible) Celeste else Blue
                            )
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = White,
                        focusedBorderColor = Celeste,
                        focusedContainerColor = White,
                        unfocusedContainerColor = White,
                        focusedTextColor = Black,
                        unfocusedTextColor = Black
                    ),
                )
                Spacer(modifier = Modifier.height(18.dp))
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = confirmPassword,
                    onValueChange = {
                        confirmPassword = it
                    },
                    label = null,
                    placeholder = { Text("Confirmar Contraseña") },
                    shape = RoundedCornerShape(40.dp),
                    visualTransformation = if (isConfirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = {
                            isConfirmPasswordVisible = !isConfirmPasswordVisible
                        }) {
                            Icon(
                                imageVector = if (isPasswordVisible) Icons.Default.RemoveRedEye else Icons.Default.VisibilityOff,
                                contentDescription = if (isConfirmPasswordVisible) "Ocultar contraseña" else "Mostrar contraseña",
                                tint = if (isPasswordVisible) Celeste else Blue
                            )
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = White,
                        focusedBorderColor = Celeste,
                        focusedContainerColor = White,
                        unfocusedContainerColor = White,
                        focusedTextColor = Black,
                        unfocusedTextColor = Black
                    ),
                )
                Spacer(modifier = Modifier.height(18.dp))
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = phone,
                    onValueChange = {
                        phone = it
                    },
                    label = null,
                    placeholder = { Text("Número de Teléfono") },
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
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    modifier = Modifier.fillMaxWidth(), onClick = {
                        authViewModel.signup(email, password, confirmPassword, phone)
                    }, colors = ButtonDefaults.buttonColors(
                        containerColor = Blue,
                        disabledContentColor = Blue,
                        disabledContainerColor = TextGrey
                    ), enabled = authState.value != AuthState.Loading
                ) {
                    Text(text = "Registrarme", color = White)
                }

                when (authState.value) {
                    is AuthState.AccountCreated -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(top = 24.dp)
                        ) {
                            Text(
                                text = "Debes confirmar tu cuenta antes de iniciar sesión",
                                color = Black,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Revisa tu email",
                                color = TextGrey,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            Button(
                                onClick = { authViewModel.resendEmailVerification() },
                                enabled = canResendEmail,
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = Blue)
                            ) {
                                Text(
                                    if (remainingTime > 0) "Esperar ${remainingTime}s"
                                    else "Reenviar Email",
                                    color = White
                                )
                            }
                        }
                    }

                    is AuthState.Error ->{
                        Text(
                            text = "${(authState.value as AuthState.Error).message}",
                            color= Color.Red,
                            fontSize = 20.sp
                        )
                    }

                    else -> Unit
                }

            }
        }
    }
}