# 🎯 Design Decisions - Shorty URL Shortener

This document outlines the key architectural and implementation decisions made during the development of Shorty, including the rationale, trade-offs, and alternatives considered.

## 1. ShortId Encoding: Integer vs UUID

### Decision
Use a **32-bit Integer (Int)** as the primary identifier for shortened URLs, encoded to **6-character Base64Url strings** instead of UUID.

### Rationale

#### Problem with UUID
- **Format**: UUID v4 produces a 36-character string (with hyphens): `550e8400-e29b-41d4-a716-446655440000`
- **Base64 Encoded**: Even when encoded to Base64, a UUID becomes approximately **22-24 characters**
- **Not "Short"**: This defeats the purpose of a URL shortener - the shortened URL would still be very long
- **URL Overhead**: 22+ character identifiers make URLs harder to share, remember, and type

#### Benefits of 32-bit Integer
- **Compact**: 32-bit integer compresses to just **6 characters** in Base64Url encoding
- **True "Short" URLs**: `http://localhost:8080/s/AAAAAQ` is much more practical than `http://localhost:8080/s/550e8400e29b41d4a716446655440000`
- **Efficient Storage**: Only 4 bytes per record vs 16 bytes for UUID
- **Fast Operations**: Integer comparison and arithmetic are O(1) operations
- **Human Friendly**: Shorter URLs are easier to share via chat, email, and print

### Collision Detection Strategy

Since we're using a finite 32-bit space (4.3 billion possible values), collision detection is implemented:

```kotlin
private suspend fun <T> retry(
    times: Int,
    callback: suspend () -> T
): T {
    for (i in 1..times) {
        try {
            return callback()
        } catch (e: Exception) {
            if (i == times) {
                throw e
            }
            // Exponential backoff: 100ms, 200ms, 400ms, 800ms, 1600ms
            val delayTime = 100L * (1 shl (i - 1))
            kotlinx.coroutines.delay(delayTime)
        }
    }
    throw IllegalStateException("Unreachable code")
}
```

**How It Works:**
1. Generate random ShortId
2. Attempt to insert into database (unique constraint prevents duplicates)
3. If collision occurs (same ID exists), catch exception
4. Retry with exponential backoff up to 5 times
5. If all retries fail, throw exception to user

**Why This Approach:**
- Collisions are statistically rare until ~2 billion IDs are used (birthday paradox)
- Exponential backoff reduces database load during high-collision scenarios
- Simple and effective without complex distributed ID generation systems
- Sufficient for small to medium-scale deployments

### Comparison Table

| Aspect | 32-bit Integer | UUID |
|--------|---|---|
| **Raw Size** | 4 bytes | 16 bytes |
| **Base64Url Encoded** | 6 characters | 22-24 characters |
| **Collision Risk** | Managed with retry logic | Negligible (but overkill) |
| **Example URL** | `shorty.app/s/AAAAAQ` | `shorty.app/s/VRuEAOKbQdSnFkRlVEQAAA` |
| **Generation Speed** | Instant (random.nextInt()) | Slightly slower (UUID creation) |
| **Storage Efficiency** | ✅ Optimal | ❌ 4x larger |
| **Human Friendly** | ✅ Very short | ❌ Too long |
| **Use Case** | URL Shortener | Distributed systems, databases |

### When UUID Would Be Better
- Distributed systems with multiple generators (no single source of truth)
- Extremely high-volume services (>1B URLs per day)
- Systems requiring guaranteed global uniqueness across different deployments
- Long-term archival systems where collision handling is complex

---

## 2. Base64Url Encoding: URL-Safe Implementation

### Decision
Implement custom **URL-safe Base64 encoding/decoding** instead of relying solely on external libraries for consistency.

### Key Features

```kotlin
private const val base64UrlAlphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"

fun encodeShortIdToBase64(shortId: ShortId): String {
    val buffer = (shortId.toUInt().toLong() and 0xFFFFFFFFL) shl 4
    val chars = CharArray(6)
    for (i in 0..5) {
        val shift = (5 - i) * 6
        val index = ((buffer shr shift) and 0x3FL).toInt()
        chars[i] = base64UrlAlphabet[index]
    }
    return chars.concatToString()
}
```

