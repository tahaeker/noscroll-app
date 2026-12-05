package com.noscroll.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.noscroll.app.service.AccessibilityBindingState
import com.noscroll.app.ui.DeviceOemHelper
import com.noscroll.app.ui.components.motion.StarBorderButton
import com.noscroll.app.ui.i18n.Strings
import com.noscroll.app.ui.theme.NoScrollPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccessibilityGuideSheet(
    bindingState: AccessibilityBindingState,
    oemProfile: DeviceOemHelper.OemProfile,
    restrictedSettingsGuide: String?,
    onDismiss: () -> Unit,
    onGoToAccessibility: () -> Unit,
    onOpenAppInfoForRestricted: () -> Unit,
) {
    val palette = NoScrollPalette.current
    val str = Strings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isRebindNeeded = bindingState == AccessibilityBindingState.ENABLED_BUT_UNBOUND

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surface,
        contentColor = palette.textPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .testTag("accessibility_guide_sheet"),
        ) {
            Text(
                text = if (isRebindNeeded) str.guideRebindTitle else str.guideSetupTitle,
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary,
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = if (isRebindNeeded) str.guideRebindDesc else str.guideSetupDesc,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
            )

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.accentSoft,
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = str.guideTargetPath(oemProfile.accessibilityMenuPath),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.accent,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                oemProfile.accessibilitySteps.forEachIndexed { idx, step ->
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(palette.surfaceHigh),
                        ) {
                            Text(
                                text = "${idx + 1}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = palette.textPrimary,
                            )
                        }
                        Text(
                            text = step,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            if (restrictedSettingsGuide != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.warningSoft,
                    border = BorderStroke(1.dp, palette.warning.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            onDismiss()
                            onOpenAppInfoForRestricted()
                        },
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = restrictedSettingsGuide,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textPrimary,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = str.guideRestrictedBtn,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.warning,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            StarBorderButton(
                text = str.guideGoSettingsBtn,
                filled = true,
                accentColor = if (isRebindNeeded) palette.warning else palette.accent,
                onClick = {
                    onDismiss()
                    onGoToAccessibility()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
                    .testTag("guide_go_accessibility_btn"),
            )
        }
    }
}
