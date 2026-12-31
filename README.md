# EvoMind 4 · Gemma 4 E2B
Android ARM64. Install the signed APK over EvoMind Seed 2. Tap Installer Gemma 4, then Télécharger. Keep the app open on Wi-Fi with 3.5 GB free. The pinned 2,481,831,936-byte model downloads from [Hugging Face](https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm) to app-private storage and is verified against its SHA-256 before activation. Tap the progress bar to pause and resume. Model weights are separate from the APK. Clearing Android app data removes the model and lessons.

## Local processing
Java handles explicit personal facts and short relation chains. Rust retrieves corrected examples using hashed character and word features. Unmatched prompts go to Gemma on CPU via LiteRT-LM 0.21.0, with a 2048-token context, a 320-token output limit, selected profile facts and a shortened previous exchange. Generation can be slow or fail under memory pressure. Corrections update saved examples, not weights. Tap Gemma to disable inference or clear the previous exchange. Lessons are stored locally in plaintext. The network is used for GitHub release checks and the model download. Chat text stays on device.

## Building
See .github/workflows/android.yml for pinned build tools. Run deps.sh inside an empty dependency directory. With LIBS pointing to it and ECJ, R8, ANDROID_JAR, TOOLS set to absolute paths as in CI, run bash build.sh with private KEY and PASS environment variables. Use a clean output directory after dependency changes. Do not commit signing material. The CI signing stage requires private SEED_KEYSTORE_BASE64 and SEED_PASSWORD secrets. Manual releases use build-N and an EvoMind.apk asset signed with the original key, with N equal to the Android version code.

## Focus and A/B
Normal uses the existing profile and previous turn. Focus filters that context using word overlap and follow-up cues. The current user message is preserved. The model weights and output budget are unchanged. The choice is saved. A/B bypasses saved-answer shortcuts and runs both prompts against Gemma without updating history. It alternates which mode runs first. Response length, cache state and temperature can affect timing. Compare quality as well as speed. Memory is a post-response PSS snapshot, not a peak. Temperature is the battery reading. Token rates come from LiteRT-LM when available.

Labo is a separate offline WebAssembly example on digits. It selects among 512 hidden units. Its results do not predict Gemma performance. The standalone lab asset includes the classifier weights, attribution and compiled Rust engine.
