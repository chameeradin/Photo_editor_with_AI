# Wave Photo

**Studio & AI Photo Editor for Android**  
**Powered by Waves IT** • **Developer: Chameera Dinesh**

Wave Photo is a native Kotlin and Jetpack Compose photo editing application engineered for both beginners and advanced creators. It pairs a fast, non-destructive local editing pipeline optimized for 2–4 GB RAM Android devices with Gemini-powered AI photo editing through Firebase AI Logic.

---

## Brand & Design System

- **Application Name:** Wave Photo
- **Package / Application ID:** `com.aistudio.wavephoto.kxmzqp`
- **Brand Palette:**
  - Primary: Deep Ocean Blue (`#123B5D`)
  - Secondary: Ocean Teal (`#00A6A6`)
  - Accent: Wave Cyan (`#38C9E7`)
  - Light Theme: Background `#F5F8FC`, Surface `#FFFFFF`, Text `#172B3A`
  - Dark Theme: Background `#101820`, Surface `#1B2732`
- **Typography:** Locally bundled Google Fonts (`Outfit`, `Plus Jakarta Sans`, `JetBrains Mono`, `Playfair Display`, `Pacifico`, `Oswald`) in `app/src/main/res/font/`.
- **Adaptive UI:** Supports Light, Dark, and System Default themes, edge-to-edge rendering (`enableEdgeToEdge()`), and responsive layouts (`NavigationBar` on phones, `NavigationRail` on tablets/foldables).

---

## Key Features

### 1. Photo Import & CameraX Studio
- **Zero-Permission Media Selection:** Uses the native Android Photo Picker (`PickVisualMedia`) and system Storage Access Framework (`OpenDocument`) for browsing folders/albums (JPEG, JPG, PNG, WEBP, and standard `image/*` formats).
- **CameraX Capture:** Live viewfinder (`PreviewView` + `ImageCapture`) with front/rear camera switching, Flash (`Auto`, `On`, `Off`), self-timer (`Off`, `3s`, `5s`, `10s`) with countdown, 3×3 rule-of-thirds grid overlay, mirror selfie toggle, capture preview, gallery save, and direct handoff to the Editor or AI Studio.

### 2. Non-Destructive Editing Workspace
- **Workspace Controls:** Undo/Redo stack, Hold/Split Before & After comparison, pinch-to-zoom, pan, and fit-to-screen reset.
- **19 Tonal & Color Adjustments:** Brightness, Contrast, Saturation, Exposure, Temperature, Tint, Highlights, Shadows, Whites, Blacks, Sharpness, Clarity, Vibrance, Fade, Vignette, Grain, Blur, Hue, and Gamma—each with numerical readouts and per-slider/global reset.
- **20 Built-in Photo Filters** (with cached thumbnail previews and intensity slider):
  1. Original  
  2. Natural  
  3. Vivid  
  4. Warm  
  5. Cool  
  6. Vintage  
  7. Retro  
  8. Cinematic  
  9. Portrait  
  10. Beauty  
  11. Soft Glow  
  12. Golden Hour  
  13. Black & White  
  14. Classic Mono  
  15. Dramatic  
  16. Matte  
  17. Fade  
  18. Film  
  19. Summer  
  20. Night  
- **Crop & Transformation:** Free, `1:1`, `4:3`, `3:4`, `16:9`, `9:16`, Instagram Post (`4:5`), and Instagram Story (`9:16`) presets, interactive drag handles, ±90° rotation, horizontal/vertical flip, straighten (-45° to +45°), horizontal/vertical perspective tilt (`Matrix.setPolyToPoly`), and custom dimension resize.
- **Creative Overlays & Retouching:**
  - **Retouch:** Skin smoothing, portrait enhancement, teeth whitening, plus tap-on-photo Blemish Heal, Red-Eye Fix, Whiten, and Brighten spot tools.
  - **Background & Effects:** Selective radial focus blur / background blur, double exposure blending, edge-aware background color replacement, and 7 border/frame styles (Classic, Matte, Ocean Gradient, Polaroid, Film Strip, Rounded Card).
  - **Draw, Text, Stickers, Shapes & Watermark:** Pen/Marker/Neon/Highlighter brushes, custom text with 6 bundled fonts & alignment/badge options, emoji stickers, 7 vector shapes, and configurable watermarks.

### 3. AI Photo Editor (Firebase AI Logic)
- **Model:** Powered by Google Gemini (`gemini-nano-banana-2.1`) via `Firebase.ai` (`ResponseModality.IMAGE`) and protected by Firebase App Check (no client-side API keys).
- **13 AI Tools:** AI Enhance, AI Background Removal, AI Background Replacement, AI Object Removal, AI Object Addition, AI Image Restoration, AI Portrait Enhancement, AI Lighting Correction, AI Colour Correction, AI Photo Expansion, AI Style Transformation, AI Old Photo Restoration, and AI Image Upscaling.
- **Text-to-Photo Prompting:** Free-form prompt box plus 12 built-in prompt examples, interactive Before/After split slider, cooperative Cancel during generation, Accept (with option to save or continue editing in the full workspace), Retry, and transparent error reporting.
- **Offline Resilience:** If the AI service is unavailable or rate-limited, all local editing, camera, collage, and export features continue operating normally.

