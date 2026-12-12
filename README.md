# ROSEVA FITNESS — Android Studio source (v1.2)

Dark black/red home-workout app with weekly schedule, vegetarian meal planner, progress log, Hindi voice prompts, exercise-specific illustrative motion cues, and an experimental on-device camera pose guide.

## Changes in v1.2
- Camera check now receives the selected exercise and uses separate approximate landmark/angle heuristics for Squat/Lunge, Push-up, Biceps Curl, and Shoulder Press. Plank checks the shoulder-hip-ankle line but does not count reps.
- Camera screen has front/back camera switching, a live landmark skeleton overlay, and a rough repetition counter for supported movements.
- The camera does not provide a universal correct/incorrect verdict. It can miss errors, miscount reps, or give false cues due to camera angle, body occlusion, lighting, clothing, or pose-estimation error. It is a prototype, not a validated coaching/medical system.
- Exercise page has a stylized CSS 3D mannequin preview with selectable movement styles. This is **not** a photorealistic full-human 3D rig, motion-captured animation, or anatomically validated simulation. A licensed rigged 3D human model (GLB/GLTF) and an animation pipeline are still needed for that level of fidelity.
- Hindi voice uses Android Text-to-Speech. Hindi voice availability depends on installed phone language data.
- Camera frames are processed on-device; the app contains no upload or recording feature.

## Build
1. Install Android Studio and Android SDK 35.
2. Open the `ROSEVA_FITNESS` folder in Android Studio.
3. Allow Gradle sync and dependency downloads (internet is required for the first build).
4. Build > Build Bundle(s) / APK(s) > Build APK(s).
5. Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`.

This ZIP is Android Studio source, **not a prebuilt APK**. The project has no Gradle wrapper included; use Android Studio's installed Gradle tooling or add a wrapper from Android Studio before command-line builds. This environment did not have Android SDK/Gradle, so compilation and on-device testing have not been performed.

## Camera setup and safety
- Grant camera permission when prompted. Keep the full body visible and use a side view for Squat, Push-up, Curl, and Plank. Use good lighting and avoid loose clothing that hides joints.
- Camera estimates are approximate; they are not proof that an exercise is safe or correct. Stop if there is pain, dizziness, or discomfort. Teen users should train with suitable adult supervision and avoid maximal/heavy lifts.
