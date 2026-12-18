package com.markettwits.sportsouce.edit_profile.social_network.presentation.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.markettwits.core_ui.items.components.cards.OnBackgroundCard
import com.markettwits.core_ui.items.components.textField.PersonFieldHints
import com.markettwits.core_ui.items.components.textField.OutlinePhoneTextFiled
import com.markettwits.core_ui.items.components.textField.OutlinedTextFieldBase
import com.markettwits.core_ui.items.image.social_networks.SocialBrand
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.edit_profile.social_network.domain.UserSocialNetwork

@Composable
fun ProfileSocialNetworkContent(
    modifier: Modifier = Modifier,
    user: UserSocialNetwork,
    onUserChange: (UserSocialNetwork) -> Unit
) {
    // Keyboard and focus management
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    // Focus requesters for navigation between fields
    val telegramFocusRequester = remember { FocusRequester() }
    val whatsAppFocusRequester = remember { FocusRequester() }
    val vkFocusRequester = remember { FocusRequester() }
    val instagramFocusRequester = remember { FocusRequester() }
    OnBackgroundCard(
        modifier = modifier,
    ) {
        val localModifier = Modifier.padding(SauceSpacing.small)
        Column(modifier = localModifier) {
            val label = "Ссылка или никнейм"
            SocialNetworkRow(localModifier, SocialBrand.Telegram)
            OutlinedTextFieldBase(
                modifier = localModifier.focusRequester(telegramFocusRequester),
                value = user.telegram,
                placeholder = { Text("t.me/username") },
                onValueChange = { newValue -> onUserChange(user.copy(telegram = newValue)) },
                label = label,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Next
                ),
                onKeyboardAction = {
                    whatsAppFocusRequester.requestFocus()
                }
            )
            SocialNetworkRow(localModifier, SocialBrand.WhatsApp)
            OutlinePhoneTextFiled(
                modifier = localModifier.focusRequester(whatsAppFocusRequester),
                value = user.whatsApp,
                onValueChange = { newValue -> onUserChange(user.copy(whatsApp = newValue)) },
                label = "Номер телефона",
                placeholder = PersonFieldHints.Phone,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Next
                ),
                onKeyboardAction = { vkFocusRequester.requestFocus() }
            )
            SocialNetworkRow(localModifier, SocialBrand.VK)
            OutlinedTextFieldBase(
                modifier = localModifier.focusRequester(vkFocusRequester),
                value = user.vk,
                placeholder = { Text("vk.com/username") },
                onValueChange = { newValue -> onUserChange(user.copy(vk = newValue)) },
                label = label,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Next
                ),
                onKeyboardAction = {
                    instagramFocusRequester.requestFocus()
                }
            )
            SocialNetworkRow(localModifier, SocialBrand.Instagram)
            OutlinedTextFieldBase(
                modifier = localModifier.focusRequester(instagramFocusRequester),
                value = user.instagram,
                placeholder = { Text("instagram.com/username") },
                onValueChange = { newValue -> onUserChange(user.copy(instagram = newValue)) },
                label = label,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Done
                ),
                onKeyboardAction = {
                    keyboardController?.hide()
                    focusManager.clearFocus()
                }
            )
        }
    }
}

@Composable
private fun SocialNetworkRow(modifier: Modifier, brand: SocialBrand) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SauceSpacing.medium),
    ) {
        Image(brand.icon, contentDescription = null, modifier = Modifier.size(SauceSizes.icon))
        Text(text = brand.label, style = MaterialTheme.typography.titleSmall, color = SauceTheme.colors.textPrimary)
    }
}
