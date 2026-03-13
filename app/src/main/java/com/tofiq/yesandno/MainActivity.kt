package com.tofiq.yesandno

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tofiq.yesandno.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            YesAndNoTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = DarkBackground
                ) { innerPadding ->
                    MainScreen(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}

enum class ResponseType { NONE, YES, NO }

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun MainScreen(modifier: Modifier = Modifier) {
    var isLoading by remember { mutableStateOf(false) }
    var currentResponse by remember { mutableStateOf("") }
    var responseType by remember { mutableStateOf(ResponseType.NONE) }
    
    val scope = rememberCoroutineScope()

    val fetchResponse = { isYes: Boolean ->
        if (!isLoading) {
            isLoading = true
            currentResponse = ""
            responseType = ResponseType.NONE
            
            scope.launch {
                try {
                    val urlStr = if (isYes) "https://yes.lavx.hu/yes" else "https://naas.isalman.dev/no"
                    val responseStr = withContext(Dispatchers.IO) {
                        val url = URL(urlStr)
                        val connection = url.openConnection() as HttpURLConnection
                        connection.requestMethod = "GET"
                        connection.connectTimeout = 5000
                        connection.readTimeout = 5000
                        
                        if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                            connection.inputStream.bufferedReader().use { it.readText() }
                        } else {
                            JSONObject().apply { put("reason", "Error: ${connection.responseCode}") }.toString()
                        }
                    }
                    
                    val json = JSONObject(responseStr)
                    currentResponse = json.optString("reason", "No reason provided")
                    responseType = if (isYes) ResponseType.YES else ResponseType.NO
                } catch (e: Exception) {
                    currentResponse = "Network error: ${e.localizedMessage}"
                    responseType = if (isYes) ResponseType.YES else ResponseType.NO
                } finally {
                    isLoading = false
                }
            }
        }
    }

    // Dynamic background color based on response
    val targetBackgroundColor = when (responseType) {
        ResponseType.YES -> YesGreenGlow
        ResponseType.NO -> NoRedGlow
        else -> DarkBackground
    }
    
    val backgroundColor by animateColorAsState(
        targetValue = targetBackgroundColor,
        animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
        label = "BgColorAnim"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundColor),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(24.dp)
        ) {
            
            // Header
            Text(
                text = "Choose Your Path",
                color = TextWhite,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            
            Text(
                text = "What is your decision today?",
                color = TextGrey,
                fontSize = 16.sp,
                modifier = Modifier.padding(bottom = 48.dp)
            )

            // Buttons Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // NO Button
                AnimatedDecisionButton(
                    text = "No",
                    icon = Icons.Rounded.Close,
                    baseColor = NoRedDark,
                    activeColor = NoRedLight,
                    shadowColor = NoRedGlow,
                    isLoading = isLoading && responseType == ResponseType.NONE, // Show loading only during active fetch
                    onClick = { fetchResponse(false) }
                )
                
                // YES Button
                AnimatedDecisionButton(
                    text = "Yes",
                    icon = Icons.Rounded.Check,
                    baseColor = YesGreenDark,
                    activeColor = YesGreenLight,
                    shadowColor = YesGreenGlow,
                    isLoading = isLoading && responseType == ResponseType.NONE,
                    onClick = { fetchResponse(true) }
                )
            }

            Spacer(modifier = Modifier.height(48.dp))

            // Response Area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = AccentPurple,
                        modifier = Modifier.size(48.dp)
                    )
                } else {
                    AnimatedContent(
                        targetState = currentResponse,
                        transitionSpec = {
                            if (targetState.isNotEmpty()) {
                                slideInVertically { height -> height } + fadeIn() togetherWith
                                        slideOutVertically { height -> -height } + fadeOut()
                            } else {
                                fadeIn() togetherWith fadeOut()
                            }.using(
                                SizeTransform(clip = false)
                            )
                        },
                        label = "ResponseAnim"
                    ) { response ->
                        if (response.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = DarkSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        shadowElevation = 16.dp.toPx()
                                        shape = RoundedCornerShape(24.dp)
                                        clip = true
                                        ambientShadowColor = if (responseType == ResponseType.YES) YesGreen else NoRed
                                        spotShadowColor = if (responseType == ResponseType.YES) YesGreen else NoRed
                                    }
                            ) {
                                Text(
                                    text = response,
                                    color = TextWhite,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(32.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AnimatedDecisionButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    baseColor: Color,
    activeColor: Color,
    shadowColor: Color,
    isLoading: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.9f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "ButtonScale"
    )
    
    val currentBgColor by animateColorAsState(
        targetValue = if (isPressed) activeColor else baseColor,
        animationSpec = tween(150),
        label = "ButtonColor"
    )
    
    Box(
        modifier = Modifier
            .scale(scale)
            .size(120.dp)
            .graphicsLayer {
                shadowElevation = if (isPressed) 8.dp.toPx() else 24.dp.toPx()
                shape = CircleShape
                spotShadowColor = shadowColor
                ambientShadowColor = shadowColor
            }
            .clip(CircleShape)
            .background(currentBgColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null, // Custom indication handled via scale/color
                enabled = !isLoading,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = text,
                tint = TextWhite,
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = text,
                color = TextWhite,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}