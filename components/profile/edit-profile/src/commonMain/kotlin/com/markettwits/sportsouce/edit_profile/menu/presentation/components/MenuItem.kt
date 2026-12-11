package com.markettwits.sportsouce.edit_profile.menu.presentation.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Public
import androidx.compose.ui.graphics.vector.ImageVector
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
    MenuItem.Base("Фото", OutPut.GoProfileImage, Icons.Outlined.PhotoCamera),
    MenuItem.Base("Обо мне", OutPut.GoProfileAbout, Icons.Outlined.Edit),
    MenuItem.Base("Данные", OutPut.GoChangeProfileInfo, Icons.Outlined.Person),
    MenuItem.Base("Размеры", OutPut.GoSizes, Icons.Outlined.Checkroom),
    MenuItem.Base("Соцсети", OutPut.GoSocialNetwork, Icons.Outlined.Public),
)

fun securityMenu() = listOf(
    MenuItem.Header("Безопасность"),
    MenuItem.Base("Пароль", OutPut.GoChangePassword, Icons.Outlined.Lock),
    MenuItem.Base("Выйти из аккаунта", OutPut.GoSignOut, Icons.AutoMirrored.Outlined.Logout, isDangerZone = true),
)
