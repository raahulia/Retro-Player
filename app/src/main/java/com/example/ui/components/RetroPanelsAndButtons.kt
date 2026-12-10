package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.ui.theme.LocalRetroColors
import com.example.ui.theme.TabularMonoLabelStyle

@Composable
fun RetroPanel(
    modifier: Modifier = Modifier,
    backgroundColor: Color = LocalRetroColors.current.creamPanel,
    cornerRadius: Dp = 12.dp,
    shadowOffset: Dp = 4.dp,
    doubleBorder: Boolean = false,
    showScrews: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(12.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = LocalRetroColors.current
    val shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressShift by animateDpAsState(
        targetValue = if (onClick != null && isPressed) (shadowOffset * 0.5f) else 0.dp,
        animationSpec = tween(80),
        label = "panelPress",
    )

    Box(modifier = modifier, propagateMinConstraints = true) {
        if (shadowOffset > 0.dp) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(y = shadowOffset)
                    .background(colors.shadowColor, shape),
            )
        }
        val surfaceModifier = Modifier
            .offset(y = pressShift)
            .clip(shape)
            .background(backgroundColor, shape)
            .border(2.dp, colors.borderCharcoal, shape)
            .let { base ->
                if (onClick != null) {
                    base.clickable(
                        interactionSource = interactionSource,
                        indication = ripple(),
                        onClick = onClick,
                    )
                } else {
                    base
                }
            }

        Box(modifier = surfaceModifier) {
            if (doubleBorder) {
                Box(
                    modifier = Modifier
                        .padding(5.dp)
                        .border(
                            1.dp,
                            colors.borderCharcoal.copy(alpha = 0.65f),
                            RoundedCornerShape((cornerRadius - 4.dp).coerceAtLeast(4.dp)),
                        )
                        .padding(contentPadding),
                    content = content,
                )
            } else {
                Box(
                    modifier = Modifier.padding(contentPadding),
                    content = content,
                )
            }

            if (showScrews) {
                RetroCornerScrews(
                    modifier = Modifier.matchParentSize(),
                    screwColor = colors.screwMetallic,
                    slotColor = colors.borderCharcoal,
                )
            }
        }
    }
}

@Composable
private fun RetroCornerScrews(
    modifier: Modifier = Modifier,
    screwColor: Color,
    slotColor: Color,
) {
    Canvas(modifier = modifier) {
        val inset = 9.dp.toPx()
        val radius = 3.2.dp.toPx()
        val slotLen = 2.0.dp.toPx()
        val positions = listOf(
            Offset(inset, inset),
            Offset(size.width - inset, inset),
            Offset(inset, size.height - inset),
            Offset(size.width - inset, size.height - inset),
        )
        positions.forEachIndexed { index, center ->
            drawCircle(color = slotColor, radius = radius + 1.dp.toPx(), center = center)
            drawCircle(color = screwColor, radius = radius, center = center)
            val dx = if (index % 2 == 0) slotLen else -slotLen
            drawLine(
                color = slotColor,
                start = Offset(center.x - dx, center.y - slotLen * 0.7f),
                end = Offset(center.x + dx, center.y + slotLen * 0.7f),
                strokeWidth = 1.2.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }
}

enum class RetroButtonVariant {
    Cream,
    PrimaryAccent,
    Slate,
    DarkDeck,
    Ivory,
}

@Composable
fun RetroButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: RetroButtonVariant = RetroButtonVariant.Cream,
    enabled: Boolean = true,
    shadowOffset: Dp = 3.dp,
    cornerRadius: Dp = 8.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val colors = LocalRetroColors.current
    val shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressShift by animateDpAsState(
        targetValue = if (isPressed && enabled) (shadowOffset * 0.67f) else 0.dp,
        animationSpec = tween(80),
        label = "btnPress",
    )

    val containerColor = when (variant) {
        RetroButtonVariant.Cream -> colors.creamPanel
        RetroButtonVariant.PrimaryAccent -> colors.accessibleOrange
        RetroButtonVariant.Slate -> colors.slateDeck
        RetroButtonVariant.DarkDeck -> colors.darkDeck
        RetroButtonVariant.Ivory -> colors.chassisBackground
    }.let { if (enabled) it else it.copy(alpha = 0.55f) }

    val contentColor = when (variant) {
        RetroButtonVariant.PrimaryAccent, RetroButtonVariant.DarkDeck -> colors.inverseText
        else -> colors.primaryText
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .padding(bottom = shadowOffset),
        propagateMinConstraints = true,
    ) {
        if (enabled) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(y = shadowOffset)
                    .background(colors.shadowColor, shape),
            )
        }
        Surface(
            modifier = Modifier
                .offset(y = pressShift)
                .defaultMinSize(minHeight = 42.dp)
                .clip(shape)
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = ripple(),
                    role = Role.Button,
                    onClick = onClick,
                ),
            shape = shape,
            color = containerColor,
            contentColor = contentColor,
            border = BorderStroke(2.dp, colors.borderCharcoal),
        ) {
            Row(
                modifier = Modifier.padding(contentPadding),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        }
    }
}