### 4. Collage Maker, Projects & Export
- **Collage Maker:** 6 grid layouts (`2 Split`, `2 Stack`, `3 Feature`, `4 Grid`, `4 Strip`, `6 Grid`), 4 aspect ratios (`1:1`, `4:5`, `9:16`, `16:9`), adjustable spacing, corner radius, background swatches, gallery save, and direct handoff into the full editor.
- **Export Options:** JPG/JPEG, PNG, and WEBP formats; Low/Medium/High/Maximum quality presets plus fine slider; Original, 4K (when supported by source), 2K, 1080p, 720p, and Custom dimensions; estimated file size; custom filename; Save to Gallery (`MediaStore`), Save As (`CreateDocument`), Share Sheet (`FileProvider`), and Copy Image to Clipboard.
- **Projects & History:** Room database storing Saved projects, non-destructive Drafts, and Export history with reopen, rename, and confirmation-guarded delete.
- **Settings:** Theme switcher, export defaults, camera defaults, AI privacy confirmation & resolution toggle, low-RAM mode toggle, real cache/project storage breakdown, cache cleaner, Privacy Policy, Terms & Conditions, About, Share, Rate, and Contact Developer (`chameeragamage2020@gmail.com`).

---

## Architecture & Project Structure

```text
app/src/main/java/com/example/
├── MainActivity.kt                  # Edge-to-edge host, App Check wiring, Navigation Compose
├── ai/
│   ├── AppCheckHelper.kt            # Debug & reCAPTCHA Enterprise App Check setup
│   └── AiPhotoRepository.kt         # Gemini image-editing repository (13 tools + prompts)
├── data/
│   ├── ProjectRepository.kt         # Media persistence, thumbnails & Room coordination
│   ├── db/                          # WaveDatabase, WaveDao, ProjectEntity, ExportRecordEntity
│   └── prefs/                       # UserPreferencesRepository (Jetpack DataStore)
├── imaging/
│   ├── MemoryManager.kt             # RAM profiling (2/3/4 GB+) & cache utilities
│   ├── ImageDecoder.kt              # EXIF-aware inSampleSize decoding
│   ├── ColorFilterEngine.kt         # 20 filters, 19 adjustments, LUT, blur, retouch, overlays
│   ├── PhotoExporter.kt             # Gallery, SAF, FileProvider share & clipboard export
│   └── CollageRenderer.kt           # Multi-slot collage bitmap compositor
├── model/
│   └── EditState.kt                 # Non-destructive edit state & JSON serialization
├── viewmodel/
│   ├── MainViewModel.kt             # App preferences, storage stats & project list state
│   ├── EditorViewModel.kt           # Preview rendering pipeline, Undo/Redo, export & AI inline
│   └── AiStudioViewModel.kt         # Dedicated AI Photo Editor workflow state
└── ui/
    ├── components/WaveComponents.kt # WaveLogoMark, BeforeAfterComparisonView, source picker
    ├── screens/                     # Home, Camera, Editor, ToolPanels, ExportSheet, AI, Collage, Projects, Settings
    └── theme/                       # Color.kt, Type.kt, Theme.kt
```

---

## Low-RAM & Performance Design

`MemoryManager` inspects `ActivityManager.isLowRamDevice` and `totalMem` to adapt processing dimensions automatically:
- **≤ 2.4 GB RAM / Low-RAM devices:** Caps live preview at `840px` (`960px` with optimization off) and AI uploads at `1024px`.
- **2.5 – 3.8 GB RAM:** Caps live preview at `1080px` and AI uploads at `1280px`.
- **> 3.8 GB RAM:** Caps live preview at `1280px` and AI uploads at `1536px`.
- **OOM & Thermal Safety:** Uses `inJustDecodeBounds` + power-of-2 `inSampleSize`, EXIF orientation normalization, downscaled separable box blur, single-pass 256-entry tonal LUTs, lazy filter thumbnail generation, explicit `Bitmap.recycle()` on superseded intermediates, and cancellable `Dispatchers.Default` rendering jobs.

---

## Permissions & Privacy

- `INTERNET` & `ACCESS_NETWORK_STATE`: Required for Firebase AI Logic requests.
- `CAMERA`: Requested at runtime only when opening the Camera screen.
- `WRITE_EXTERNAL_STORAGE` (`maxSdkVersion="28"`): Only for saving exported photos to MediaStore on Android 7.0–9.0; Android 10+ uses scoped `MediaStore` (`RELATIVE_PATH`).
- **No broad media read permissions** (`READ_MEDIA_IMAGES` / `READ_EXTERNAL_STORAGE` are not requested); photo importing uses Android Photo Picker and Storage Access Framework.
- Photos are never uploaded automatically—images are sent to Gemini via HTTPS only when the user taps **Generate** in the AI Photo Editor.

---

## Setup, Testing & Build Instructions

### Prerequisites
- Android Studio (with JDK 11+ and Android SDK 36)
- `minSdk`: 24 • `targetSdk`: 36 • `compileSdk`: 36
- Firebase configuration (`app/google-services.json` and `app/src/main/res/values/firebase_applet_config.xml` containing `recaptcha_site_key`).
- **Important for AI Editing:** Image-generating Gemini models (`gemini-nano-banana-2.1`) require the Firebase project to be on the **Blaze pay-as-you-go** billing plan.

### Build Debug APK
```bash
./gradlew assembleDebug
```

### Run Unit & Robolectric Tests
```bash
./gradlew :app:testDebugUnitTest
```

### Build Release APK / App Bundle (AAB)
Provide your release signing credentials via environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) and run:
```bash
./gradlew bundleRelease
./gradlew assembleRelease
```
