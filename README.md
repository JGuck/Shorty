![Shorty Logo](frontend/src/jsMain/resources/shorty_logo.png)

# ⚡ Shorty - URL Shortener

A modern, full-stack URL shortener application built with Kotlin. Features a beautiful React-based frontend and a robust Kotlin/JVM backend with real-time communication via Ktor and kotlinx RPC.

## 🚀 Features

- **URL Shortening**: Quickly convert long URLs into short, shareable links
- **Base64 URL-Safe Encoding**: Efficient 6-character shortened URLs using Base64Url encoding
- **Real-time API**: WebSocket-based communication between frontend and backend using kotlinx RPC
- **Beautiful UI**: Modern, responsive React interface with smooth animations
- **Database Persistence**: SQLite database for storing URL mappings
- **Comprehensive Testing**: Full test coverage with kotlin.test for both backend and common modules
- **Cross-Platform**: Kotlin Multiplatform project (JVM backend, JS frontend, Common shared API)

## 📋 Project Structure

```
Shorty/
├── common/                 # Shared Kotlin code
│   ├── src/commonMain     # Shared API definitions
│   │   ├── ShortId.kt     # Base64 encoding/decoding utilities
│   │   └── ShortyApi.kt   # RPC interface definition
│   └── src/commonTest     # Shared tests
│
├── server/                # Kotlin/JVM Backend
│   ├── src/main/kotlin
│   │   ├── Application.kt # Server entry point
│   │   ├── de/shorty/service/
│   │   │   ├── ShortyImpl.kt      # Core service implementation
│   │   │   └── model/ShortsTable.kt  # Database table definition
│   │   └── de/shorty/api/
│   └── src/test/kotlin
│       └── ShortyImplTest.kt      # 17 comprehensive test cases
│
├── frontend/              # Kotlin/JS Frontend
│   ├── src/jsMain/kotlin
│   │   ├── App.kt         # Main application component
│   │   ├── Main.kt        # Entry point
│   │   ├── RPC.kt         # RPC client initialization
│   │   └── components/
│   │       ├── Logo.kt           # Logo component
│   │       ├── ShortLinkForm.kt  # URL input form
│   │       ├── ShortLinkResult.kt # Result display
│   │       └── ErrorMessage.kt   # Error handling
│   └── src/jsMain/resources
│       └── shorty_logo.png       # Application logo
│
└── build.gradle.kts       # Root build configuration
```

## 🛠️ Technology Stack

### Frontend
- **Kotlin/JS**: Kotlin compiled to JavaScript
- **React 19**: Modern UI framework
- **Emotion CSS**: Styled components solution
- **Ktor Client**: HTTP/WebSocket communication
- **kotlinx RPC**: Type-safe RPC over WebSocket

### Backend
- **Kotlin/JVM**: Backend server logic
- **Ktor Server**: HTTP server and WebSocket support
- **Exposed**: SQL framework for database operations
- **SQLite**: Embedded SQL database
- **kotlinx RPC**: Type-safe RPC support
- **kotlinx Coroutines**: Async/await support

### Testing
- **kotlin.test**: Lightweight testing framework
- **JUnit Platform**: Test runner

## 📦 API Reference

### ShortyApi Interface

```kotlin
@Rpc
interface ShortyApi {
    suspend fun shortenUrl(url: Url): ShortId
    suspend fun resolveShortId(shortId: ShortId): Url?
    suspend fun getAllShortIds(startIndex: Long = 0, count: Int = 100): List<Pair<ShortId, Url>>
    suspend fun deleteShortId(shortId: ShortId): Boolean
}
```

### URL Format

Shortened URLs follow the pattern:
```
http://localhost:8080/s/{base64EncodedId}
```

Where `{base64EncodedId}` is a URL-safe Base64 encoded 32-bit integer (6 characters).

### Helper Functions

- `encodeShortIdToBase64(shortId: ShortId): String` - Encode a ShortId to Base64Url
- `decodeShortIdFromBase64(encoded: String): ShortId` - Decode Base64Url to ShortId

## 🔍 Static Analysis (Detekt)

This project uses Detekt for Kotlin static analysis. Configuration lives in `config/detekt/detekt.yml`.

Run Detekt:
```bash
./gradlew detekt
```

Run Detekt for a specific module:
```bash
./gradlew server:detekt
./gradlew common:detekt
./gradlew frontend:detekt
```

