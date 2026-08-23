# BluetoothMessenger

<p align="center">
  <img src="screenshots/splash_screen.png" width="220" alt="BluetoothMessenger">
</p>

<p align="center">
  <b>A Peer-to-Peer Offline Messaging Application built using Bluetooth RFCOMM and Jetpack Compose.</b><br>
  Communicate securely without requiring an internet connection or mobile network.
</p>

---

# 📖 Overview

**BluetoothMessenger** is a modern Android application that enables secure peer-to-peer communication over Bluetooth. Unlike conventional messaging applications, it does not depend on cloud servers, Wi-Fi, or mobile data. Devices communicate directly using Bluetooth RFCOMM sockets, making it suitable for environments with limited or no network connectivity.

The application demonstrates practical implementation of Bluetooth communication, real-time messaging, secure device pairing, file transfer, Kotlin Coroutines, Flow, MVVM architecture, and Jetpack Compose UI.

---

# ✨ Features

- 📡 Peer-to-peer Bluetooth communication
- 💬 Real-time text messaging
- 📁 File sharing between connected devices
- 🔒 Secure connection using Bluetooth RFCOMM sockets
- 👥 User authentication (Login & Registration)
- 📱 Modern UI built completely with Jetpack Compose
- ⚡ Real-time state management using Kotlin Flow
- 🏗 MVVM + Clean Architecture
- 🎯 Material Design 3 UI
- 📂 Local chat history
- 🔄 Automatic device discovery
- 📶 Offline communication (No Internet Required)

---

# 🛠 Tech Stack

| Category | Technology |
|-----------|------------|
| Language | Kotlin |
| UI | Jetpack Compose |
| Architecture | MVVM + Clean Architecture |
| Navigation | Navigation Compose |
| Concurrency | Kotlin Coroutines |
| Reactive Programming | Kotlin Flow |
| Bluetooth | Android Bluetooth RFCOMM API |
| Dependency Injection | Manual DI |
| Image Loading | Coil |
| Serialization | Kotlinx Serialization |
| Build Tool | Gradle |

---

# 🧐 Why BluetoothMessenger?

Traditional messaging applications require continuous internet connectivity and centralized servers.

BluetoothMessenger solves this problem by allowing devices to communicate directly.

### Advantages

- ✅ Works completely offline
- ✅ No internet dependency
- ✅ No cloud storage
- ✅ Private communication
- ✅ Low latency
- ✅ No subscription costs
- ✅ Suitable for emergency communication
- ✅ Useful for educational institutions
- ✅ Ideal for nearby device communication

Example use cases:

- College campuses
- Disaster recovery
- Military communication
- Hiking trips
- Flights
- Remote areas
- Conferences
- Local multiplayer events

---

# 🗺 Application Workflow

```text
Splash Screen
      │
      ▼
Login Screen ────────────┐
      │                  │
      ▼                  ▼
Registration        Chat List
(New User)              │
                         ▼
                Available Devices
                         │
                         ▼
               Establish Connection
                         │
                         ▼
                    Chat Room
                         │
         ┌───────────────┼───────────────┐
         ▼               ▼               ▼
     Profile         Settings         About
```

---

# 📸 Screenshots

<div align="center">

<table>

<tr>

<td align="center">
<b>Splash Screen</b><br>
<img src="screenshots/splash_screen.png" width="220"/>
</td>

<td align="center">
<b>Login Screen</b><br>
<img src="screenshots/login_screen.png" width="220"/>
</td>

<td align="center">
<b>Registration</b><br>
<img src="screenshots/signup_screen.png" width="220"/>
</td>

</tr>

<tr>

<td align="center">
<b>Chat List</b><br>
<img src="screenshots/chatlist_screen.png" width="220"/>
</td>

<td align="center">
<b>Available Devices</b><br>
<img src="screenshots/available_devices.png" width="220"/>
</td>

<td align="center">
<b>Connection</b><br>
<img src="screenshots/establish_connection_screen.png" width="220"/>
</td>

</tr>

<tr>

<td align="center">
<b>Chat Room</b><br>
<img src="screenshots/chatroom_screen.png" width="220"/>
</td>

<td align="center">
<b>Profile</b><br>
<img src="screenshots/profile_screen.png" width="220"/>
</td>

<td align="center">
<b>Settings</b><br>
<img src="screenshots/settings_screen.png" width="220"/>
</td>

</tr>

<tr>

<td align="center" colspan="3">
<b>About Screen</b><br>
<img src="screenshots/about_screen.png" width="220"/>
</td>

</tr>

</table>

</div>

---

# ⚙ Application Working

## 1. Application Initialization

When the application starts, it checks whether Bluetooth hardware is available and enabled.

Depending on the Android version, the required permissions are requested.

### Android 12+

- BLUETOOTH_SCAN
- BLUETOOTH_CONNECT
- BLUETOOTH_ADVERTISE

