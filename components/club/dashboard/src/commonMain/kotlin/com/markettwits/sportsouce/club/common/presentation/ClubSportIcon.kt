package com.markettwits.sportsouce.club.common.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.DownhillSkiing
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Pool
import androidx.compose.material.icons.outlined.Sports
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.sportsouce.club.info.domain.models.Training

internal val Training.discipline get() = clubSport(sport.ifBlank { type })

@Composable
internal fun ClubSportIcon(training: Training, modifier: Modifier = Modifier) {
    val sport = training.discipline
    val accent = training.clubAccent.clubColors()
    val icon = when (sport) {
        ClubSport.Running -> Icons.AutoMirrored.Filled.DirectionsRun
        ClubSport.Skiing -> Icons.Filled.DownhillSkiing
        ClubSport.Swimming -> Icons.Filled.Pool
        ClubSport.Strength -> Icons.Filled.FitnessCenter
        ClubSport.Other -> Icons.Outlined.Sports
    }
    Box(modifier.size(44.dp).background(accent.container, SauceShapes.field), contentAlignment = Alignment.Center) {
        Icon(icon, null, Modifier.size(SauceSizes.icon), tint = accent.content)
    }
}
