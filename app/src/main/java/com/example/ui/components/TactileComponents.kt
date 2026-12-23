package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R

/**
 * Rich, distinct 3D button palettes so every action reads clearly at a glance.
 */
data class Button3DPalette(
    val topHighlight: Color,
    val face: Color,
    val bottomLip: Color,
    val content: Color = Color.White,
    val borderColor: Color = Color.White.copy(alpha = 0.28f)
)

object TactilePalettes {
    val Emerald = Button3DPalette(
        topHighlight = Color(0xFF1BB379),
        face = Color(0xFF0E7D54),
        bottomLip = Color(0xFF074F34)
    )
    val Saffron = Button3DPalette(
        topHighlight = Color(0xFFFA9B43),
        face = Color(0xFFD96414),
        bottomLip = Color(0xFF943C04)
    )
    val RoyalBlue = Button3DPalette(
        topHighlight = Color(0xFF5386FF),
        face = Color(0xFF2B56D1),
        bottomLip = Color(0xFF18348A)
    )
    val Plum = Button3DPalette(
        topHighlight = Color(0xFFA06DF5),
        face = Color(0xFF723CC9),
        bottomLip = Color(0xFF4B2091)
    )
    val UpiTeal = Button3DPalette(
        topHighlight = Color(0xFF25B3DB),
        face = Color(0xFF0D7C9D),
        bottomLip = Color(0xFF064E63)
    )
    val CoralRed = Button3DPalette(
        topHighlight = Color(0xFFF36464),
        face = Color(0xFFCC2B2B),
        bottomLip = Color(0xFF8A1818)
    )
    val Amber = Button3DPalette(
        topHighlight = Color(0xFFFFC145),
        face = Color(0xFFE08C07),
        bottomLip = Color(0xFF995B00),
        content = Color(0xFF2A1800)
    )
    val Neutral = Button3DPalette(
        topHighlight = Color(0xFFFFFFFF),
        face = Color(0xFFF0F4F2),
        bottomLip = Color(0xFFBDC8C3),
        content = Color(0xFF1E2D27),
        borderColor = Color(0xFFD5DFDA)
    )
    val Disabled = Button3DPalette(
        topHighlight = Color(0xFFE0E5E2),
        face = Color(0xFFD2D9D6),
        bottomLip = Color(0xFFB0BAB5),
        content = Color(0xFF6B7671),
        borderColor = Color(0xFFC4CDCA)
    )
    val WhiteOnDark = Button3DPalette(
        topHighlight = Color(0xFFFFFFFF),
        face = Color(0xFFF3FBF7),
        bottomLip = Color(0xFF9FD4BC),
        content = Color(0xFF09593B),
        borderColor = Color(0xFFFFFFFF)
    )
}

/**
 * Satisfying raised 3D button with gradient face, crisp bevel border, bottom depth lip,
 * and physical spring press-down animation.
 */
@Composable
fun Button3D(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    palette: Button3DPalette = TactilePalettes.Emerald,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    height: Dp = 54.dp,
    depth: Dp = 5.dp,
    cornerRadius: Dp = 16.dp,
    testTag: String? = null
) {
    val activePalette = if (enabled) palette else TactilePalettes.Disabled
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressOffset by animateDpAsState(
        targetValue = if (isPressed && enabled) depth - 1.dp else 0.dp,
        animationSpec = spring(stiffness = 700f),
        label = "btn3d_press"
    )
    val shape: Shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .height(height + depth)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        // Bottom 3D lip / shadow block
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .align(Alignment.BottomCenter)
                .clip(shape)
                .background(activePalette.bottomLip)
        )

        // Raised clickable top face
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .offset(y = pressOffset)
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(activePalette.topHighlight, activePalette.face)
                    )
                )
                .border(1.dp, activePalette.borderColor, shape)
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = ripple(color = Color.White.copy(alpha = 0.25f)),
                    onClick = onClick
                )
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = activePalette.content,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = activePalette.content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Compact square/pill 3D icon button (always >= 48dp touch target) for + / - steppers,
 * quick actions, and icon controls.
 */
@Composable
fun IconButton3D(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    palette: Button3DPalette = TactilePalettes.Emerald,
    enabled: Boolean = true,
    size: Dp = 48.dp,
    depth: Dp = 4.dp,
    cornerRadius: Dp = 13.dp,
    testTag: String? = null
) {
    val activePalette = if (enabled) palette else TactilePalettes.Disabled
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressOffset by animateDpAsState(
        targetValue = if (isPressed && enabled) depth - 1.dp else 0.dp,
        animationSpec = spring(stiffness = 750f),
        label = "icon3d_press"
    )
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .size(width = size, height = size + depth)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .align(Alignment.BottomCenter)
                .clip(shape)
                .background(activePalette.bottomLip)
        )
        Box(
            modifier = Modifier
                .size(size)
                .offset(y = pressOffset)
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(activePalette.topHighlight, activePalette.face)
                    )
                )
                .border(1.dp, activePalette.borderColor, shape)
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = ripple(color = Color.White.copy(alpha = 0.25f)),
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = activePalette.content,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/**
 * Large colorful 3D Quick Action tile with vertical icon + label for Dashboard navigation.
 */
