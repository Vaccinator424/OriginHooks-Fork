# Feature preview media guide (OriginHooks Fork)

The preview dialog loads media from APK assets, fully offline:

```
app/src/main/assets/previews/<featureId>/
```

**No manual media is required:** every feature has an automatic illustrative preview
animation drawn by the app (`AutoFeaturePreview.kt`). Adding real screenshots/GIF/WebP/video
into the folder below automatically overrides the generated preview for that feature.

`<featureId>` is the feature id from `app/src/main/java/com/originhooks/app/model/FeatureRegistry.kt`
(for example `gamecube_unlock`, `crt_screen_off`, `clean_package_installer`, `hide_dev_mode_notif`).

## Supported formats in the app

| File | Behaviour |
| --- | --- |
| `1.webp`, `1.png`, `1.jpg`, `2.webp`, ... | Static screenshot, or **animated WebP that autoplays and loops forever** |
| `1.gif`, `2.gif`, ... | **Animated GIF that autoplays and loops forever** |
| `preview.mp4`, `preview.webm` | Muted, looping short video |

- Images are decoded with Android `ImageDecoder` + `AnimatedImageDrawable` (no extra libraries, works on Android 10+).
- If both images and a video are present, the dialog shows **Screenshot / Video** tabs.
- If only a video is present, the dialog opens on the video tab automatically.
- Recommended: one primary preview (`1.webp`) or a video (`preview.mp4`) per feature.

## Quick recording

Use the phone's built-in screen recorder, or via ADB:

```powershell
# 4–6 second recording (stop early with Ctrl+C if needed)
adb shell screenrecord --size 720x1600 --bit-rate 4M --time-limit 5 /sdcard/oh_preview.mp4
adb pull /sdcard/oh_preview.mp4 .\oh_preview.mp4
```

If the device is connected over Wi-Fi ADB, prefix commands with `-s <ip>:5555`.

## Making a small high-quality loop

### Recommended: animated WebP (smaller than GIF, full colour)

Install ffmpeg once (e.g. `winget install Gyan.FFmpeg`), then:

```powershell
ffmpeg -y -ss 0.5 -t 4 -i .\oh_preview.mp4 `
  -vf "fps=20,scale=480:-1:flags=lanczos" `
  -c:v libwebp_anim -lossless 0 -q:v 65 -compression_level 6 -loop 0 `
  1.webp
```

If your ffmpeg build does not have `libwebp_anim`, use `-c:v libwebp -loop 0` instead.

### Animated GIF (if GIF is preferred)

```powershell
ffmpeg -y -ss 0.5 -t 4 -i .\oh_preview.mp4 `
  -vf "fps=15,scale=480:-1:flags=lanczos,split[a][b];[a]palettegen=max_colors=128:stats_mode=diff[p];[b][p]paletteuse=dither=bayer:bayer_scale=3" `
  -loop 0 1.gif
```

### Short muted MP4 (best quality, shown in Video tab)

```powershell
ffmpeg -y -ss 0.5 -t 5 -i .\oh_preview.mp4 `
  -vf "fps=30,scale=720:-2" -an `
  -c:v libx264 -crf 26 -preset slow -movflags +faststart `
  preview.mp4
```

## Quality and size tips

- Crop/record only the relevant screen area; keep the clip 3–6 seconds.
- Make the loop seamless: start and end on the same screen state.
- Target sizes: **100–300 KB** per GIF/WebP, **300–800 KB** per video.
- Prefer animated WebP over GIF for gradients and small text (GIF is limited to 256 colours).
- Avoid personal data (notifications, phone numbers, account names) in previews.
- A 1080p full-screen recording is too large for the APK — always scale to ~480 px wide for images/GIFs and ~720 px wide for video.
- Put the file into `assets/previews/<featureId>/`, rebuild the APK, and the Preview button in the feature info dialog will show it.
