package kevin.narvaez.com.approstrosister

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.google.firebase.firestore.FirebaseFirestore

class AuthViewModel : ViewModel(){

    private var currentUserRole: String = "usuario"

    fun isCurrentUserAdmin(): Boolean = currentUserRole == "admin"

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance("users")

    private val _authState = MutableLiveData<AuthState>()
    val authState: LiveData<AuthState> = _authState

    //VARIABLES PARA FUNCIONAMIENTO DE EMAILS DE VERIFICACION
    private var lastEmailSentTime= 0L
    private val EMAIL_COOLDOWN= 60_000L
    private val _canResendEmail = MutableLiveData<Boolean>(true)
    val canResendEmail: LiveData<Boolean> = _canResendEmail
    private val _remainingTime = MutableLiveData<Int>(0)
    val remainingTime: LiveData<Int> = _remainingTime
    private var tempUserEmail: String? = null
    private var tempUserPassword: String? = null
    val user: FirebaseUser? = FirebaseAuth.getInstance().currentUser

    //VAIRBALE PARA RESEND EMAIL REECUPERACION
    private var lastPasswordResetTime = 0L
    private val PASSWORD_RESET_COOLDOWN = 60_000L // 60 segundos
    private val _canSendPasswordReset = MutableLiveData<Boolean>(true)
    val canSendPasswordReset: LiveData<Boolean> = _canSendPasswordReset
    private val _passwordResetRemainingTime = MutableLiveData<Int>(0)
    val passwordResetRemainingTime: LiveData<Int> = _passwordResetRemainingTime


    init{
        checkAuthStatus()
    }

    //CHEQUEAR STATUS AUTORIZADO - DESAUTORIZADO
    fun checkAuthStatus(){
        val currentUser = auth.currentUser
        if(currentUser != null && currentUser.isEmailVerified == true){
            loadUserRoleAfterLogin(currentUser.uid)
        }
        else{
            _authState.value = AuthState.Unauthenticated
        }
    }

    //FUNCION LOGIN
    fun login(email: String, password: String){
        if(email.isEmpty() || password.isEmpty()){
            _authState.value= AuthState.Error("Los campos no pueden estar vacios")
            return
        }
        _authState.value= AuthState.Loading

        auth.signInWithEmailAndPassword(email,password)
            .addOnCompleteListener { task ->
                if(task.isSuccessful){
                    val user= auth.currentUser

                    if(user?.isEmailVerified == true){
                        clearTempCredentials()

                        // ✅ NUEVO: Cargar rol después del login exitoso
                        loadUserRoleAfterLogin(user.uid)
                    }
                    else{
                        auth.signOut()
                        _authState.value= AuthState.Error("Usuario no autenticado")
                    }
                }else{
                    val errorMsg= getFirebaseErrorMessage(task.exception)
                    _authState.value= AuthState.Error(errorMsg)
                }
            }
            .addOnFailureListener { exception ->
                val errorMsg = getFirebaseErrorMessage(exception)
                _authState.value = AuthState.Error(errorMsg)
            }
    }

