package br.ufu.facom.pondera.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import br.ufu.facom.pondera.R

private val PonderaColors = lightColorScheme(
    primary = PonderaBlue,
    onPrimary = PonderaWhite,
    primaryContainer = PonderaBlueContainer,
    onPrimaryContainer = PonderaBlueDark,
    secondary = PonderaAmber,
    onSecondary = PonderaBlack,
    secondaryContainer = PonderaAmberContainer,
    onSecondaryContainer = PonderaBlack,
    tertiary = PonderaSuccess,
    onTertiary = PonderaWhite,
    tertiaryContainer = PonderaSuccessContainer,
    onTertiaryContainer = PonderaBlack,
    background = PonderaWhite,
    onBackground = PonderaBlack,
    surface = PonderaWhite,
    onSurface = PonderaBlack,
    surfaceVariant = PonderaSurfaceVariant,
    onSurfaceVariant = PonderaOutline,
    outline = PonderaOutline,
    error = PonderaError,
    onError = PonderaWhite,
    errorContainer = PonderaErrorContainer,
    onErrorContainer = PonderaBlack
)

// Tipografia Inter (Entrega 1, seção 8).
private val PonderaFont = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold)
)

private val PonderaTypography = Typography().let { base ->
    fun TextStyle.sans(weight: FontWeight? = null) = copy(fontFamily = PonderaFont, fontWeight = weight ?: fontWeight)
    base.copy(
        displaySmall = base.displaySmall.sans(FontWeight.Bold),
        headlineMedium = base.headlineMedium.sans(FontWeight.Bold),
        headlineSmall = base.headlineSmall.sans(FontWeight.Bold),
        titleLarge = base.titleLarge.sans(FontWeight.Bold),
        titleMedium = base.titleMedium.sans(FontWeight.SemiBold),
        titleSmall = base.titleSmall.sans(FontWeight.SemiBold),
        bodyLarge = base.bodyLarge.sans().copy(lineHeight = 24.sp),
        bodyMedium = base.bodyMedium.sans(),
        bodySmall = base.bodySmall.sans(),
        labelLarge = base.labelLarge.sans(FontWeight.SemiBold),
        labelMedium = base.labelMedium.sans(),
        labelSmall = base.labelSmall.sans()
    )
}

@Composable
fun PonderaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = PonderaColors, typography = PonderaTypography, content = content)
}
