package com.example.karen.ui.skills

import androidx.lifecycle.ViewModel
import com.example.karen.domain.skill.Skill

data class SkillInfo(
    val name: String,
    val description: String,
    val examples: List<String>,
    val isActive: Boolean
)

class SkillsViewModel(
    skills: List<Skill>
) : ViewModel() {
    val registeredSkills: List<SkillInfo> = skills.map {
        SkillInfo(
            name = it.name,
            description = it.description,
            examples = it.examples,
            isActive = true
        )
    }

    val plannedSkills: List<SkillInfo> = listOf(
        SkillInfo("Open Apps", "Launch installed apps by fuzzy name", listOf("Open Spotify"), false),
        SkillInfo("Phone Calls", "Look up contacts and confirm before calling", listOf("Call Mom"), false),
        SkillInfo("Alarms & Timers", "Set alarms and countdown timers", listOf("Set a timer for 10 minutes"), false),
        SkillInfo("Media & Volume", "Play, pause, skip, and adjust volume", listOf("Pause music"), false),
        SkillInfo("Flashlight & Settings", "Toggle torch and open system panels", listOf("Turn on flashlight"), false),
        SkillInfo("Memory (FTS5)", "Remember facts and recall them later", listOf("Remember that my bike lock is 4821"), false),
        SkillInfo("Web Research", "Offline-first fallback with explicit Online indicator", listOf("Search Wikipedia for Ada Lovelace"), false)
    )
}
