package br.ufu.facom.pondera.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.ufu.facom.pondera.R
import br.ufu.facom.pondera.presentation.catalog.CatalogUiState
import br.ufu.facom.pondera.ui.theme.PonderaBlue
import br.ufu.facom.pondera.ui.theme.PonderaBlueDark
import kotlinx.coroutines.delay

/** Tela 1 — Abertura: animação de ~2 s enquanto o catálogo carrega; só avança com catálogo pronto. */
@Composable
fun SplashScreen(state: CatalogUiState, onReady: () -> Unit, onRetry: () -> Unit) {
    var started by remember { mutableStateOf(false) }
    var animationDone by remember { mutableStateOf(false) }
    val currentOnReady by rememberUpdatedState(onReady)

    LaunchedEffect(Unit) {
        started = true
        delay(2_000)
        animationDone = true
    }
    LaunchedEffect(animationDone, state) {
        if (animationDone && state is CatalogUiState.Success) currentOnReady()
    }

    val alpha by animateFloatAsState(if (started) 1f else 0f, tween(1_200), label = "splash-alpha")
    val scale by animateFloatAsState(if (started) 1f else 0.7f, tween(1_200), label = "splash-scale")

    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(PonderaBlue, PonderaBlueDark)))
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(Modifier.height(24.dp))
        Column(
            Modifier.graphicsLayer { this.alpha = alpha; scaleX = scale; scaleY = scale },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Image(painterResource(R.drawable.ic_launcher_foreground), contentDescription = "Logotipo do Pondera", modifier = Modifier.size(140.dp))
            Text("Pondera", style = MaterialTheme.typography.displaySmall, color = Color.White)
            Text("Decida com critério", style = MaterialTheme.typography.bodyLarge, color = Color.White)
        }
        Column(
            Modifier.padding(top = 24.dp, bottom = 32.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state is CatalogUiState.Error) {
                Text(state.message, color = Color.White, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSecondary)
                ) { Text("Tentar novamente") }
            } else {
                LinearProgressIndicator(Modifier.fillMaxWidth(0.5f), color = MaterialTheme.colorScheme.secondary, trackColor = Color.White.copy(alpha = 0.3f))
                Text("Carregando catálogo…", color = Color.White, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
