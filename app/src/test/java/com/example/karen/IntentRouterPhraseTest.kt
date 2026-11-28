package com.example.karen

import com.example.karen.domain.router.IntentRouter
import com.example.karen.domain.skill.SkillResult
import com.example.karen.domain.skills.AlarmGateway
import com.example.karen.domain.skills.AlarmSkill
import com.example.karen.domain.skills.AppEntry
import com.example.karen.domain.skills.AppLauncher
import com.example.karen.domain.skills.CallSkill
import com.example.karen.domain.skills.ContactEntry
import com.example.karen.domain.skills.ContactGateway
import com.example.karen.domain.skills.FlashlightGateway
import com.example.karen.domain.skills.FlashlightSkill
import com.example.karen.domain.skills.MediaAction
import com.example.karen.domain.skills.MediaGateway
import com.example.karen.domain.skills.MediaSkill
import com.example.karen.domain.skills.OpenAppSkill
import com.example.karen.domain.skills.SettingsPanel
import com.example.karen.domain.skills.SystemSettingsGateway
import com.example.karen.domain.skills.SystemSettingsSkill
import com.example.karen.domain.skills.TimerSkill
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

@RunWith(Parameterized::class)
class IntentRouterPhraseTest(
    private val phrase: String,
    private val expectedSkillName: String?,
    private val expectedActionTag: String?
) {

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{index}: \"{0}\" -> {1} ({2})")
        fun data(): Collection<Array<Any?>> = listOf(
            // Flashlight (6)
            arrayOf("turn on flashlight", "Flashlight", "flash_on"),
            arrayOf("turn off flashlight", "Flashlight", "flash_off"),
            arrayOf("enable torch", "Flashlight", "flash_on"),
            arrayOf("turn on flaslight", "Flashlight", "flash_on"),
            arrayOf("troch off", "Flashlight", "flash_off"),
            arrayOf("please activate flash light", "Flashlight", "flash_on"),

            // System Settings (8)
            arrayOf("open wifi settings", "System Settings", "panel_WIFI"),
            arrayOf("open wfi settings", "System Settings", "panel_WIFI"),
            arrayOf("open bluetoth settings", "System Settings", "panel_BLUETOOTH"),
            arrayOf("show brightness settings", "System Settings", "panel_DISPLAY"),
            arrayOf("open batery settings", "System Settings", "panel_BATTERY"),
            arrayOf("turn on do not disturb", "System Settings", "panel_SOUND"),
            arrayOf("open airplane mode settings", "System Settings", "panel_AIRPLANE"),
            arrayOf("open settings", "System Settings", "panel_GENERAL"),

            // Alarms (6)
            arrayOf("set an alarm for 7:30 am", "Alarms", "alarm_7_30"),
            arrayOf("wake me up at 6 am", "Alarms", "alarm_6_0"),
            arrayOf("set alram for 9:15 pm", "Alarms", "alarm_21_15"),
            arrayOf("alarm for 12:00 pm", "Alarms", "alarm_12_0"),
            arrayOf("show alarms", "Alarms", "show_alarms"),
            arrayOf("set an alarm", "Alarms", "error"),

            // Timers (6)
            arrayOf("set a timer for 10 minutes", "Timers", "timer_600"),
            arrayOf("timmer for 30 seconds", "Timers", "timer_30"),
            arrayOf("countdown 1 hour 15 minutes", "Timers", "timer_4500"),
            arrayOf("start a timer for 5 min", "Timers", "timer_300"),
            arrayOf("timer 2 hrs", "Timers", "timer_7200"),
            arrayOf("set a timer", "Timers", "error"),

            // Media & Volume (8)
            arrayOf("pause music", "Media & Volume", "media_PAUSE"),
            arrayOf("play music", "Media & Volume", "media_PLAY"),
            arrayOf("next song", "Media & Volume", "media_NEXT"),
            arrayOf("skip", "Media & Volume", "media_NEXT"),
            arrayOf("previous track", "Media & Volume", "media_PREVIOUS"),
            arrayOf("volum up", "Media & Volume", "media_VOLUME_UP"),
            arrayOf("turn down volume", "Media & Volume", "media_VOLUME_DOWN"),
            arrayOf("mute volume", "Media & Volume", "media_MUTE"),

            // Calls (5)
            arrayOf("call Mom", "Phone Calls", "call_confirm"),
            arrayOf("dial Alex", "Phone Calls", "call_confirm"),
            arrayOf("ring Sarah", "Phone Calls", "error"),
            arrayOf("please call Mo", "Phone Calls", "call_confirm"),
            arrayOf("phone Alexandra", "Phone Calls", "call_confirm"),

            // Open Apps (7)
            arrayOf("open Calculator", "Open Apps", "app_com.android.calculator2"),
            arrayOf("opne calc", "Open Apps", "app_com.android.calculator2"),
            arrayOf("lauch spotfy", "Open Apps", "app_com.spotify.music"),
            arrayOf("start chrom", "Open Apps", "app_com.android.chrome"),
            arrayOf("open WhatsApp", "Open Apps", "app_com.whatsapp"),
            arrayOf("open whatsap", "Open Apps", "app_com.whatsapp"),
            arrayOf("open nonExistentAppXYZ", "Open Apps", "error"),

            // Wrong / Non-command inputs -> must NOT match any offline skill (8)
            arrayOf("", null, null),
            arrayOf("   ", null, null),
            arrayOf("what is the capital of France?", null, null),
            arrayOf("tell me a joke", null, null),
            arrayOf("why is the sky blue", null, null),
            arrayOf("flashlight", null, null),
            arrayOf("write a haiku about rain", null, null),
            arrayOf("2 + 2 equals 4", null, null)
        )
    }

    @Test
    fun `router matches expected skill and executes cleanly`() = runTest {
        val recorder = mutableListOf<String>()
        val router = buildTestRouter(recorder)

        val matched = router.findMatchingSkill(phrase)
        assertEquals("Phrase: $phrase", expectedSkillName, matched?.name)

        if (expectedSkillName != null) {
            val result = router.route(phrase)
            assertNotNull(result)
            when (expectedActionTag) {
                "error" -> assertTrue("Expected Error for '$phrase' but got $result", result is SkillResult.Error)
                "call_confirm" -> {
                    assertTrue(result is SkillResult.Success && result.requiresConfirmation)
                }
                else -> {
                    assertTrue("Expected Success for '$phrase' but got $result", result is SkillResult.Success)
                    assertTrue(
                        "Expected '$expectedActionTag' in $recorder",
                        recorder.contains(expectedActionTag)
                    )
                }
            }
        } else {
            assertNull(router.route(phrase))
        }
    }

    private fun buildTestRouter(recorder: MutableList<String>): IntentRouter {
        val flashlight = object : FlashlightGateway {
            override fun setFlashlight(enabled: Boolean): SkillResult {
                recorder.add(if (enabled) "flash_on" else "flash_off")
                return SkillResult.Success("ok")
            }
        }
        val settings = object : SystemSettingsGateway {
            override fun openPanel(panel: SettingsPanel): Boolean {
                recorder.add("panel_${panel.name}")
                return true
            }
        }
        val alarms = object : AlarmGateway {
            override fun setAlarm(hour24: Int, minute: Int, label: String?): Boolean {
                recorder.add("alarm_${hour24}_$minute")
                return true
            }

            override fun setTimer(seconds: Int, label: String?): Boolean {
                recorder.add("timer_$seconds")
                return true
            }

            override fun showAlarms(): Boolean {
                recorder.add("show_alarms")
                return true
            }
        }
        val media = object : MediaGateway {
            override fun performMediaAction(action: MediaAction): SkillResult {
                recorder.add("media_${action.name}")
                return SkillResult.Success("ok")
            }
        }
        val contacts = object : ContactGateway {
            override fun hasContactsPermission() = true
            override fun hasCallPermission() = true
            override fun findContacts(query: String) = listOf(
                ContactEntry("Mom", "+15550001111"),
                ContactEntry("Alexandra", "+15550002222")
            )

            override fun placeCall(phoneNumber: String): Boolean {
                recorder.add("placed_call_$phoneNumber")
                return true
            }
        }
        val apps = object : AppLauncher {
            override fun getLaunchableApps() = listOf(
                AppEntry("Calculator", "com.android.calculator2"),
                AppEntry("Spotify", "com.spotify.music"),
                AppEntry("Chrome", "com.android.chrome"),
                AppEntry("WhatsApp", "com.whatsapp")
            )

            override fun launchApp(packageName: String): Boolean {
                recorder.add("app_$packageName")
                return true
            }
        }

        return IntentRouter(
            listOf(
                FlashlightSkill(flashlight),
                SystemSettingsSkill(settings),
                AlarmSkill(alarms),
                TimerSkill(alarms),
                MediaSkill(media),
                CallSkill(contacts),
                OpenAppSkill(apps)
            )
        )
    }
}