@Composable
fun TileButton3D(
    label: String,
    icon: ImageVector,
    palette: Button3DPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    depth: Dp = 5.dp,
    testTag: String? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressOffset by animateDpAsState(
        targetValue = if (isPressed) depth - 1.dp else 0.dp,
        animationSpec = spring(stiffness = 700f),
        label = "tile3d_press"
    )
    val shape = RoundedCornerShape(18.dp)

    Box(
        modifier = modifier
            .height(86.dp + depth)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(86.dp)
                .align(Alignment.BottomCenter)
                .clip(shape)
                .background(palette.bottomLip)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(86.dp)
                .offset(y = pressOffset)
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(palette.topHighlight, palette.face)
                    )
                )
                .border(1.dp, palette.borderColor, shape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(color = Color.White.copy(alpha = 0.28f)),
                    onClick = onClick
                )
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = palette.content,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = palette.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Distinct separated section card with a tinted bottom elevation lip, crisp outer border,
 * and an optional bold colored header bar to clearly divide app sections.
 */
@Composable
fun SectionCard(
    title: String,
    accentColor: Color,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    Box(modifier = modifier.fillMaxWidth()) {
        // Subtle 3D raised base shadow lip
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(top = 4.dp)
                .clip(shape)
                .background(Color(0xFFC9D4CE))
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp)
                .clip(shape)
                .background(Color.White)
                .border(1.dp, Color(0xFFD5E0DA), shape)
        ) {
            // Distinct section header band
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(accentColor.copy(alpha = 0.09f))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(18.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(accentColor)
                    )
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF14211C)
                    )
                }
                if (trailing != null) {
                    trailing()
                }
            }
            // Thin accent separator under header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(accentColor.copy(alpha = 0.18f))
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                content = content
            )
        }
    }
}

/**
 * Maps food names (English & common variations) to real appetizing drawable photos.
 */
@DrawableRes
fun resolveFoodImageRes(itemName: String): Int? {
    val key = itemName.trim().lowercase()
    return when {
        key.contains("idli") || key.contains("idly") || key.contains("இட்லி") -> R.drawable.img_food_idli
        key.contains("dosa") || key.contains("dosai") || key.contains("roast") || key.contains("uthappam") || key.contains("தோசை") -> R.drawable.img_food_dosa
        key.contains("pongal") || key.contains("பொங்கல்") -> R.drawable.img_food_pongal
        key.contains("poori") || key.contains("puri") || key.contains("பூரி") -> R.drawable.img_food_poori
        key.contains("meal") || key.contains("thali") || key.contains("rice") || key.contains("சாப்பாடு") || key.contains("சாதம்") -> R.drawable.img_food_meals
        key.contains("parotta") || key.contains("paratha") || key.contains("barotta") || key.contains("பரோட்டா") -> R.drawable.img_food_parotta
        key.contains("tea") || key.contains("chai") || key.contains("டீ") -> R.drawable.img_food_tea
        key.contains("coffee") || key.contains("kapi") || key.contains("kaapi") || key.contains("காபி") -> R.drawable.img_food_coffee
        else -> null
    }
}

fun categoryTintColor(category: String): Color {
    return when (category.trim().lowercase()) {
        "tiffin" -> Color(0xFF0E7D54)
        "meals" -> Color(0xFFD96414)
        "bread" -> Color(0xFF9C5E1A)
        "beverages" -> Color(0xFF0D7C9D)
        "snacks" -> Color(0xFF723CC9)
        "desserts" -> Color(0xFFC22D65)
        else -> Color(0xFF2B56D1)
    }
}

@Composable
fun FoodThumbnail(
    itemName: String,
    category: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp
) {
    val imageRes = resolveFoodImageRes(itemName)
    val shape = RoundedCornerShape(cornerRadius)
    val accent = categoryTintColor(category)

    Box(
        modifier = modifier
            .clip(shape)
            .background(accent.copy(alpha = 0.12f))
            .border(1.dp, Color(0xFFD7E0DC), shape),
        contentAlignment = Alignment.Center
    ) {
        if (imageRes != null) {
            Image(
                painter = painterResource(id = imageRes),
                contentDescription = itemName,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Fastfood,
                    contentDescription = itemName,
                    tint = accent,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}
