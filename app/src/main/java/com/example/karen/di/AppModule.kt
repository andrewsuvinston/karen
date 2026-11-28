package com.example.karen.di

import com.example.karen.data.chat.InMemoryChatRepository
import com.example.karen.data.permissions.AndroidPermissionChecker
import com.example.karen.data.settings.InMemorySettingsRepository
import com.example.karen.domain.chat.ChatRepository
import com.example.karen.domain.settings.SettingsRepository
import com.example.karen.domain.skill.Skill
import com.example.karen.services.DeviceMemoryMonitor
import com.example.karen.ui.home.HomeViewModel
import com.example.karen.ui.permissions.PermissionsViewModel
import com.example.karen.ui.settings.SettingsViewModel
import com.example.karen.ui.skills.SkillsViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    single<SettingsRepository> { InMemorySettingsRepository() }
    single<List<Skill>> { emptyList() }
    single<ChatRepository> { InMemoryChatRepository(skills = get()) }
    single { AndroidPermissionChecker(androidContext()) }
    single { DeviceMemoryMonitor(androidContext()) }

    viewModel { HomeViewModel(chatRepository = get(), settingsRepository = get()) }
    viewModel { PermissionsViewModel(permissionChecker = get()) }
    viewModel { SettingsViewModel(settingsRepository = get(), memoryMonitor = get()) }
    viewModel { SkillsViewModel(skills = get()) }
}