    private fun loadUserRoleAfterLogin(userId: String) {
        firestore.collection("users")
            .document(userId)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val userData = document.toObject(UserData::class.java)
                    if (userData != null) {
                        // ✅ GUARDAR ROL en variable
                        currentUserRole = userData.rol
                        println("🔥 Rol cargado: ${userData.rol}")

                        // ✅ Ahora sí marcar como autenticado
                        _authState.value = AuthState.Authenticated
                    } else {
                        currentUserRole = "usuario" // Fallback
                        _authState.value = AuthState.Authenticated
                    }
                } else {
                    currentUserRole = "usuario" // Fallback
                    _authState.value = AuthState.Authenticated
                }
            }
            .addOnFailureListener { exception ->
                println("🔥 Error cargando rol: ${exception.message}")
                currentUserRole = "usuario" // Fallback
                _authState.value = AuthState.Authenticated // Seguir con login
            }
    }



    //FUNCION SIGNUP
    fun signup(email: String, password: String, confirmPassword: String, phone: String){
        println("🔥 DEBUG 1: Entrando a signup")

        if(email.isEmpty() || password.isEmpty() || phone.isEmpty() || confirmPassword.isEmpty()){
            println("🔥 DEBUG 2: Campos vacíos")
            _authState.value= AuthState.Error("Los campos no pueden estar vacios")
            return
        }

        if(password.trim() != confirmPassword.trim()){
            println("🔥 DEBUG 3: Contraseñas no coinciden")
            _authState.value= AuthState.Error("Las contraseñas no coinciden")
            return
        }

        println("🔥 DEBUG 4: Iniciando createUserWithEmailAndPassword")
        _authState.value = AuthState.Loading

        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                println("🔥 DEBUG 5: createUserWithEmailAndPassword completado")

                if(task.isSuccessful) {
                    println("🔥 DEBUG 6: Usuario creado exitosamente")
                    val user = auth.currentUser

                    if(user != null) {
                        println("🔥 DEBUG 7: User no es null, enviando email")

                        user.sendEmailVerification()
                            .addOnCompleteListener { emailTask ->
                                println("🔥 DEBUG 8: Email verification completado")

                                if(emailTask.isSuccessful) {
                                    println("🔥 DEBUG 9: Email enviado, creando documento")
                                    tempUserEmail = email
                                    tempUserPassword = password
                                    println("🔥 SIGNUP DEBUG: Credenciales temporales guardadas - email: $tempUserEmail")

                                    // CAMBIAR ESTO:
                                    createUserDocument(user, phone) {
                                        // Este bloque se ejecuta DESPUÉS de que Firestore termine
                                        println("🔥 DEBUG 14: Firestore terminó, haciendo signout")
                                        signoutWithoutClearingCredentials()
                                        _authState.value = AuthState.AccountCreated
                                    }

                                } else {
                                    _authState.value = AuthState.Error("Error: ${emailTask.exception?.message}")
                                }

                            }
                            .addOnFailureListener { exception ->
                                _authState.value = AuthState.Error("Failure: ${exception.message}")
                            }
                    } else {
                        _authState.value = AuthState.Error("Usuario null")
                    }
                } else {
                    _authState.value = AuthState.Error(task.exception?.message ?: "Error desconocido")
                }
            }
            .addOnFailureListener { exception ->
                _authState.value = AuthState.Error(exception.message ?: "Error desconocido")
            }
    }



    //SALIR DE SESION
    fun signout(){
        auth.signOut()
        clearTempCredentials()
        currentUserRole = "usuario"
        _authState.value= AuthState.Unauthenticated
    }
    private fun signoutWithoutClearingCredentials() {
        auth.signOut()
        _authState.value = AuthState.Unauthenticated
    }

    // REENVIAR EMAIL DE VERIFICACION
    fun resendEmailVerification(){
        println("🔥 RESEND DEBUG 1: Iniciando resendEmailVerification")

        val currentTime= System.currentTimeMillis()
        val timeSinceLastEmail= currentTime - lastEmailSentTime
        println("🔥 RESEND DEBUG 2: currentTime=$currentTime, lastEmailSentTime=$lastEmailSentTime")
        println("🔥 RESEND DEBUG 3: timeSinceLastEmail=$timeSinceLastEmail, EMAIL_COOLDOWN=$EMAIL_COOLDOWN")

        if(timeSinceLastEmail < EMAIL_COOLDOWN){
            val remainingSeconds = ((EMAIL_COOLDOWN - timeSinceLastEmail) / 1000)
            println("🔥 RESEND DEBUG 4: Aún en cooldown, faltan $remainingSeconds segundos")
            _authState.value= AuthState.Error("${remainingSeconds} segundos antes de poder reenviar email")
            return
        }

        val user = auth.currentUser
        println("🔥 RESEND DEBUG 5: currentUser = ${user?.email}")
        println("🔥 RESEND DEBUG 6: tempUserEmail = $tempUserEmail")
        println("🔥 RESEND DEBUG 7: tempUserPassword = ${if(tempUserPassword != null) "***SET***" else "NULL"}")

        if(user == null){
            println("🔥 RESEND DEBUG 8: Usuario es null, intentando login temporal")

            // Login temporal para reenviar email
            if(tempUserEmail != null && tempUserPassword != null){
                println("🔥 RESEND DEBUG 9: Credenciales temporales disponibles, haciendo login")
                _authState.value = AuthState.Loading

                auth.signInWithEmailAndPassword(tempUserEmail!!, tempUserPassword!!)
                    .addOnCompleteListener { loginTask ->
                        println("🔥 RESEND DEBUG 10: Login temporal completado, success=${loginTask.isSuccessful}")

                        if(loginTask.isSuccessful){
                            val tempUser = auth.currentUser
                            println("🔥 RESEND DEBUG 11: Login exitoso, tempUser=${tempUser?.email}")

                            tempUser?.sendEmailVerification()?.addOnCompleteListener { emailTask ->
                                println("🔥 RESEND DEBUG 12: Email verification completado, success=${emailTask.isSuccessful}")

                                if(emailTask.isSuccessful){
                                    println("🔥 RESEND DEBUG 13: ✅ Email reenviado exitosamente")
                                    lastEmailSentTime = System.currentTimeMillis()
                                    _canResendEmail.value = false
                                    startCooldownTimer()

                                    // CAMBIO: Mantener login temporal hasta verificar
                                    _authState.value = AuthState.AccountCreated
                                    println("🔥 RESEND DEBUG 14: Estado cambiado a AccountCreated")
                                }
                                else{
                                    println("🔥 RESEND DEBUG 15: ❌ Error enviando email: ${emailTask.exception?.message}")
                                    auth.signOut() // Solo signout si falla
                                    val errorMsg = getFirebaseErrorMessage(emailTask.exception)
                                    _authState.value = AuthState.Error(errorMsg)
                                }
                            }?.addOnFailureListener { exception ->
                                println("🔥 RESEND DEBUG 16: ❌ Failure enviando email: ${exception.message}")
                                auth.signOut()
                                val errorMsg = getFirebaseErrorMessage(exception)
                                _authState.value = AuthState.Error(errorMsg)
                            }
                        }
                        else{
                            println("🔥 RESEND DEBUG 17: ❌ Login temporal falló: ${loginTask.exception?.message}")
                            val errorMsg = getFirebaseErrorMessage(loginTask.exception)
                            _authState.value = AuthState.Error(errorMsg)
                        }
                    }
                    .addOnFailureListener { exception ->
                        println("🔥 RESEND DEBUG 18: ❌ Failure en login temporal: ${exception.message}")
                        val errorMsg = getFirebaseErrorMessage(exception)
                        _authState.value = AuthState.Error(errorMsg)
                    }
            }
            else{
                println("🔥 RESEND DEBUG 19: ❌ No hay credenciales temporales")
                _authState.value = AuthState.Error("No hay credenciales temporales")
            }
            return
        }

        println("🔥 RESEND DEBUG 20: Usuario activo encontrado, enviando email directamente")
        // Si hay usuario activo, enviar email directamente
        _authState.value= AuthState.Loading

        user.sendEmailVerification().addOnCompleteListener { task ->
            println("🔥 RESEND DEBUG 21: Email directo completado, success=${task.isSuccessful}")

            if(task.isSuccessful){
                println("🔥 RESEND DEBUG 22: ✅ Email reenviado exitosamente (directo)")
                lastEmailSentTime= System.currentTimeMillis()
                _canResendEmail.value= false
                startCooldownTimer()
                _authState.value= AuthState.AccountCreated
            }
            else{
                println("🔥 RESEND DEBUG 23: ❌ Error reenviando (directo): ${task.exception?.message}")
                val errorMsg= getFirebaseErrorMessage(task.exception)
                _authState.value= AuthState.Error(errorMsg)
            }
        }.addOnFailureListener { exception ->
            println("🔥 RESEND DEBUG 24: ❌ Failure reenviando (directo): ${exception.message}")
            val errorMsg = getFirebaseErrorMessage(exception)
            _authState.value = AuthState.Error(errorMsg)
        }
    }



    //INICIAR TIMER PARA RESEND
    private fun startCooldownTimer(){
        println("🔥 TIMER DEBUG 1: Iniciando cooldown timer")

        viewModelScope.launch {
            println("🔥 TIMER DEBUG 2: Coroutine iniciada")

            for(i in 60 downTo 1){
                println("🔥 TIMER DEBUG 3: Contador en $i")
                _remainingTime.value=i
                delay(1000L)
            }

            println("🔥 TIMER DEBUG 4: Timer completado, habilitando resend")
            _canResendEmail.value= true
            _remainingTime.value=0
        }
    }


    // Limpiar credenciales temporales
    fun clearTempCredentials(){
        tempUserEmail = null
        tempUserPassword = null
    }

    //Funcion de creacion de documento de usuario en Firestore
    private fun createUserDocument(user: FirebaseUser, phone: String, onComplete: () -> Unit) {
        println("🔥 DEBUG 10: Entrando a createUserDocument")

        val userData = UserData(
            uid = user.uid,
            email = user.email ?: "",
            rol = "usuario",
            telefono = phone
        )

        println("🔥 DEBUG 11: Guardando en Firestore...")

        firestore.collection("users")
            .document(user.uid)
            .set(userData)
            .addOnSuccessListener {
                println("🔥 DEBUG 12: ✅ Usuario guardado en Firestore exitosamente")
                onComplete() // Llamar callback cuando termine
            }
            .addOnFailureListener { exception ->
                println("🔥 DEBUG 13: ❌ Error guardando usuario: ${exception.message}")
                onComplete() // Llamar callback aunque falle
            }
    }




    //Funcion obtener usuario de Firestore
    private fun getUserRole(userId: String) {
        _authState.value = AuthState.LoadingUserData

        firestore.collection("users")
            .document(userId)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val userData = document.toObject(UserData::class.java)
                    if (userData != null) {
                        val isAdmin = userData.rol == "administrador"
                        _authState.value = AuthState.AuthenticatedWithRole(
                            userData = userData,
                            isAdmin = isAdmin
                        )
                        println("🔥 Rol obtenido: ${userData.rol}, isAdmin: $isAdmin")
                    } else {
                        _authState.value = AuthState.Error("Error cargando datos del usuario")
                    }
                } else {
                    _authState.value = AuthState.Error("Usuario no encontrado en base de datos")
                }
            }
            .addOnFailureListener { exception ->
                println("🔥 Error obteniendo rol: ${exception.message}")
                _authState.value = AuthState.Error("Error conectando con la base de datos")
            }
    }

    //Funcion checkeo de rol
    fun checkAuthStatusWithRole(){
        val currentUser = auth.currentUser
        if(currentUser != null && currentUser.isEmailVerified == true){
            // Primero confirmar autenticación básica
            _authState.value = AuthState.Authenticated
            // Luego obtener rol
            getUserRole(currentUser.uid)
        }
        else{
            _authState.value = AuthState.Unauthenticated
        }
    }

    //Limpiar estado de error
    fun clearAuthState() {
        _authState.value = AuthState.Unauthenticated
    }

    //HELPER ERROR
    private  fun getFirebaseErrorMessage(exception: Exception?): String{
        exception?.message?.let { message ->
            when {
                message.contains("badly formatted", ignoreCase = true) -> return "Email inválido"
                message.contains("network", ignoreCase = true) -> return "Sin conexión a internet"
                message.contains("too many requests", ignoreCase = true) -> return "Demasiados intentos"
            }
        }


        return  when((exception as? FirebaseAuthException)?.errorCode){
            "ERROR_INVALID_EMAIL" -> "Email invalido"
            "ERROR_USER_NOT_FOUND" -> "Usuario no encontrado"
            "ERROR_WRONG_PASSWORD" -> "Contraseña incorrecta"
            "ERROR_USER_DISABLED" -> "Cuenta no habilitada"
            "ERROR_EMAIL_ALREADY_IN_USE" -> "Email ya registrado"
            "ERROR_NETWORK_REQUEST_FAILED" -> "Sin conexión a internet"
            "ERROR_TOO_MANY_REQUESTS" -> "Demasiados intentos. Intentalo más tarde"
            else ->  "Error al realizar la operación"
        }
    }

    fun resetPassword(email: String) {
        if (email.isEmpty()) {
            _authState.value = AuthState.Error("El email no puede estar vacío")
            return
        }

        // VERIFICAR COOLDOWN
        val currentTime = System.currentTimeMillis()
        val timeSinceLastReset = currentTime - lastPasswordResetTime

        if (timeSinceLastReset < PASSWORD_RESET_COOLDOWN) {
            val remainingSeconds = ((PASSWORD_RESET_COOLDOWN - timeSinceLastReset) / 1000)
            _authState.value = AuthState.Error("Espera ${remainingSeconds} segundos antes de enviar otro email")
            return
        }

        _authState.value = AuthState.Loading

        auth.sendPasswordResetEmail(email)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    // INICIAR COOLDOWN
                    lastPasswordResetTime = System.currentTimeMillis()
                    _canSendPasswordReset.value = false
                    startPasswordResetCooldownTimer()

                    _authState.value = AuthState.AccountCreated
                } else {
                    val errorMsg = getFirebaseErrorMessage(task.exception)
                    _authState.value = AuthState.Error(errorMsg)
                }
            }
            .addOnFailureListener { exception ->
                val errorMsg = getFirebaseErrorMessage(exception)
                _authState.value = AuthState.Error(errorMsg)
            }
    }

    //Timer para resend recuperacion
    private fun startPasswordResetCooldownTimer(){
        viewModelScope.launch {
            for(i in 60 downTo 1){
                _passwordResetRemainingTime.value = i
                delay(1000L)
            }
            _canSendPasswordReset.value = true
            _passwordResetRemainingTime.value = 0
        }
    }

}



sealed class AuthState {
    object Authenticated : AuthState()
    object Unauthenticated : AuthState()
    object Loading : AuthState()
    object LoadingUserData : AuthState()
    object AccountCreated : AuthState()

    data class AuthenticatedWithRole(
        val userData: UserData,
        val isAdmin: Boolean
    ) : AuthState()

    data class Error(val message: String) : AuthState()
}

//Documento para roles
data class UserData(
    val uid: String = "",
    val email: String = "",
    val rol: String = "usuario", // Por defecto siempre "usuario"
    val telefono: String = ""
)