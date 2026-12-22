package com.nuvio.app.features.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.nuvio.app.core.build.AppFeaturePolicy
import com.nuvio.app.core.ui.AppTheme
import com.nuvio.app.core.ui.NuvioToastController
import com.nuvio.app.core.ui.ThemeColors
import com.nuvio.app.core.ui.labelRes
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.core.ui.watchfirst.WfSlantShape
import com.nuvio.app.core.ui.watchfirst.WfThemeChange
import com.nuvio.app.core.ui.watchfirst.WfWordmark
import com.nuvio.app.core.ui.watchfirst.coverResource
import com.nuvio.app.core.ui.watchfirst.wfLook
import com.nuvio.app.core.ui.watchfirst.wfPress
import com.nuvio.app.features.access.WATCHFIRST_WHATSAPP
import com.nuvio.app.features.access.WatchfirstAccess
import com.nuvio.app.features.access.watchfirstMaxLink
import com.nuvio.app.features.home.HomeRepository
import com.nuvio.app.features.membership.watchfirstThemes
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** The complete themes as small living covers. On the Básico plan the five extra ones lead to the MAX plan. */
@Composable
internal fun WfThemePicker(
    selectedTheme: AppTheme,
    isTablet: Boolean,
    onOlderThemeSelected: (AppTheme) -> Unit,
) {
    val access by WatchfirstAccess.state.collectAsStateWithLifecycle()
    val home by HomeRepository.uiState.collectAsStateWithLifecycle()
    val max = access.plan == "max"
    val posters = remember(home.heroItems) { home.heroItems.mapNotNull { it.poster }.take(2) }
    val uri = LocalUriHandler.current
    Column(
        modifier = Modifier.fillMaxWidth().padding(if (isTablet) 20.dp else 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        BoxWithConstraints {
            val columns = if (maxWidth >= 600.dp) 3 else 2
            val gap = if (columns == 3) 18.dp else 12.dp
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                (listOf(AppTheme.WHITE) + watchfirstThemes).chunked(columns).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                        row.forEach { theme ->
                            val locked = !max && theme != AppTheme.WHITE
                            ThemeCover(
                                theme = theme,
                                posters = posters,
                                selected = theme == selectedTheme,
                                locked = locked,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    if (!locked) {
                                        WfThemeChange.request(theme)
                                    } else {
                                        val link = watchfirstMaxLink(access.access?.whatsapp ?: WATCHFIRST_WHATSAPP, WatchfirstAccess.savedEmail)
                                        runCatching { uri.openUri(link) }
                                            .onFailure { NuvioToastController.show("Fale com a WATCHFIRST para mudar para o plano MAX.") }
                                    }
                                },
                            )
                        }
                        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
        if (!max) {
            Text(
                text = "Os temas completos fazem parte do plano MAX. Toque em um deles para pedir a mudança pelo WhatsApp.",
                color = MaterialTheme.nuvio.colors.textSecondary,
                fontSize = 14.sp,
                lineHeight = 20.sp,
            )
        } else if (AppFeaturePolicy.themeSelectionEnabled) {
            Text("Outras cores", color = MaterialTheme.nuvio.colors.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            AppearanceThemePicker(isTablet = isTablet, selectedTheme = selectedTheme, onThemeSelected = onOlderThemeSelected)
        }
    }
}

@Composable
private fun ThemeCover(
    theme: AppTheme,
    posters: List<String>,
    selected: Boolean,
    locked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nuvio.colors
    val palette = remember(theme) { ThemeColors.getColorPalette(theme) }
    val look = remember(theme) { wfLook(theme, palette) }
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .wfPress(interaction, 0.96f)
            .selectable(selected, interactionSource = interaction, indication = null, role = Role.RadioButton, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .border(if (selected) 3.dp else 0.dp, if (selected) colors.focusRing else Color.Transparent, SelectionShape)
                .padding(5.dp)
                .aspectRatio(1.55f)
                .clip(CoverShape)
                .background(palette.background)
                .border(1.dp, look.secondaryBorder, CoverShape),
        ) {
            val unit: Dp = maxWidth / 100f
            look.scene?.let { scene ->
                Image(painterResource(scene.coverResource()), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
            Box(Modifier.fillMaxSize().drawWithContent {
                if (look.light) {
                    drawRect(Brush.linearGradient(listOf(Color(0x73FFFFFF), Color(0x1FFFFFFF)), Offset.Zero, Offset(size.width * .3f, size.height * .6f)), alpha = .7f)
                } else {
                    drawRect(Brush.verticalGradient(listOf(palette.background.copy(alpha = .10f), palette.background.copy(alpha = .55f))))
                }
            })
            WfWordmark(Modifier.padding(start = unit * 7, top = unit * 6).height(unit * 8), look = look)
            Row(
                modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(unit * 7),
                horizontalArrangement = Arrangement.spacedBy(unit * 4),
                verticalAlignment = Alignment.Bottom,
            ) {
                repeat(2) { index ->
                    val shape = RoundedCornerShape(5.dp)
                    Box(Modifier.width(unit * 20).aspectRatio(2f / 3f).clip(shape).background(palette.backgroundCard).border(look.posterBorderWidth, look.posterBorder, shape)) {
                        posters.getOrNull(index)?.let { AsyncImage(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                    }
                }
                Spacer(Modifier.weight(1f))
                Box(Modifier.width(unit * 28).height(unit * 11).clip(MiniButtonShape).background(look.buttonBrush).border(1.dp, look.buttonBorder, MiniButtonShape))
            }
            if (locked) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(7.dp)
                        .clip(MiniButtonShape)
                        .background(Color(0xD9000000))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Rounded.Lock, null, Modifier.size(12.dp), tint = Color.White)
                    Text("MAX", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Row(Modifier.padding(horizontal = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                text = if (theme == AppTheme.WHITE) "Padrão" else stringResource(theme.labelRes),
                modifier = Modifier.weight(1f, fill = false),
                color = colors.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (selected) Icon(Icons.Rounded.Check, "Tema escolhido", Modifier.size(18.dp), tint = colors.accent)
        }
    }
}

private val CoverShape = RoundedCornerShape(14.dp)
private val SelectionShape = RoundedCornerShape(19.dp)
private val MiniButtonShape = WfSlantShape(6.dp)
