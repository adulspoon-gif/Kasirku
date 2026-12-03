package id.kasirpribadi.kasir.core

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object ThemeColors {
    val Bg0 = Color(0xFF050B18)
    val Bg1 = Color(0xFF071022)
    val Bg2 = Color(0xFF0E1D3D)
    val Card = Color(0xFF0C1833)
    val Text = Color(0xFFE2E8F0)
    val Muted = Color(0xFF94A3B8)
    val Blue = Color(0xFF3B82F6)
    val Blue2 = Color(0xFF2563EB)
    val Blue3 = Color(0xFF60A5FA)
    val Indigo = Color(0xFF4F46E5)
    val Cyan = Color(0xFF22D3EE)
    val Green = Color(0xFF34D399)
    val Red = Color(0xFFFB7185)
    val Amber = Color(0xFFFBBF24)
    val Violet = Color(0xFFA78BFA)
    val Line = Color.White.copy(alpha = 0.09f)

    val BrandBrush = Brush.linearGradient(listOf(Blue, Indigo))
    val PrimaryBrush = Brush.horizontalGradient(listOf(Blue2, Blue))
    val BarBrush = Brush.verticalGradient(listOf(Blue3, Blue, Color(0xFF1D4ED8)))
}

private val DarkScheme = darkColorScheme(
    primary = ThemeColors.Blue,
    onPrimary = Color.White,
    background = ThemeColors.Bg0,
    onBackground = ThemeColors.Text,
    surface = ThemeColors.Card,
    onSurface = ThemeColors.Text,
    error = ThemeColors.Red
)

@Composable
fun KasirTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = DarkScheme, content = content)
}

@Composable
fun AppBackground(content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(ThemeColors.Bg1, ThemeColors.Bg0)))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(ThemeColors.Bg2.copy(alpha = 0.85f), Color.Transparent),
                        center = Offset(120f, 120f),
                        radius = 1100f
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(ThemeColors.Cyan.copy(alpha = 0.10f), Color.Transparent),
                        center = Offset(950f, 1900f),
                        radius = 900f
                    )
                )
        )
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    padding: Dp = 16.dp,
    radius: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(radius)
    Column(
        modifier = modifier
            .shadow(12.dp, shape, ambientColor = Color.Black.copy(alpha = 0.5f), spotColor = Color.Black.copy(alpha = 0.5f))
            .clip(shape)
            .background(ThemeColors.Card.copy(alpha = 0.84f))
            .border(1.dp, ThemeColors.Line, shape)
            .padding(padding),
        content = content
    )
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false
) {
    val shape = RoundedCornerShape(15.dp)
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent
        ),
        contentPadding = PaddingValues(),
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .shadow(10.dp, shape, spotColor = ThemeColors.Blue2.copy(alpha = 0.6f))
            .clip(shape)
            .background(
                if (enabled) ThemeColors.PrimaryBrush
                else Brush.horizontalGradient(listOf(Color(0xFF1E3A5F), Color(0xFF1E3A5F)))
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
            }
            Text(text, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        }
    }
}

@Composable
fun SoftButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = ThemeColors.Text,
    icon: ImageVector? = null
) {
    val shape = RoundedCornerShape(13.dp)
    Surface(
        onClick = onClick,
        shape = shape,
        color = Color.White.copy(alpha = 0.07f),
        border = BorderStroke(1.dp, ThemeColors.Line),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(text, color = tint, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        }
    }
}

@Composable
fun PillBadge(text: String, tint: Color = ThemeColors.Blue3) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.15f))
            .border(1.dp, tint.copy(alpha = 0.28f), CircleShape)
            .padding(horizontal = 9.dp, vertical = 3.dp)
    ) {
        Text(text, color = tint, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun SectionTitle(title: String, subtitle: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
        if (!subtitle.isNullOrBlank()) {
            Text(subtitle, fontSize = 12.sp, color = ThemeColors.Muted)
        }
    }
}

@Composable
fun EmptyState(icon: ImageVector, text: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = ThemeColors.Muted.copy(alpha = 0.8f), modifier = Modifier.size(32.dp))
        Text(text, fontSize = 13.sp, color = ThemeColors.Muted, textAlign = TextAlign.Center)
    }
}

@Composable
fun DarkField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    singleLine: Boolean = true,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (!label.isNullOrBlank()) {
            Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = ThemeColors.Muted, letterSpacing = 0.5.sp)
        }
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder, color = ThemeColors.Muted.copy(alpha = 0.7f), fontSize = 14.sp) },
            singleLine = singleLine,
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = ThemeColors.Text,
                unfocusedTextColor = ThemeColors.Text,
                cursorColor = ThemeColors.Blue3,
                focusedContainerColor = Color.Black.copy(alpha = 0.28f),
                unfocusedContainerColor = Color.Black.copy(alpha = 0.28f),
                focusedBorderColor = ThemeColors.Blue3.copy(alpha = 0.7f),
                unfocusedBorderColor = Color.White.copy(alpha = 0.12f)
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
