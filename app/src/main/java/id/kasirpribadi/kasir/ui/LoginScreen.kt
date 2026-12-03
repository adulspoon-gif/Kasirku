package id.kasirpribadi.kasir.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.kasirpribadi.kasir.core.*
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(app: AppState) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var server by remember { mutableStateOf(app.serverURL) }
    var showServer by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun submit() {
        val u = username.trim()
        if (u.isEmpty() || password.isEmpty()) {
            errorText = "Isi username dan password."
            app.playTone(false)
            return
        }
        loading = true
        errorText = null
        scope.launch {
            try {
                app.login(u, password, server)
            } catch (e: Exception) {
                errorText = e.message ?: "Gagal masuk."
                app.playTone(false)
            }
            loading = false
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .size(280.dp)
                .offset(x = (-90).dp, y = (-40).dp)
                .clip(CircleShape)
                .background(Color(0x661D4ED8))
                .blur(70.dp)
        )
        Box(
            modifier = Modifier
                .size(240.dp)
                .align(Alignment.BottomEnd)
                .offset(x = 70.dp, y = 40.dp)
                .clip(CircleShape)
                .background(Color(0x550891B2))
                .blur(70.dp)
        )
        Box(
            modifier = Modifier
                .size(190.dp)
                .align(Alignment.Center)
                .offset(x = (-30).dp, y = 120.dp)
                .clip(CircleShape)
                .background(ThemeColors.Indigo.copy(alpha = 0.35f))
                .blur(70.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(Modifier.height(48.dp))
            GlassCard(
                modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
                padding = 24.dp,
                radius = 26.dp
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .shadow(12.dp, RoundedCornerShape(15.dp), spotColor = ThemeColors.Blue2)
                        .clip(RoundedCornerShape(15.dp))
                        .background(ThemeColors.BrandBrush),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.ShoppingCart, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                }

                Spacer(Modifier.height(16.dp))
                Text("Selamat datang", fontSize = 27.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Spacer(Modifier.height(4.dp))
                Text("Masuk dengan akun Anda untuk melanjutkan.", fontSize = 14.sp, color = ThemeColors.Muted)

                Spacer(Modifier.height(18.dp))
                DarkField(
                    value = username,
                    onValueChange = { username = it },
                    placeholder = "Username",
                    label = "USERNAME",
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )

                Spacer(Modifier.height(14.dp))
                DarkField(
                    value = password,
                    onValueChange = { password = it },
                    placeholder = "Masukkan password",
                    label = "PASSWORD",
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { submit() })
                )

                AnimatedVisibility(visible = errorText != null) {
                    errorText?.let { err ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ThemeColors.Red.copy(alpha = 0.14f))
                                .border(1.dp, ThemeColors.Red.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Text(err, color = Color(0xFFFECDD3), fontSize = 13.sp)
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))
                PrimaryButton(
                    text = if (loading) "Masuk..." else "Masuk ke aplikasi",
                    loading = loading,
                    onClick = { submit() }
                )

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showServer = !showServer }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Dns, contentDescription = null, tint = ThemeColors.Muted, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Alamat server", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = ThemeColors.Muted, modifier = Modifier.weight(1f))
                    Icon(
                        if (showServer) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = ThemeColors.Muted,
                        modifier = Modifier.size(18.dp)
                    )
                }

                AnimatedVisibility(visible = showServer) {
                    Column(modifier = Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        DarkField(
                            value = server,
                            onValueChange = { server = it },
                            placeholder = "https://alamat-server-anda",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
                        )
                        Text("Isi dengan alamat Tailscale Funnel atau IP server kasir Anda.", fontSize = 11.sp, color = ThemeColors.Muted)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Text("Sesi login berakhir otomatis setelah 12 jam.", fontSize = 12.sp, color = ThemeColors.Muted)
            Spacer(Modifier.height(36.dp))
        }
    }
}