### Why URL-Safe Alphabet
- **Standard Characters** (`-` and `_` instead of `+` and `/`): Safe in URLs without encoding
- **No Special Handling**: No need for URL encoding/decoding
- **Cleaner URLs**: `shorty.app/s/AAAAAw` instead of `shorty.app/s/AAAAA%2F` (with escaping)
- **Shareable**: Works correctly when copy-pasted from browsers

### Padding Handling
- **No Padding**: 6-character output doesn't require `=` padding characters
- **Flexible Decoding**: Accepts optional padding for compatibility
- **Consistent**: Always produces exactly 6 characters

---

## 3. Database Choice: SQLite vs PostgreSQL/MySQL

### Decision
Use **SQLite** for all environments (development, testing, production).

### Rationale

#### Development & Testing
- ✅ **Zero Configuration**: No setup needed, file-based or in-memory
- ✅ **Fast Tests**: In-memory database (`:memory:`) with shared cache
- ✅ **Isolation**: Each test uses independent database
- ✅ **No Dependencies**: No Docker containers or external services required

#### Small to Medium Deployments
- ✅ **Embedded**: No separate database server
- ✅ **Reliable**: ACID compliance and durability
- ✅ **Simple**: Single file for entire database
- ✅ **Low Overhead**: Minimal resource usage

#### Trade-offs
- ❌ **Single Writer**: Not optimal for very high concurrency
- ❌ **Limited Scale**: Not suitable for >1 million concurrent connections
- ❌ **No Built-in Replication**: Would need custom solution for HA

### Collision Handling in SQLite
The database enforces uniqueness via primary key constraint:

```kotlin
object ShortsTable: Table("shorts") {
    val id = integer("short_id")
    val url = text("url")
    
    override val primaryKey: PrimaryKey
        get() = PrimaryKey(id)
}
```

**Benefits:**
- Database-level enforcement (stronger than application-level)
- Atomic operations prevent race conditions
- Natural fit for retry logic in `ShortyImpl`

---

## 4. RPC Framework: kotlinx RPC over Ktor WebSocket

### Decision
Use **kotlinx RPC** for real-time client-server communication instead of REST or gRPC.

### Rationale

#### Why Not REST?
- ❌ Stateless: Loses connection context
- ❌ Polling Required: Frontend would need to poll for results
- ❌ No Type Safety: Loose typing at runtime

#### Why Not gRPC?
- ❌ Protobuf Learning Curve: Additional DSL to learn
- ❌ HTTP/2 Requirement: More complex deployment
- ❌ Less Kotlin-native: Not designed for Kotlin specifically

#### Why kotlinx RPC?
- ✅ **Type-Safe**: Compile-time interface checking
- ✅ **Bidirectional**: WebSocket-based, true real-time
- ✅ **Kotlin-Native**: Designed by JetBrains for Kotlin
- ✅ **Coroutine Integration**: Native suspend function support
- ✅ **Simple**: No intermediate serialization format needed
- ✅ **Single Interface**: Same interface for backend and frontend

### Architecture
```
Frontend (Kotlin/JS)
    ↓
WebSocket (ws://localhost:8080/api)
    ↓
Ktor Server with kotlinx RPC
    ↓
ShortyImpl (Business Logic)
    ↓
SQLite Database
```

---

## 5. Frontend Framework: React with Kotlin/JS

### Decision
Use **React 19** with **Kotlin/JS** instead of pure JavaScript or alternative frameworks.

### Rationale

#### Benefits
- ✅ **Type Safety**: Catch errors at compile-time
- ✅ **Code Sharing**: Common types between frontend and backend
- ✅ **Kotlin Integration**: Same language everywhere
- ✅ **Modern Ecosystem**: Full React ecosystem support
- ✅ **Kotlin Wrappers**: First-class React bindings

#### Component Architecture
Each UI element extracted into separate, reusable component:

| Component | Responsibility |
|-----------|---|
| `Logo.kt` | Display logo image |
| `ShortLinkForm.kt` | URL input and submission |
| `ShortLinkResult.kt` | Result display and copy |
| `ErrorMessage.kt` | Error handling display |

**Why Extraction?**
- **Reusability**: Components can be used in multiple views
- **Testability**: Each component has single responsibility
- **Maintainability**: Changes isolated to specific components
- **Clarity**: Clear data flow and props

