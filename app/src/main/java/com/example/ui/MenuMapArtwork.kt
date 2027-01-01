package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.model.GameMap

object ClassicMenuPalette {
    val PanelBg = Color(0xEB1D221C)          // VGUI2 olive charcoal
    val PanelHeader = Color(0xF52A3127)
    val FieldBg = Color(0xE6111411)
    val RowSelected = Color(0x73916E18)
    val BorderLight = Color(0xBF596554)
    val BorderDark = Color(0xEB080A08)
    val AccentAmber = Color(0xFFFFB000)
    val AccentAmberSoft = Color(0xFFF5C759)
    val HudGreen = Color(0xFF78D64B)
}

@Composable
fun MenuMapPreviewView(
    map: GameMap,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        when (map) {
            GameMap.CS_ITALY -> {
                Image(
                    painter = painterResource(id = R.drawable.img_map_italy),
                    contentDescription = "cs_italy preview",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            GameMap.DE_DUST2 -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        Brush.verticalGradient(listOf(Color(0xFF4D79A8), Color(0xFFD6B47B), Color(0xFFB58C52)))
                    )
                    drawRect(Color(0xFFC29A61), Offset(0f, size.height * 0.36f), Size(size.width * 0.34f, size.height * 0.64f))
                    drawRect(Color(0xFFB4874C), Offset(size.width * 0.64f, size.height * 0.28f), Size(size.width * 0.36f, size.height * 0.72f))
                    drawRect(Color(0xFF5D422A), Offset(size.width * 0.38f, size.height * 0.44f), Size(size.width * 0.11f, size.height * 0.42f))
                    drawRect(Color(0xFF5D422A), Offset(size.width * 0.51f, size.height * 0.44f), Size(size.width * 0.11f, size.height * 0.42f))
                    drawRect(Color(0xFF8B6135), Offset(size.width * 0.70f, size.height * 0.58f), Size(size.width * 0.18f, size.height * 0.32f))
                }
            }
            GameMap.CS_ASSAULT -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        Brush.verticalGradient(listOf(Color(0xFF1A222D), Color(0xFF28303A), Color(0xFF171A20)))
                    )
                    drawRect(Color(0xFF6B3228), Offset(size.width * 0.12f, size.height * 0.18f), Size(size.width * 0.76f, size.height * 0.72f))
                    drawRect(Color(0xFF3E4A56), Offset(size.width * 0.34f, size.height * 0.36f), Size(size.width * 0.32f, size.height * 0.54f))
                    for (i in 1..4) {
                        val ly = size.height * (0.36f + i * 0.10f)
                        drawRect(Color(0xFF232B34), Offset(size.width * 0.34f, ly), Size(size.width * 0.32f, 2f))
                    }
                    drawRect(Color(0xFF9EAAB8), Offset(0f, size.height * 0.28f), Size(size.width, size.height * 0.06f))
                }
            }
            GameMap.FY_ICEWORLD -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        Brush.verticalGradient(listOf(Color(0xFF1A3C5E), Color(0xFF59B6E0), Color(0xFF9EE4FA)))
                    )
                    drawRect(Color(0xCC5BC4EC), Offset(size.width * 0.14f, size.height * 0.24f), Size(size.width * 0.18f, size.height * 0.56f))
                    drawRect(Color(0xCC7DD9F8), Offset(size.width * 0.41f, size.height * 0.32f), Size(size.width * 0.18f, size.height * 0.48f))
                    drawRect(Color(0xCC5BC4EC), Offset(size.width * 0.68f, size.height * 0.24f), Size(size.width * 0.18f, size.height * 0.56f))
                }
            }
            GameMap.DM_CROSSFIRE -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF1F2630), Color(0xFF3A2D22), Color(0xFF161B22))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = ClassicMenuPalette.AccentAmber,
                            modifier = Modifier.size(26.dp)
                        )
                        Text(
                            text = "BUNKER ARENA",
                            color = ClassicMenuPalette.AccentAmberSoft,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
            GameMap.CS_MANSION -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        Brush.verticalGradient(listOf(Color(0xFF172742), Color(0xFF3B4F6B), Color(0xFF282E38)))
                    )
                    drawRect(Color(0xFF8C3E2B), Offset(size.width * 0.14f, size.height * 0.22f), Size(size.width * 0.72f, size.height * 0.10f))
                    drawRect(Color(0xFFD5C4A1), Offset(size.width * 0.18f, size.height * 0.32f), Size(size.width * 0.64f, size.height * 0.56f))
                    drawRect(Color(0xFF3A2B22), Offset(size.width * 0.43f, size.height * 0.54f), Size(size.width * 0.14f, size.height * 0.34f))
                    drawRect(Color(0xFFFFC15E), Offset(size.width * 0.26f, size.height * 0.40f), Size(size.width * 0.08f, size.height * 0.14f))
                    drawRect(Color(0xFFFFC15E), Offset(size.width * 0.46f, size.height * 0.37f), Size(size.width * 0.08f, size.height * 0.12f))
                    drawRect(Color(0xFFFFC15E), Offset(size.width * 0.66f, size.height * 0.40f), Size(size.width * 0.08f, size.height * 0.14f))
                    drawRect(Color(0xFF14181F), Offset(0f, size.height * 0.84f), Size(size.width, size.height * 0.16f))
                    drawRect(Color(0xFF3FA9F5), Offset(size.width * 0.20f, size.height * 0.89f), Size(size.width * 0.60f, size.height * 0.05f))
                }
            }
        }
    }
}
