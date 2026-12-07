# LANShare

A Java desktop application with two parts: a **role-based classroom system** (accounts, classrooms, live sessions, assignments, feedback and shared materials) and a **peer-to-peer LAN file-sharing tool** that finds nearby computers and sends files directly, with the receiver approving every file.

Built with Java, Swing, MongoDB, TCP and UDP sockets, and multithreading, as a coursework project at NIIT.

> Screenshots: add images to a `docs/` folder and link them here, for example `![Dashboard](docs/dashboard.png)`.

## Features

| Role | What they can do |
|---|---|
| **Administrator** | Create users and choose their role, edit names and usernames, reset passwords, activate or deactivate accounts, see user statistics. |
| **Instructor** | Create classrooms and share an 8-character join code, see and remove students, start live sessions with a 6-character code, create, edit, publish and close assignments, download submissions and write feedback, upload and manage materials. |
| **Student** | Join a classroom with a code, join a live session, view assignments, submit a file and read feedback, browse and download materials. |
| **Anyone signed in** | Open the LAN file-sharing window to discover nearby devices and send or receive files. |

## Tech stack

- **Language:** Java 26 (set in `pom.xml`), built with Maven
- **Interface:** Swing with [FlatLaf](https://www.formdev.com/flatlaf/) and the Inter font
- **Database:** MongoDB (Java sync driver)
- **Messages:** JSON through Jackson
- **Networking:** TCP for requests and file transfer, UDP broadcast for device discovery

## How it works

```
 Swing client  --TCP 5003, length-prefixed JSON-->  ClassroomServer
                                                     |  one thread per client
                                                     v
                                  ClientHandler (login, per-connection identity)
                                                     v
                                  RequestDispatcher (route + role check)
                                                     v
                                  Services (business rules, permissions)
                                                     v
                                  Repositories --> MongoDB + file storage folder

 LAN tool (no server needed):
   UDP 5002  device discovery by broadcast
   TCP 5001  file transfer, receiver approves each file
```

Each message is a 4-byte length followed by a JSON `NetworkMessage` (`requestId`, `type`, `payload`, `successful`, `message`). Every feature follows the same path: screen, client service, TCP, dispatcher, service, repository, MongoDB.

## Project structure

| Package | Contents |
|---|---|
| `com.lanshare` | `Main` (starts the client) and `ServerMain` (starts the server) |
| `com.lanshare.database` | `MongoDBConnection`, `DatabaseInitializer` (indexes) |
| `com.lanshare.models` | `User`, `Classroom`, `Assignment`, `Submission`, `ClassroomMaterial` and related enums |
| `com.lanshare.repositories` | One repository per MongoDB collection |
| `com.lanshare.services` | Server business rules, plus the client-side request services |
| `com.lanshare.network` | Message types, codec, server, handlers, dispatcher and the LAN discovery and transfer classes |
| `com.lanshare.ui` | All Swing screens, dialogs and the LAN file-sharing window |

## Getting started

### Prerequisites

- JDK 26 and Maven
- MongoDB running locally on `localhost:27017` (or elsewhere, see Configuration)

### Run from your IDE

1. Start MongoDB.
2. Run `com.lanshare.ServerMain`. On the very first run, if no users exist, the server console asks you to create the first administrator (full name, username, password of at least 8 characters).
3. Run `com.lanshare.Main` to open the client, and sign in.

### Run from a JAR

```
mvn clean package
java -cp target/LANShare-1.0-SNAPSHOT.jar com.lanshare.ServerMain
java -cp target/LANShare-1.0-SNAPSHOT.jar com.lanshare.Main
```

This needs a bundled (shaded) JAR, so make sure the Maven Shade plugin is configured in `pom.xml`.

### Build Windows executables

`build-exe.bat` builds the project and uses `jpackage` to create `dist/LANShare` (client) and `dist/LANShare-Server` (server, with a console window). It needs Maven and a JDK that includes `jpackage`. The executables bundle their own Java runtime.

## Configuration

| Environment variable | Default | Purpose |
|---|---|---|
| `LANSHARE_MONGODB_URI` | `mongodb://localhost:27017` | MongoDB connection string |
| `LANSHARE_STORAGE_DIR` | `lanshare-data` (in the server's working folder) | Where uploaded submissions and materials are stored |

The database name is `lanshare_classroom`. Start the server from the same folder each time, or set `LANSHARE_STORAGE_DIR`, because stored file paths are checked against the current storage folder.

## Using more than one computer

- One computer runs the server and MongoDB. Other computers only need the client.
- On the login screen, open **Server settings** and enter the server's IP address and port `5003`. `localhost` works only on the server machine.
- Allow TCP 5003 on the server's firewall. For LAN file sharing, allow UDP 5002 and TCP 5001 on every computer.
- LAN file sharing needs one LAN window per computer, because it binds fixed ports. It works without the classroom server.

## Ports

| Port | Used for |
|---|---|
| TCP 5003 | Classroom server |
| TCP 5001 | LAN file receiver |
| UDP 5002 | LAN device discovery |

## Security notes

- Passwords are hashed with PBKDF2-HMAC-SHA256 (600,000 iterations, random 16-byte salt) and never sent back to clients.
- Login errors do not reveal whether a username exists.
- Access is checked on the server: the dispatcher checks the role, and each service checks ownership or membership. The account is re-checked on every request, so deactivation takes effect immediately.
- Uploaded files are stored under random names, display names are sanitised, and every read checks that the real path is inside the storage folder.
- LAN transfers require the receiver's approval, reject unsafe names, limit size to 1 GB, and never overwrite an existing file.

## Known limitations

- Traffic is plain TCP with **no TLS**, so passwords and files are not encrypted in transit.
- Files sent through the server are Base64-encoded inside JSON and held in memory, so uploads are capped at 20 MB.
- Joining a live session validates the code but does not yet record attendance.
- Submissions after the deadline are refused, not accepted and marked late.
- No login attempt limiting, and no automated tests yet.

## Roadmap

- TLS for client-server connections
- Attendance records for live sessions
- Streaming uploads instead of Base64
- Accepting late submissions and marking them
- Automated tests for the service layer

## Author

Chukwudumebi Nwosu, NIIT MMS Programme.