#### State Management
Using **React Hooks** (useState) instead of Redux or Context:

```kotlin
val (urlInput, setUrlInput) = useState("")
val (shortenedUrl, setShortenedUrl) = useState<String?>(null)
val (isLoading, setIsLoading) = useState(false)
val (errorMessage, setErrorMessage) = useState<String?>(null)
```

**Why?**
- ✅ **Lightweight**: No additional dependencies
- ✅ **Sufficient**: Local state works for simple UI
- ✅ **Performance**: Direct state updates, no middleware
- **Trade-off**: Wouldn't scale to complex multi-view app

---

## 6. Testing Strategy: kotlin.test with Camel Case Naming

### Decision
Use **kotlin.test** with **camelCase function names** instead of other testing frameworks.

### Framework Choices Considered

| Framework | Pros | Cons |
|-----------|------|------|
| **kotlin.test** ✅ | Lightweight, built-in, simple | Less features than others |
| JUnit | Industry standard | More boilerplate |
| Kotest | Powerful, many specs | Overkill for this project |
| Spek | Beautiful syntax | Steeper learning curve |

### Test Organization

**Server Tests (17 cases):**
- CRUD operations: `shortenUrlShouldCreateNewShortId`
- Edge cases: `shortenUrlShouldHandleUrlsWithSpecialCharacters`
- Pagination: `getAllShortIdsShouldRespectStartIndexAndCount`
- Error handling: `resolveShortIdShouldReturnNullForNonExistentId`

**Common Tests (6 cases):**
- Encoding: `encodeShortIdShouldProduceUrlSafeAlphabetAndLength`
- Round-trip: `decodeShortIdShouldRoundTripValues`
- Validation: `decodeShortIdShouldRejectInvalidCharacters`

### Naming Convention: camelCase
```kotlin
@Test
fun shortenUrlShouldCreateNewShortId() { ... }

@Test
fun deleteShortIdShouldNotAffectOtherEntries() { ... }
```

**Why camelCase?**
- ✅ **Readable**: `shortenUrlShouldCreateNewShortId` clearly explains intent
- ✅ **Kotlin Convention**: Matches Kotlin standard library naming
- ✅ **Semantic**: Action-Condition-Expected format
- ✅ **Consistency**: Same style throughout codebase

### Database Isolation
```kotlin
@BeforeTest
fun setUp() {
    database = Database.connect(
        url = "jdbc:sqlite:file:test?mode=memory&cache=shared",
        driver = "org.sqlite.JDBC"
    )
    suspendTransaction(database) {
        SchemaUtils.create(ShortsTable)
    }
}
```

**Benefits:**
- **Shared Cache**: Schema persists across transactions within test
- **Isolation**: Each test starts fresh
- **Speed**: In-memory operations are fast
- **Cleanup**: No cleanup needed (memory released after test)

---

## 7. Multiplatform Architecture: Common Module

### Decision
Create **common module** with shared interfaces and utilities compiled to both JVM and JS.

### Module Structure

```
common/
├── ShortyApi.kt      → Shared RPC interface
├── ShortId.kt        → Shared types and encoding utilities
└── Tests             → Shared test utilities
```

**Compiled Targets:**
- **JVM**: Backend uses for type-safe interface
- **JS**: Frontend uses for type-safe RPC client

### Type Definitions
```kotlin
typealias ShortId = Int  // Shared type: 32-bit integer
```

**Benefits:**
- ✅ **Type Safety**: Compiler prevents type mismatches
- ✅ **Single Source**: No duplication between client and server
- ✅ **Evolution**: Changes propagate automatically
- ✅ **Documentation**: Interface is self-documenting

---

## 8. Retry Logic: Exponential Backoff for Collisions

### Decision
Implement **exponential backoff** strategy for handling ShortId collisions.

### Implementation

```kotlin
private suspend fun <T> retry(
    times: Int = 5,
    callback: suspend () -> T
): T {
    for (i in 1..times) {
        try {
            return callback()
        } catch (e: Exception) {
            if (i == times) throw e
            val delayTime = 100L * (1 shl (i - 1))  // 100, 200, 400, 800, 1600ms
            kotlinx.coroutines.delay(delayTime)
        }
    }
}
```

