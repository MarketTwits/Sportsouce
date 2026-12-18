package com.markettwits.sportsouce.profile.authorized.authorized.presentation.composable

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import com.markettwits.core_ui.items.components.cards.OnBackgroundCard
import com.markettwits.core_ui.items.components.navigation.sauceVerticalScroll
import com.markettwits.core_ui.items.components.progress.SauceSkeleton
import com.markettwits.core_ui.items.components.progress.SauceSkeletonGroup
import com.markettwits.core_ui.items.screens.AdaptivePane
import com.markettwits.core_ui.items.theme.*

@Composable
internal fun ProfileLoadingContent() {
    SauceSkeletonGroup(Modifier.fillMaxSize().background(SauceTheme.colors.background), "Загрузка профиля") {
        Column(Modifier.fillMaxSize().sauceVerticalScroll(rememberScrollState()).statusBarsPadding()) {
            AdaptivePane(fillHeight = false) {
                Column(Modifier.fillMaxWidth().padding(horizontal = SauceSpacing.large).padding(top = SauceSpacing.medium),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.fillMaxWidth()) {
                        SauceSkeleton(Modifier.align(Alignment.TopStart).size(SauceSizes.touchTarget), SauceShapes.button)
                        SauceSkeleton(Modifier.align(Alignment.TopCenter).size(ProfileAvatarSize), SauceShapes.button)
                        SauceSkeleton(Modifier.align(Alignment.TopEnd).size(SauceSizes.touchTarget), SauceShapes.button)
                    }
                    Spacer(Modifier.height(SauceSpacing.large))
                    SauceSkeleton(Modifier.fillMaxWidth(.42f).height(SauceSizes.icon))
                    Spacer(Modifier.height(SauceSpacing.extraLarge))
                    SauceSkeleton(Modifier.fillMaxWidth(.58f).height(SauceSpacing.large))
                    Spacer(Modifier.height(SauceSpacing.extraLarge))
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        if (stackProfileActions(maxWidth, LocalDensity.current.fontScale)) {
                            Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                                repeat(3) { SauceSkeleton(Modifier.fillMaxWidth().height(SauceSizes.fieldMinHeight), SauceShapes.field) }
                            }
                        } else Row(horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                            repeat(3) {
                                SauceSkeleton(Modifier.weight(1f).height(SauceSizes.touchTarget + SauceSpacing.large + SauceSpacing.extraSmall),
                                    SauceShapes.field)
                            }
                        }
                    }
                    Spacer(Modifier.height(SauceSpacing.section))
                    SauceSkeleton(Modifier.align(Alignment.Start).fillMaxWidth(.48f).height(SauceSizes.icon))
                    Spacer(Modifier.height(SauceSpacing.extraLarge))
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        OnBackgroundCard(Modifier.width(registrationWidth(maxWidth + SauceSpacing.section, true))) {
                            RegistrationCardLayout(photo = { SauceSkeleton(it, SauceShapes.field) }) {
                                Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
                                    SauceSkeleton(Modifier.fillMaxWidth().height(SauceSizes.icon))
                                    SauceSkeleton(Modifier.fillMaxWidth(.8f).height(SauceSpacing.large))
                                    SauceSkeleton(Modifier.fillMaxWidth(.6f).height(SauceSizes.icon))
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(SauceSpacing.extraLarge))
                    SauceSkeleton(Modifier.align(Alignment.Start).fillMaxWidth(.4f).height(SauceSizes.icon))
                    Spacer(Modifier.height(SauceSpacing.medium))
                    OnBackgroundCard {
                        repeat(2) {
                            Row(Modifier.padding(SauceSpacing.medium), horizontalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
                                SauceSkeleton(Modifier.size(SauceSizes.fieldMinHeight), SauceShapes.field)
                                Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                                    SauceSkeleton(Modifier.fillMaxWidth(.8f).height(SauceSizes.icon))
                                    SauceSkeleton(Modifier.fillMaxWidth(.55f).height(SauceSpacing.large))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
