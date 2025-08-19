package kevin.narvaez.com.approstrosister

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import kevin.narvaez.com.approstrosister.pages.AdministracionPage
import kevin.narvaez.com.approstrosister.pages.AnalysisPage
import kevin.narvaez.com.approstrosister.pages.ForgotPassword
import kevin.narvaez.com.approstrosister.pages.HomePage
import kevin.narvaez.com.approstrosister.pages.LoginPage
import kevin.narvaez.com.approstrosister.pages.ResultPage
import kevin.narvaez.com.approstrosister.pages.SignupPage

@Composable
fun AppRostroNavigation (modifier: Modifier= Modifier, authViewModel: AuthViewModel, cameraPreviewViewModel: CameraPreviewViewModel, faceMeshResultViewModel: FaceMeshResultViewModel, analisisModel: AnalisisModel){
    val navController = rememberNavController()

    NavHost(navController=navController, startDestination = "login", builder = {
        composable ("login"){
            LoginPage(modifier, navController, authViewModel)
        }
        composable ("signup"){
            SignupPage(modifier, navController, authViewModel)
        }
        composable ("home"){
            HomePage(modifier, navController, authViewModel, cameraPreviewViewModel)
        }
        composable("forgotpassword"){
            ForgotPassword(modifier, navController, authViewModel)
        }
        composable("resultPage"){
            ResultPage(modifier, navController, cameraPreviewViewModel,faceMeshResultViewModel, authViewModel, analisisModel )
        }
        composable("analisisPage") {
            AnalysisPage(modifier, navController, faceMeshResultViewModel,  analisisModel )
        }
        composable ("administrationPage") {
            AdministracionPage(modifier, analisisModel, navController)
        }
    })
}