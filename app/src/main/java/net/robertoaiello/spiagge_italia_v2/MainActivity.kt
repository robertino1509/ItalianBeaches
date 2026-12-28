package net.robertoaiello.spiagge_italia_v2

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import kotlinx.coroutines.delay
import net.robertoaiello.spiagge_italia_v2.data.local.DonationPromptManager
import net.robertoaiello.spiagge_italia_v2.ui.components.DonationPromptDialog
import net.robertoaiello.spiagge_italia_v2.ui.navigation.SpiaggeNavHost
import net.robertoaiello.spiagge_italia_v2.ui.theme.SpiaggeItaliaTheme
import net.robertoaiello.spiagge_italia_v2.ui.theme.seaHeaderBrush

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )

        val container = (application as SpiaggeItaliaApp).container
        val shouldShowDonationOnLaunch = if (savedInstanceState == null) {
            DonationPromptManager.recordAppOpenAndShouldShow(this)
        } else {
            false
        }

        setContent {
            SpiaggeItaliaTheme {
                var showBrandedSplash by rememberSaveable { mutableStateOf(true) }
                var showDonationPrompt by rememberSaveable { mutableStateOf(shouldShowDonationOnLaunch) }

                LaunchedEffect(Unit) {
                    if (showBrandedSplash) {
                        delay(900)
                        showBrandedSplash = false
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    SpiaggeNavHost(container = container)

                    if (!showBrandedSplash && showDonationPrompt) {
                        DonationPromptDialog(
                            onDonatePayPal = {
                                DonationPromptManager.markDonated(this@MainActivity)
                                showDonationPrompt = false
                            },
                            onDonateGoFundMe = {
                                DonationPromptManager.markDonated(this@MainActivity)
                                showDonationPrompt = false
                            },
                            onLater = {
                                DonationPromptManager.markSnoozed(this@MainActivity)
                                showDonationPrompt = false
                            },
                            onDismissForever = {
                                DonationPromptManager.markDismissedForever(this@MainActivity)
                                showDonationPrompt = false
                            },
                        )
                    }

                    AnimatedVisibility(
                        visible = showBrandedSplash,
                        exit = fadeOut(),
                    ) {
                        BrandedSplashOverlay()
                    }
                }
            }
        }
    }
}

@Composable
private fun BrandedSplashOverlay() {
    val darkTheme = isSystemInDarkTheme()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(seaHeaderBrush(darkTheme))
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            color = Color(0xFF00668B),
            shape = RoundedCornerShape(28.dp),
            shadowElevation = 8.dp,
            modifier = Modifier.size(112.dp),
        ) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = stringResource(R.string.app_name),
                modifier = Modifier.fillMaxSize(),
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.app_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.88f),
        )
    }
}