@Composable
fun RetroIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    variant: RetroButtonVariant = RetroButtonVariant.Cream,
    size: Dp = 42.dp,
    shadowOffset: Dp = 2.dp,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = LocalRetroColors.current
    val shape = RoundedCornerShape(8.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressShift by animateDpAsState(
        targetValue = if (isPressed && enabled) shadowOffset else 0.dp,
        animationSpec = tween(80),
        label = "iconBtnPress",
    )

    val containerColor = when (variant) {
        RetroButtonVariant.Cream -> colors.creamPanel
        RetroButtonVariant.PrimaryAccent -> colors.accessibleOrange
        RetroButtonVariant.Slate -> colors.slateDeck
        RetroButtonVariant.DarkDeck -> colors.darkDeck
        RetroButtonVariant.Ivory -> colors.chassisBackground
    }.let { if (enabled) it else it.copy(alpha = 0.55f) }

    val contentColor = when (variant) {
        RetroButtonVariant.PrimaryAccent, RetroButtonVariant.DarkDeck -> colors.inverseText
        else -> colors.primaryText
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .padding(bottom = shadowOffset),
        contentAlignment = Alignment.Center,
    ) {
        if (enabled) {
            Box(
                modifier = Modifier
                    .size(size)
                    .offset(y = shadowOffset)
                    .background(colors.shadowColor, shape),
            )
        }
        Surface(
            modifier = Modifier
                .size(size)
                .offset(y = pressShift)
                .clip(shape)
                .semantics { this.contentDescription = contentDescription }
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = ripple(),
                    role = Role.Button,
                    onClick = onClick,
                ),
            shape = shape,
            color = containerColor,
            contentColor = contentColor,
            border = BorderStroke(2.dp, colors.borderCharcoal),
        ) {
            Box(contentAlignment = Alignment.Center, content = content)
        }
    }
}

@Composable
fun RetroToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetroColors.current
    val trackColor by animateColorAsState(
        targetValue = if (checked) colors.darkDeck else colors.steelTrack,
        animationSpec = tween(120),
        label = "switchTrack",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 0.dp,
        animationSpec = tween(120),
        label = "switchThumb",
    )
    val thumbColor = if (checked) colors.accentOrange else colors.creamPanel

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .semantics {
                contentDescription = label
                stateDescription = if (checked) "On" else "Off"
            }
            .clip(CircleShape)
            .clickable(role = Role.Switch) { onCheckedChange(!checked) },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = 52.dp, height = 30.dp)
                .background(trackColor, CircleShape)
                .border(2.dp, colors.borderCharcoal, CircleShape)
                .padding(4.dp),
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(20.dp)
                    .background(thumbColor, CircleShape)
                    .border(2.dp, colors.borderCharcoal, CircleShape),
            )
        }
    }
}

@Composable
fun RetroBadge(
    text: String,
    modifier: Modifier = Modifier,
    backgroundColor: Color = LocalRetroColors.current.chassisBackground,
    textColor: Color = LocalRetroColors.current.primaryText,
    showLedDot: Boolean = false,
    ledColor: Color = LocalRetroColors.current.accentOrange,
) {
    val colors = LocalRetroColors.current
    Row(
        modifier = modifier
            .background(backgroundColor, RoundedCornerShape(6.dp))
            .border(1.5.dp, colors.borderCharcoal, RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showLedDot) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(ledColor, CircleShape)
                    .border(1.dp, colors.borderCharcoal, CircleShape),
            )
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text = text,
            style = TabularMonoLabelStyle,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun RetroFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetroColors.current
    val bg = if (selected) colors.darkDeck else colors.creamPanel
    val fg = if (selected) colors.inverseText else colors.primaryText
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .padding(bottom = if (selected) 2.dp else 0.dp),
        contentAlignment = Alignment.Center,
        propagateMinConstraints = true,
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(y = 2.dp)
                    .background(colors.shadowColor, shape),
            )
        }
        Surface(
            modifier = Modifier
                .clip(shape)
                .clickable(role = Role.Tab, onClick = onClick),
            shape = shape,
            color = bg,
            contentColor = fg,
            border = BorderStroke(2.dp, colors.borderCharcoal),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                maxLines = 1,
            )
        }
    }
}

@Composable
fun RetroArtwork(
    artworkUri: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(8.dp),
    borderWidth: Dp = 2.dp,
) {
    val colors = LocalRetroColors.current
    val context = LocalContext.current
    Box(
        modifier = modifier
            .clip(shape)
            .background(colors.steelTrack, shape)
            .border(borderWidth, colors.borderCharcoal, shape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.Album,
            contentDescription = null,
            tint = colors.darkDeck.copy(alpha = 0.65f),
            modifier = Modifier.fillMaxSize(0.45f),
        )
        if (!artworkUri.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(artworkUri)
                    .crossfade(true)
                    .build(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
