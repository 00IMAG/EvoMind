# EvoMind Seed 2
Android 8+ ARM64, Java UI, Rust nearest-example model. Local lessons and explicit corrections. Short factual patterns in French, English and Moroccan Arabic can connect a person, city and country. Try “Lina habite à Rabat”, “Rabat se trouve au Maroc”, then “Où habite Lina ?”. This is a small case-based assistant. There are no pretrained language weights. Answers can be wrong. Memory stores up to 2000 prompts locally in plaintext. Chat history is temporary. Old lessons are normalized when possible.

The only app network request checks the public 00IMAG/EvoMind GitHub release on startup (one hour after the previous successful check) or via Update. No prompts are sent. Android confirms installation after browser download.

## Build
Use JDK 21, Android SDK platform 35 and build tools 35, Rust 1.85.0 with aarch64-linux-android. The GitHub Actions workflow contains the javac build and tests. For the alternative local ECJ script set SDK to a directory containing ecj.jar, android-35/android.jar and android-15/ (unpacked build tools 35). Export KEY as the absolute path of a private single-key keystore and PASS as its password. Run bash build.sh. Output is out/Seed.apk.

## Updates
The workflow builds pushes to main. Publishing requires private Actions secrets SEED_KEYSTORE_BASE64 and SEED_PASSWORD matching the original certificate. Keep signing material outside version control and restrict write access. No publication occurs without those secrets. Manual releases can use a build-N tag and an EvoMind.apk asset signed with the original certificate, where N is the Android version code. Keep version codes increasing. Changes to the repository alone never install software.
