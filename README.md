# Audio Upsizer - Open Source

An open-source Android app that converts low-resolution audio to high-resolution audio using AI-powered enhancement.

## Features
- Convert low-res MP3/WAV files to high-res audio
- AI-powered audio enhancement using neural networks
- Playback of enhanced audio files
- Batch processing support
- Free and open source (MIT License)

## Technical Stack
- **Language**: Kotlin
- **Minimum SDK**: 21 (Android 5.0)
- **Audio Processing**: TensorFlow Lite, OpenSL ES
- **UI Framework**: Jetpack Compose
- **Architecture**: MVVM with Repository pattern

## Open Source Components Used

### Audio Enhancement
1. **RNNoise** - Real-time noise suppression (BSD-3-Clause)
   - GitHub: https://github.com/xiph/rnnoise
   - Used for audio cleanup and enhancement

2. **TensorFlow Lite Audio Models**
   - Speech enhancement models from TensorFlow Hub
   - Permissive Apache 2.0 license

3. **FFmpeg** (via mobile-ffmpeg)
   - MIT License
   - Audio decoding/encoding

### Android Libraries
- AndroidX libraries (Apache 2.0)
- Jetpack Compose (Apache 2.0)
- ExoPlayer (Apache 2.0)

## Building the App

### Prerequisites
- Android Studio Hedgehog or newer
- Android SDK 21+
- JDK 17+

### Setup
1. Clone the repository
2. Open in Android Studio
3. Sync Gradle dependencies
4. Build and run on device

## Project Structure
```
app/src/
├── main/
│   ├── java/com/example/audioupsizer/
│   │   ├── ui/           # Compose UI components
│   │   ├── viewmodel/    # ViewModels
│   │   ├── data/         # Data layer
│   │   ├── domain/       # Domain models and use cases
│   │   └── di/           # Dependency injection
│   ├── assets/           # Model files
│   └── res/              # Resources
└── test/                 # Unit tests
```

## License
MIT License - Free for personal and commercial use

## Contributing
Contributions are welcome! Please read the contributing guidelines before submitting a pull request.