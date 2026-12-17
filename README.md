# Gold Journal – Android Trading Journal

Gold Journal is an Android application designed to help traders record, organize, and review their trading activity.

The application focuses on providing a simple interface for maintaining a trading journal and reviewing trading performance.

## Features

- Record and manage trading activities.
- Store trade information locally using Room Database.
- Organize trade records for easier review.
- Track trading performance and statistics.
- Android-native user interface.

## Technologies Used

- **Language:** Kotlin
- **UI Framework:** Jetpack Compose
- **Database:** Room Database
- **Build System:** Gradle
- **IDE:** Android Studio
- **Database Code Generation:** Kotlin Symbol Processing (KSP)

## Project Structure

```text
app/
├── schemas/
├── src/
│   ├── main/
│   │   ├── java/com/xauusd/darkjournal/
│   │   │   ├── AppDatabase.kt
│   │   │   ├── DAO.kt
│   │   │   ├── MainActivity.kt
│   │   │   └── TradeEntity.kt
│   │   ├── res/
│   │   └── AndroidManifest.xml
│   ├── androidTest/
│   └── test/
├── build.gradle.kts
└── README.md
```

## Getting Started

1. Clone this repository.
2. Open the project in Android Studio.
3. Allow Gradle to synchronize dependencies.
4. Run the application using an Android emulator or compatible Android device.

## Project Status

Version 1.0

## Author

Dalmas Kiranga