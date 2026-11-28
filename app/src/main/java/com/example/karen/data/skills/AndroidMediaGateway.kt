package com.example.karen.data.skills

import android.content.Context
import android.media.AudioManager
import android.os.SystemClock
import android.view.KeyEvent
import com.example.karen.domain.skill.SkillResult
import com.example.karen.domain.skills.MediaAction
import com.example.karen.domain.skills.MediaGateway

class AndroidMediaGateway(private val context: Context) : MediaGateway {

    private val audioManager: AudioManager
        get() = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    override fun performMediaAction(action: MediaAction): SkillResult {
        return when (action) {
            MediaAction.PLAY -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY, "Resumed playback.")
            MediaAction.PAUSE -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PAUSE, "Paused playback.")
            MediaAction.TOGGLE_PLAY_PAUSE -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, "Toggled playback.")
            MediaAction.NEXT -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT, "Skipped to next track.")
            MediaAction.PREVIOUS -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS, "Went to previous track.")
            MediaAction.STOP -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_STOP, "Stopped playback.")
            MediaAction.VOLUME_UP -> adjustVolume(AudioManager.ADJUST_RAISE, "Turned volume up.")
            MediaAction.VOLUME_DOWN -> adjustVolume(AudioManager.ADJUST_LOWER, "Turned volume down.")
            MediaAction.MUTE -> adjustVolume(AudioManager.ADJUST_MUTE, "Muted media volume.")
            MediaAction.UNMUTE -> adjustVolume(AudioManager.ADJUST_UNMUTE, "Unmuted media volume.")
        }
    }

    private fun dispatchMediaKey(keyCode: Int, successMsg: String): SkillResult {
        return runCatching {
            val now = SystemClock.uptimeMillis()
            val down = KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0)
            val up = KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0)
            audioManager.dispatchMediaKeyEvent(down)
            audioManager.dispatchMediaKeyEvent(up)
            SkillResult.Success(successMsg)
        }.getOrElse {
            SkillResult.Unsupported("I can't do that on this phone.")
        }
    }

    private fun adjustVolume(direction: Int, successMsg: String): SkillResult {
        return runCatching {
            audioManager.adjustStreamVolume(
                AudioManager.STREAM_MUSIC,
                direction,
                AudioManager.FLAG_SHOW_UI
            )
            SkillResult.Success(successMsg)
        }.getOrElse {
            SkillResult.Unsupported("I can't do that on this phone.")
        }
    }
}
