package com.markettwits.sportsouce.edit_profile.menu.presentation.components

import androidx.compose.ui.graphics.vector.ImageVector
import com.markettwits.core_ui.items.icons.SauceIcons
import com.markettwits.sportsouce.edit_profile.ProfileSectionTitle
import com.markettwits.sportsouce.edit_profile.menu.presentation.component.EditProfileMenuComponentComponent.OutPut

sealed class MenuItem(
    val title: String,
    val isDangerZone: Boolean,
) {
    class Base(
        title: String,
        val output: OutPut,
        val icon: ImageVector? = null,
        isDangerZone: Boolean = false,
    ) : MenuItem(title, isDangerZone)

    class Header(title: String) : MenuItem(title, false)
}

fun profileMenu() = listOf<MenuItem>(
    MenuItem.Header("Профиль"),
    MenuItem.Base(ProfileSectionTitle.Photo, OutPut.GoProfileImage, SauceIcons.Camera),
    MenuItem.Base(ProfileSectionTitle.About, OutPut.GoProfileAbout, SauceIcons.Edit),
    MenuItem.Base(ProfileSectionTitle.PersonalData, OutPut.GoChangeProfileInfo, SauceIcons.User),
    MenuItem.Base(ProfileSectionTitle.Sizes, OutPut.GoSizes, SauceIcons.Hanger),
    MenuItem.Base(ProfileSectionTitle.SocialNetworks, OutPut.GoSocialNetwork, SauceIcons.World),
)

fun securityMenu() = listOf(
    MenuItem.Header("Безопасность"),
    MenuItem.Base(ProfileSectionTitle.ChangePassword, OutPut.GoChangePassword, SauceIcons.Lock),
    MenuItem.Base("Выйти из аккаунта", OutPut.GoSignOut, SauceIcons.LogOut, isDangerZone = true),
)
