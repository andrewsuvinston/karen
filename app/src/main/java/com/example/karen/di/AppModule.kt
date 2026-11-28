package com.example.karen.di

import com.example.karen.data.chat.InMemoryChatRepository
import com.example.karen.data.permissions.AndroidPermissionChecker
import com.example.karen.data.settings.InMemorySettingsRepository
import com.example.karen.data.skills.AndroidAlarmGateway
import com.example.karen.data.skills.AndroidAppLauncher
import com.example.karen.data.skills.AndroidContactGateway
import com.example.karen.data.skills.AndroidFlashlightGateway
import com.example.karen.data.skills.AndroidMediaGateway
import com.example.karen.data.skills.AndroidSystemSettingsGateway
import com.example.karen.data.voice.AndroidTextToSpeechEngine
import com.example.karen.data.voice.MultiModelSpeechRecognizerEngine
import com.example.karen.data.voice.SpeechModelManager
import com.example.karen.domain.chat.ChatRepository
import com.example.karen.domain.router.IntentRouter
import com.example.karen.domain.settings.SettingsRepository
import com.example.karen.domain.skill.Skill
import com.example.karen.domain.skills.AlarmGateway
import com.example.karen.domain.skills.AlarmSkill
import com.example.karen.domain.skills.AppLauncher
import com.example.karen.domain.skills.CallSkill
import com.example.karen.domain.skills.ContactGateway
import com.example.karen.domain.skills.FlashlightGateway
import com.example.karen.domain.skills.FlashlightSkill
import com.example.karen.domain.skills.MediaGateway
import com.example.karen.domain.skills.MediaSkill
import com.example.karen.domain.skills.OpenAppSkill
import com.example.karen.domain.skills.SystemSettingsGateway
import com.example.karen.domain.skills.SystemSettingsSkill
import com.example.karen.domain.skills.TimerSkill
import com.example.karen.domain.voice.SpeechRecognizerEngine
import com.example.karen.domain.voice.SpeechSynthesizer
import com.example.karen.services.DeviceMemoryMonitor
import com.example.karen.ui.accuracy.AccuracyTestViewModel
import com.example.karen.ui.home.HomeViewModel
import com.example.karen.ui.permissions.PermissionsViewModel
import com.example.karen.ui.settings.SettingsViewModel
import com.example.karen.ui.skills.SkillsViewModel
import com.example.karen.ui.voice.VoiceViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    single<SettingsRepository> { InMemorySettingsRepository() }
    single { AndroidPermissionChecker(androidContext()) }
    single { DeviceMemoryMonitor(androidContext()) }

    // Gateways
    single<AppLauncher> { AndroidAppLauncher(androidContext()) }
    single<ContactGateway> { AndroidContactGateway(androidContext()) }
    single<AlarmGateway> { AndroidAlarmGateway(androidContext()) }
    single<MediaGateway> { AndroidMediaGateway(androidContext()) }
    single<FlashlightGateway> { AndroidFlashlightGateway(androidContext()) }
    single<SystemSettingsGateway> { AndroidSystemSettingsGateway(androidContext()) }

    // Ordered skills (specific intents before generic OpenAppSkill)
    single<List<Skill>> {
        listOf(
            FlashlightSkill(get()),
            SystemSettingsSkill(get()),
            AlarmSkill(get()),
            TimerSkill(get()),
            MediaSkill(get()),
            CallSkill(get()),
            OpenAppSkill(get())
        )
    }

    single { IntentRouter(skills = get()) }
    single<ChatRepository> { InMemoryChatRepository(skills = get(), router = get()) }

    // Voice & Speech
    single { SpeechModelManager(androidContext(), settingsRepository = get()) }
    single {
        MultiModelSpeechRecognizerEngine(
            modelManager = get(),
            settingsRepository = get(),
            intentRouter = get(),
            contactGateway = get(),
            appLauncher = get()
        )
    }
    single<SpeechRecognizerEngine> { get<MultiModelSpeechRecognizerEngine>() }
    single<SpeechSynthesizer> { AndroidTextToSpeechEngine(androidContext()) }

    viewModel {
        HomeViewModel(
            chatRepository = get(),
            settingsRepository = get(),
            speechRecognizer = get(),
            speechSynthesizer = get()
        )
    }
    viewModel { PermissionsViewModel(permissionChecker = get()) }
    viewModel { SettingsViewModel(settingsRepository = get(), memoryMonitor = get()) }
    viewModel { SkillsViewModel(skills = get()) }
    viewModel {
        VoiceViewModel(
            modelManager = get(),
            speechRecognizer = get(),
            speechSynthesizer = get(),
            settingsRepository = get()
        )
    }
    viewModel {
        AccuracyTestViewModel(
            modelManager = get(),
            speechRecognizer = get(),
            settingsRepository = get(),
            intentRouter = get()
        )
    }
}
