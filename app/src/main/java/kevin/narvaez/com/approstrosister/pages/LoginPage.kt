package kevin.narvaez.com.approstrosister.pages

import android.widget.Button
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import kevin.narvaez.com.approstrosister.AuthViewModel
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import kevin.narvaez.com.approstrosister.AuthState
import kevin.narvaez.com.approstrosister.ui.theme.Black
import kevin.narvaez.com.approstrosister.ui.theme.Blue
import kevin.narvaez.com.approstrosister.ui.theme.Celeste
import kevin.narvaez.com.approstrosister.ui.theme.Grey
import kevin.narvaez.com.approstrosister.ui.theme.TextGrey
import kevin.narvaez.com.approstrosister.ui.theme.White
import kotlin.contracts.contract

@Composable
fun LoginPage(modifier: Modifier= Modifier, navController: NavController, authViewModel: AuthViewModel) {

    var email by remember {
        mutableStateOf("")
    }

    var password by remember {
        mutableStateOf("")
    }

    val authState= authViewModel.authState.observeAsState()
    val context = LocalContext.current


    var isPasswordVisible by remember {
        mutableStateOf(false)
    }

    LaunchedEffect(authState.value) {
        when(authState.value){
            is AuthState.Authenticated -> navController.navigate("home")
            else -> Unit
        }

    }

    Column (modifier= modifier
        .fillMaxSize()
        .background(Celeste), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Column(modifier = Modifier
            .weight(0.2f)
            .fillMaxSize()
            .padding(26.dp), verticalArrangement = Arrangement.Center) {
            Text("¡Hola!", fontSize = 45.sp, color = White, fontWeight = FontWeight.Bold )
            Spacer(modifier = Modifier.height(10.dp))
            Text("Bienvenido a la app", fontSize = 20.sp, color = White, fontWeight = FontWeight.Bold)
        }

        Column (modifier = Modifier
            .fillMaxSize()
            .weight(0.8f)
            .clip(
                RoundedCornerShape(
                    topStart = 30.dp,
                    topEnd = 30.dp
                )
            )
            .background(Grey)
            .padding(35.dp) ) {
            Text("Login", fontSize = 37.sp, color= Celeste, fontWeight = FontWeight.Bold)
            Column (modifier = Modifier
                .padding(top = 30.dp)
                .fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                OutlinedTextField(modifier = Modifier.fillMaxWidth(),value = email, onValueChange = {
                    email= it
                }, label= null
                , placeholder = {Text(("Email"))}
                    , shape = RoundedCornerShape(40.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Celeste,
                        unfocusedBorderColor = White,
                        focusedContainerColor = White,
                        unfocusedContainerColor = White,
                        focusedTextColor = Black,
                        unfocusedTextColor = Black
                    ))
                Spacer(modifier= Modifier.height(16.dp))
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = password,
                    onValueChange = { password = it },
                    label = null,
                    placeholder = { Text("Contraseña") },
                    shape = RoundedCornerShape(40.dp),
                    visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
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

                TextButton(modifier = Modifier.align(Alignment.End) ,onClick = {
                    authViewModel.clearAuthState()
                    navController.navigate("forgotpassword")
                }) {
                    Text("¿Olvidaste tu contraseña?", color = Blue)
                }
                Spacer(modifier= Modifier.height(16.dp))
                Button(modifier = Modifier.fillMaxWidth(), onClick={
                    authViewModel.login(email,password)
                }, colors = ButtonDefaults.buttonColors(
                    containerColor = Blue,
                    disabledContentColor = Blue,
                    disabledContainerColor = TextGrey
                ) , enabled = authState.value != AuthState.Loading) {
                    Text(text = "Iniciar Sesión", color = White )
                }
                Spacer(modifier= Modifier.height(8.dp))
                Row (modifier= Modifier, verticalAlignment = Alignment.CenterVertically){
                    Text(text="¿No tienes cuenta?", color = TextGrey)
                    TextButton(onClick = {
                        authViewModel.clearAuthState()
                        navController.navigate("signup")
                    }) {
                        Text(text = "Darme de alta", color = Blue)
                    }
                }

                if(authState.value is AuthState.Error){
                    Text(
                        text=(authState.value as AuthState.Error).message,
                        color= Color.Red,
                        fontSize = 14.sp,
                        modifier= Modifier.padding(top=8.dp)
                    )
                }

            }
        }
    }
}




