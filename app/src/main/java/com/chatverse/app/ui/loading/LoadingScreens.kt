package com.chatverse.app.ui.loading

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chatverse.app.R
import kotlinx.coroutines.delay

// Deliberately plain: the logo, the name, one hairline of progress. No glow, no gradient,
// no particles, no slogans. The screen should feel like it belongs to the OS.
private val Canvas = Color(0xFF000000)
private val Primary = Color.White
private val Secondary = Color.White.copy(alpha = 0.58f)
private val Tertiary = Color.White.copy(alpha = 0.40f)

/** Shown while the saved session is restored and the update check runs. */
@Composable
fun ChatVerseLoading(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().background(Canvas), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(id = R.drawable.chatverse_logo),
                contentDescription = null,
                modifier = Modifier.size(72.dp)
            )
            Spacer(Modifier.height(18.dp))
            Text(
                text = "ChatVerse",
                color = Primary,
                fontSize = 26.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.5).sp
            )
        }
        Box(
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 56.dp)
        ) { HairlineProgress() }
    }
}

/** A 2dp indeterminate line, in the spirit of the system progress indicators. */
@Composable
private fun HairlineProgress() {
    val transition = rememberInfiniteTransition(label = "hairline")
    val position by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "hairlinePosition"
    )
    Box(
        Modifier.width(56.dp).height(2.dp)
            .clip(RoundedCornerShape(1.dp))
            .background(Color.White.copy(alpha = 0.12f))
    ) {
        Box(
            Modifier.width(20.dp).fillMaxHeight()
                .graphicsLayer { translationX = (56.dp.toPx() - 20.dp.toPx()) * position }
                .background(Color.White.copy(alpha = 0.72f))
        )
    }
}

/** Brief greeting after sign-in. Finishes by itself in under two seconds. */
@Composable
fun ChatVerseWelcome(onFinished: () -> Unit) {
    var shown by remember { mutableStateOf(false) }
    var creditShown by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        shown = true
        delay(700)
        creditShown = true
        delay(1100)
        onFinished()
    }

    val welcomeScale by animateFloatAsState(
        targetValue = if (shown) 1f else 0.94f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessLow),
        label = "welcomeScale"
    )
    val welcomeAlpha by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(500),
        label = "welcomeAlpha"
    )

    Box(Modifier.fillMaxSize().background(Canvas), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.graphicsLayer {
                scaleX = welcomeScale
                scaleY = welcomeScale
                alpha = welcomeAlpha
            },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.chatverse_logo),
                contentDescription = null,
                modifier = Modifier.size(84.dp)
            )
            Spacer(Modifier.height(20.dp))
            Text(
                text = "ChatVerse",
                color = Primary,
                fontSize = 30.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.6).sp
            )
            Spacer(Modifier.height(6.dp))
            Text(text = "Selamat datang", color = Secondary, fontSize = 15.sp)
        }
        AnimatedVisibility(
            visible = creditShown,
            enter = fadeIn(tween(500)),
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 48.dp)
        ) {
            Text(text = "Dibuat oleh Zakss, Daka, dan Nathan", color = Tertiary, fontSize = 12.sp)
        }
    }
}