### Android 11 and below

- ACCESS_FINE_LOCATION

The application only proceeds after all required permissions have been granted.

---

## 2. User Authentication

The application begins with a login screen.

New users can register themselves.

After successful authentication, the user enters the Chat List screen where all previous conversations and Bluetooth operations are available.

---

## 3. Bluetooth Device Discovery

When the user presses **Find Devices**, the application performs two operations simultaneously.

### Bonded Devices

Previously paired devices are loaded instantly using

```kotlin
bluetoothAdapter.bondedDevices
```

### Nearby Devices

The application starts Bluetooth discovery using

```kotlin
bluetoothAdapter.startDiscovery()
```

A BroadcastReceiver continuously listens for nearby Bluetooth devices and updates the UI in real time.

<p align="center">
<img src="screenshots/available_devices.png" width="350"/>
</p>

---

## 4. Bluetooth Connection Establishment

BluetoothMessenger uses Bluetooth RFCOMM sockets for communication.

### Server Device

Creates a BluetoothServerSocket using

```kotlin
listenUsingRfcommWithServiceRecord()
```

### Client Device

Creates a BluetoothSocket using

```kotlin
createRfcommSocketToServiceRecord()
```

Both devices communicate using a common UUID.

After connection,

- User ID
- Username

are exchanged as JSON packets.

The receiver displays a pairing dialog.

Only after both users accept the request does the application establish the connection.

<p align="center">
<img src="screenshots/establish_connection_screen.png" width="350"/>
</p>

---

## 5. Real-Time Messaging

Once connected,

a dedicated coroutine continuously listens for incoming messages.

Communication uses

- InputStream
- OutputStream

Each message is serialized into JSON.

The receiver continuously executes

```kotlin
bufferedReader().readLine()
```

allowing messages to appear instantly without blocking the UI thread.

<p align="center">
<img src="screenshots/chatroom_screen.png" width="350"/>
</p>

---

## 6. File Sharing

Large files cannot be transmitted directly through Bluetooth RFCOMM.

BluetoothMessenger solves this by implementing custom chunking.

### Step 1

Read file in chunks

```
8192 Bytes
```

### Step 2

Each chunk is wrapped inside a ChatMessage object.

### Step 3

Chunks are transmitted sequentially.

### Step 4

Receiver reconstructs the file.

### Step 5

Once the last chunk is received, the reconstructed file is stored in local storage.

Supported files include

- Images
- PDFs
- Documents
- Audio
- Videos
- ZIP files

---

# 🏗 Project Architecture

The project follows **MVVM + Clean Architecture**.

```text
Presentation Layer
│
├── UI
├── ViewModels
├── Navigation
│
▼

Domain Layer
│
├── Models
├── Repository Interfaces
├── Business Logic
│
▼

Data Layer
│
├── Bluetooth Controller
├── Bluetooth Services
├── Data Sources
├── File Transfer
└── Repository Implementation
```

---

# 📂 Project Structure

```text
app
│
├── data
│   ├── bluetooth
│   ├── repository
│   └── datasource
│
├── domain
│   ├── model
│   ├── repository
│   └── controller
│
├── presentation
│   ├── chat
│   ├── login
│   ├── registration
│   ├── profile
│   ├── settings
│   └── about
│
├── navigation
│
├── ui
│
└── MainActivity.kt
```

---

# 🚀 Getting Started

## Clone Repository

```bash
git clone https://github.com/yourusername/BluetoothMessenger.git
```

---

## Open Project

Open the project using **Android Studio Ladybug or newer**.

---

## Build Project

```bash
./gradlew build
```

or

```
Build → Make Project
```

---

## Run Application

Deploy the application on **two physical Android devices**.

> Bluetooth communication is **not supported** on Android Emulators.

---

# 📋 Requirements

- Android Studio Ladybug or newer
- Android SDK 34+
- Android Device with Bluetooth
- Kotlin 2.x
- Gradle 8+

---

# 🔮 Future Enhancements

- End-to-End Encryption
- Group Messaging
- Voice Messages
- Video Sharing
- Nearby Wi-Fi Support
- Dark Mode Improvements
- Chat Backup
- QR Code Pairing
- Message Reactions
- Read Receipts

---

# 🤝 Contributing

Contributions are welcome.

1. Fork the repository.

2. Create a new feature branch.

```bash
git checkout -b feature/new-feature
```

3. Commit your changes.

```bash
git commit -m "Added new feature"
```

4. Push to GitHub.

```bash
git push origin feature/new-feature
```

5. Create a Pull Request.

---

# 📄 License

This project is intended for educational and learning purposes.

---

# 👨‍💻 Author

**Pranav Yadav**

Android Developer | Kotlin | Jetpack Compose | Clean Architecture | Bluetooth Communication

---

<p align="center">
⭐ If you found this project helpful, consider giving it a star on GitHub!
</p>