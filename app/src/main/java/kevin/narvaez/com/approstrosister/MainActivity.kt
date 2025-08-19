package kevin.narvaez.com.approstrosister

import android.media.FaceDetector
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kevin.narvaez.com.approstrosister.ui.theme.AppRostrosISTERTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val authViewModel: AuthViewModel by viewModels()
        val cameraViewModel: CameraPreviewViewModel by viewModels()
        val faceMeshResultViewModel: FaceMeshResultViewModel by viewModels()
        val analisisModel: AnalisisModel by viewModels()
        setContent {
            AppRostrosISTERTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    AppRostroNavigation(
                        modifier = Modifier.padding(innerPadding),
                        authViewModel = authViewModel,
                        cameraPreviewViewModel = cameraViewModel,
                        faceMeshResultViewModel= faceMeshResultViewModel,
                        analisisModel= analisisModel
                    )
                }
            }
        }
    }
}

