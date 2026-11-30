package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ElectricRickshaw
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LocalizationStrings
import com.example.ui.theme.CeylonSaffron
import com.example.ui.theme.NightAsphalt
import com.example.ui.theme.PalmEmerald
import com.example.ui.theme.TukTukCrimson
import kotlinx.coroutines.delay

@Composable
fun LoadingScreen(
    languageCode: String,
    targetTownName: String,
    onLoaded: () -> Unit
) {
    val strings = LocalizationStrings.forLang(languageCode)
    var rawProgress by remember { mutableFloatStateOf(0.15f) }
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(durationMillis = 320),
        label = "loading_progress"
    )

    LaunchedEffect(Unit) {
        delay(120)
        rawProgress = 0.52f
        delay(180)
        rawProgress = 0.86f
        delay(180)
        rawProgress = 1.0f
        delay(120)
        onLoaded()
    }

    Box(modifier = Modifier.fillMaxSize().background(NightAsphalt).testTag("loading_screen")) {
        Image(
            painter = painterResource(id = R.drawable.img_colombo_hero),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alpha = 0.25f
        )

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 460.dp)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                color = TukTukCrimson,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.size(74.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.ElectricRickshaw,
                        contentDescription = "Mathra Tuk Tuk",
                        tint = CeylonSaffron,
                        modifier = Modifier.size(42.dp)
                    )
                }
            }

            Text(
                text = "MATHRA TUK TUK – SRI LANKA",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Text(
                text = "${strings.loadingWorld} ($targetTownName)",
                style = MaterialTheme.typography.bodyMedium,
                color = CeylonSaffron,
                textAlign = TextAlign.Center
            )

            LinearProgressIndicator(
                progress = { animatedProgress },
                color = PalmEmerald,
                trackColor = Color.White.copy(alpha = 0.16f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
            )

            Spacer(Modifier.height(4.dp))
            Text(
                text = "9 Provinces • 54 Towns • 4GB RAM Chunk Streaming Active",
                style = MaterialTheme.typography.labelSmall,
                color = Color.LightGray,
                textAlign = TextAlign.Center
            )
        }
    }
}