Reports are generated in `build/reports/detekt/`.

## 🧪 Testing

### Running Tests

**Common Module Tests:**
```bash
./gradlew common:jvmTest
```

**Server Module Tests:**
```bash
./gradlew server:test
```

### Test Coverage

- **16 Server Tests**: CRUD operations, edge cases, special characters, pagination
- **6 Common Tests**: Base64 encoding/decoding, round-trip validation, error handling
- **100% Pass Rate**: All tests use kotlin.test annotations with camelCase naming

## 🚀 Getting Started

### Prerequisites
- Java 11+
- Gradle 7.0+
- Node.js (for frontend assets)

### Running Frontend (Development Mode)

The frontend runs on port 3000 with hot-reload support:

```bash
./gradlew frontend:jsBrowserDevelopmentRun
```

Then open `http://localhost:3000` in your browser. API requests are routed to `http://localhost:8080`.

### Running Server

**Option 1: Run server only (without frontend)**

Simply run the `main` function in `server/src/main/kotlin/Application.kt` from your IDE.

**Option 2: Run server with latest frontend**

This command compiles the production frontend and bundles it with the server:

```bash
./gradlew server:runApp
```

Note: This is slower due to production webpack compilation, but uses the latest frontend code.

The server will start on `http://localhost:8080`.

## 💡 How It Works

1. **User enters a long URL** in the frontend input field
2. **Frontend calls** `shortenUrl()` via RPC WebSocket
3. **Backend generates** a random ShortId and stores the mapping
4. **Frontend receives** the ShortId and encodes it to Base64Url
5. **Shortened URL is displayed**: `http://localhost:8080/s/{encodedId}`
6. **User can copy** the shortened URL to clipboard
7. **Anyone can access** the short link and be redirected to the original URL

## 🖼️ Application Flow

1. **Enter URL**

![Enter URL](screenshots/EnterUrl.png)

2. **Shortened Result**

![Shortened Result](screenshots/UrlResult.png)

## 📝 Multiplatform Architecture

### Common Module (`de.shorty.api`)
- Defines the `ShortyApi` RPC interface
- Contains `ShortId` type (32-bit Int)
- Provides Base64Url encoding/decoding utilities
- Compiled to both JVM and JS targets

### Server Module (`de.shorty.service`)
- Implements `ShortyApi` interface
- Manages SQLite database with Exposed
- Handles concurrent requests with coroutines
- Provides REST/RPC endpoints

### Frontend Module (React + Kotlin/JS)
- Displays beautiful UI with Emotion styling
- Manages local state with React hooks
- Communicates with backend via RPC
- Lazy loads and displays results

## 🔒 Security Considerations

- **Base64Url Encoding**: Uses URL-safe alphabet (`-` and `_` instead of `+` and `/`)
- **Input Validation**: All URLs are validated before storing
- **Database Isolation**: Each test uses an isolated in-memory database
- **Error Handling**: Graceful error messages for invalid inputs

## 📊 Performance

- **Encoding/Decoding**: O(1) time complexity for Base64Url operations
- **Database**: SQLite with optimized queries and indexing
- **API Response**: Sub-100ms for typical URL shortening
- **Frontend**: Production webpack bundle ~1MB (minified)

## 🤝 Contributing

This project demonstrates best practices for:
- Kotlin Multiplatform development
- Type-safe RPC communication
- React/Kotlin/JS integration
- Comprehensive testing with camelCase naming
- Component-based UI architecture

## 📄 License

Copyright 2023-2024 Jochen Guck, Use of this source code is governed by the Apache 2.0 license.

## 📚 Documentation

- **[DESIGN_DECISIONS.md](DESIGN_DECISIONS.md)** - Comprehensive design decisions document explaining:
  - Why 32-bit Integer with collision detection instead of UUID (22 chars vs 6 chars)
  - Base64Url encoding strategy
  - Database choice (SQLite)
  - RPC framework selection (kotlinx RPC)
  - Component architecture
  - Testing strategy
  - Multiplatform module design
  - Error handling approach
  - And more architectural insights

## 🎯 Future Enhancements

- Github actions (Automated tests, Dependabot)
- Docker image generation (automated)
- Integration Tests (User Stories)
- Analytics dashboard for URL statistics
- URL expiration/TTL support
- QR code generation
- User authentication and URL management

