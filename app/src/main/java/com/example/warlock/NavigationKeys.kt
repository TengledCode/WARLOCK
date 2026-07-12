package com.example.warlock

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable data object Dashboard : NavKey
@Serializable data object Shopping : NavKey
@Serializable data object Todo : NavKey
@Serializable data object Finance : NavKey
@Serializable data object Fitness : NavKey
