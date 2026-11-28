# Architectural & Engineering Decisions

## Phase 1
1. **DI Framework: Koin (`4.2.2`) instead of Hilt**
   - *Reason*: Pure Kotlin DSL with zero annotation processing (`kapt`/`ksp`), avoiding build-tool friction with AGP `9.5.3` and Kotlin `2.2.10`, while keeping startup lightweight for a 4 GB RAM target.
2. **ABI Filter: `arm64-v8a` only**
   - *Reason*: Keeps APK size small and matches modern ARM64 Android phones (verified test device `CPH2889` is `arm64-v8a`).
3. **Dark Theme Default**
   - *Reason*: Material 3 dark palette (`KarenDarkColorScheme`) is applied unconditionally per UI specification, with an explicit `Offline` / `Online` pill in the top app bar.
4. **Backup Disabled (`android:allowBackup="false"`)**
   - *Reason*: Hard privacy rule — all user data stays on the device and is not backed up to cloud storage.
5. **Phase 1 Persistence: In-Memory**
   - *Reason*: Phase 1 focuses on project setup, dependencies, UI shell, permissions screen, and text chat with a stub reply. Room/SQLite FTS5 persistence will be introduced in Phase 6.
