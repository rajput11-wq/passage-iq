# close read


A clean, mobile-friendly Android reading comprehension practice app built with Kotlin, Jetpack Compose, and Material 3.

Paste any passage, choose a difficulty (**Easy / Class 9**, **Medium**, or **Hard / Competitive Exam**) and question count (**5–10**), and generate balanced multiple-choice questions using **your own Gemini API key**.

## Features
- **Bring Your Own API Key (BYOK)**: No keys are bundled in the repo or APK. Each user enters their own free Gemini API key inside the app.
- **Difficulty Levels**:
  - *Easy*: Class 9 level, simple English, direct answers.
  - *Medium*: Balanced comprehension with inference and plausible distractors.
  - *Hard*: Competitive exam level with nuanced, closely matched options.
- **Mobile-Friendly Passage Highlighter**: Select text with native touch handles to highlight in **yellow**, **green**, or **pink**. Tap any highlight to remove it (with Undo).
- **Hidden Answers & Evidence Quotes**: Answers stay hidden until you tap **Check answers**, revealing your score, skill breakdown, short explanations, and exact supporting quotes with one-tap **Show in passage** jumps.
- **Try Again & New Passage**: Retry the same passage cleanly or start fresh anytime.

## Getting Started (Free)
1. Get a free Gemini API key from [Google AI Studio](https://aistudio.google.com/apikey).
2. Open this project in Android Studio and run it on your device or emulator.
3. Inside CloseRead, tap **Add API key** (top-right corner of the home screen), paste your key, and tap **Save**.

## Privacy
- Your Gemini API key is stored only in private on-device storage (`MODE_PRIVATE`, excluded from Android cloud backups and device transfers).
- Requests go directly from your device to Google's Gemini API (`generativelanguage.googleapis.com`) using the `x-goog-api-key` header.

## License
This project is licensed under the [MIT License](LICENSE).

