package id.kasirpribadi.kasir

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import id.kasirpribadi.kasir.core.*
import id.kasirpribadi.kasir.ui.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            KasirTheme {
                KasirRoot()
            }
        }
    }
}

@Composable
fun KasirRoot(app: AppState = viewModel()) {
    AppBackground {
        when {
            app.booting -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ThemeColors.Blue3)
                }
            }
            app.me == null -> LoginScreen(app)
            app.me?.isAdmin == true -> AdminShell(app)
            else -> CustomerPortalScreen(app)
        }
        ToastOverlay(app.toast)
    }
}

@Composable
private fun AdminShell(app: AppState) {
    Box(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        when (app.tab) {
            AppTab.Dashboard -> DashboardScreen(app)
            AppTab.Kasir -> PosScreen(app)
            AppTab.Riwayat -> SalesScreen(app)
            AppTab.Pelanggan -> CustomersScreen(app)
            AppTab.Lainnya -> MoreScreen(app)
        }
        Box(modifier = Modifier.align(Alignment.BottomCenter)) {
            FloatingTabBar(
                current = app.tab,
                cartCount = app.cartCount,
                onSelect = { app.tab = it }
            )
        }
    }
}
