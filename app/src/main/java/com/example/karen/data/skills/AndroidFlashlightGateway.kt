package com.example.karen.data.skills

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import com.example.karen.domain.skill.SkillResult
import com.example.karen.domain.skills.FlashlightGateway

class AndroidFlashlightGateway(private val context: Context) : FlashlightGateway {

    override fun setFlashlight(enabled: Boolean): SkillResult {
        return runCatching {
            val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val torchCameraId = cameraManager.cameraIdList.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return SkillResult.Unsupported("I can't do that on this phone.")

            cameraManager.setTorchMode(torchCameraId, enabled)
            SkillResult.Success(if (enabled) "Flashlight turned on." else "Flashlight turned off.")
        }.getOrElse {
            SkillResult.Unsupported("I can't do that on this phone.")
        }
    }
}