### Backoff Schedule
| Attempt | Delay | Cumulative |
|---------|-------|-----------|
| 1 | 100ms | 100ms |
| 2 | 200ms | 300ms |
| 3 | 400ms | 700ms |
| 4 | 800ms | 1500ms |
| 5 | 1600ms | 3100ms |

**Why Exponential?**
- ✅ **Reduces Thundering Herd**: Doesn't bombard database with retries
- ✅ **Handles Spikes**: Graceful degradation under high load
- ✅ **Fair**: Later requests get longer delays, earlier ones get faster responses
- ✅ **Proven**: Used in AWS, Google Cloud, and other distributed systems

### When Collisions Occur
- **Extremely Rare**: Only after ~2 billion IDs (birthday paradox)
- **Self-Healing**: Retry logic automatically resolves temporary collisions
- **User-Transparent**: Client sees either success or clear error message

---

## 9. Error Handling: Graceful Degradation

### Decision
Implement **try-catch-display** pattern for user-facing errors.

### Frontend Error Handling
```kotlin
try {
    val shortId = props.apiService.shortenUrl(url)
    shortenedUrl = "$host/s/$encoded"
} catch (e: Exception) {
    errorMessage = "Error: ${e.message ?: "Invalid URL or server error"}"
}
```

**Benefits:**
- ✅ **User-Friendly**: Clear error messages displayed in UI
- ✅ **Non-Blocking**: Errors don't crash the application
- ✅ **Recoverable**: User can retry with different input

### Validation Layers
1. **Frontend**: URL format validation (Ktor's Url class)
2. **Backend**: Database constraints (primary key uniqueness)
3. **Application**: Exception handling and retry logic

---

## 10. Styling: Emotion CSS over Tailwind

### Decision
Use **Emotion CSS** with inline styles instead of Tailwind CSS.

### Rationale

| Aspect | Emotion | Tailwind |
|--------|---------|----------|
| **Type Safety** | ✅ Compile-time safe | ❌ String-based classes |
| **Kotlin Integration** | ✅ Native support | ❌ External dependency |
| **Bundle Size** | ✅ Only used styles | ⚠️ Full framework |
| **Learning Curve** | ✅ CSS knowledge enough | ⚠️ Custom utilities |
| **Flexibility** | ✅ Full CSS access | ⚠️ Limited by design system |

### Styling Approach
```kotlin
css {
    display = Display.flex
    flexDirection = FlexDirection.column
    backgroundColor = Color("#F5F7FA")
    hover {
        backgroundColor = Color("#2563EB")
    }
}
```

**Benefits:**
- Compile-time error checking
- No CSS class name conflicts
- Direct integration with Kotlin code
- Responsive styling through conditions

---

## Summary

### Key Design Principles
1. **Simplicity Over Complexity**: Use simple, proven solutions
2. **Type Safety**: Leverage Kotlin's type system everywhere
3. **Performance**: Optimize for common use cases
4. **Testability**: Design for easy testing and verification
5. **Maintainability**: Clear code structure and documentation

### Trade-offs Made
| Decision | Trade-off |
|----------|-----------|
| Integer ShortId | Limited to 4.3B IDs before complexity increases |
| SQLite | Not optimal for >1M concurrent connections |
| kotlin.test | Less features than enterprise frameworks |
| Local State (React) | Wouldn't scale to complex multi-screen apps |
| 32-bit Integer | Requires collision detection logic |

### Future Improvements
If requirements change:
- **Scale to Millions**: Migrate to PostgreSQL with distributed ID generation
- **Complex UI**: Implement Redux/Context for state management
- **Enterprise Testing**: Switch to Kotest for more sophisticated test scenarios
- **Distributed**: Move to UUID-based system with eventual consistency

---

## References

- [Base64 URL-Safe Encoding (RFC 4648)](https://tools.ietf.org/html/rfc4648#section-5)
- [Kotlin Multiplatform Documentation](https://kotlinlang.org/docs/multiplatform.html)
- [kotlinx RPC Documentation](https://github.com/Kotlin/kotlinx-rpc)
- [Exposed ORM Guide](https://exposed.jetbrains.org/)
- [React Hooks Documentation](https://react.dev/reference/react/hooks)
- [SQLite Documentation](https://www.sqlite.org/docs.html)

