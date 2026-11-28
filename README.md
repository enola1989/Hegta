 Hegta

**Centralized Multi-Company Management Platform**

**One Platform. Multiple Companies. Unified Control.**

Hegta is a native Android application designed to serve as a centralized management and control platform for multiple independent companies.

Inspired by the historical significance of **Hegmataneh (Ecbatana)**, one of the ancient centers of political and administrative power in Iran, Hegta brings multiple companies, projects, employees, tasks, documents, and operational activities together within a unified management environment.

The platform enables users to oversee and coordinate their companies independently while maintaining complete separation of company data.

Hegta is designed primarily for Android tablets, offering a professional interface optimized for landscape and portrait orientations, with support for touchscreen and S Pen interactions.

---

 🎯 Vision

To provide a unified command center for managing multiple companies, enabling users to monitor operations, coordinate resources, organize projects, and maintain control over their business activities from a single application.

Hegta is built around three fundamental principles:

- **Centralization:** Manage multiple companies through one application.
- **Independence:** Maintain isolated data and operational environments for each company.
- **Control:** Monitor projects, employees, tasks, schedules, and documents in one place.

 ✨ Core Features

 1. Multi-Company Management

- Create and manage multiple companies.
- Select and switch between companies.
- Maintain independent company data.
- Configure company-specific settings and information.
- Provide a dedicated management environment for each company.

 2. Dashboard & Centralized Control

- Company-specific management dashboards.
- Overview of active projects and tasks.
- Monitoring of project progress.
- Overview of employee responsibilities.
- Tracking upcoming deadlines and scheduled activities.
- Quick access to important company information.

 3. Project Management

- Create and organize projects.
- Define project phases.
- Create tasks within project phases.
- Assign tasks to responsible employees.
- Track task status and progress.
- Manage project deadlines.
- Store project-related notes and documents.

 4. Employee Management

- Create and maintain employee profiles.
- Store employee information and related files.
- Maintain employee work history.
- Assign employees to projects and tasks.
- Track responsibilities and work assignments.

 5. Document & File Management

- Attach documents and files to companies.
- Manage project and task attachments.
- Store employee-related documents.
- Organize files by category and association.
- Keep physical files outside the main database.
- Support local file access and management.

 6. Calendar & Scheduling

- Manage company work calendars.
- Organize project schedules.
- Track deadlines and important dates.
- Schedule tasks and activities.
- Maintain visibility into upcoming work.

 7. Notes & S Pen Support

- Create handwritten notes using Samsung S Pen.
- Support note-taking within relevant management sections.
- Associate notes with projects, tasks, and other records.
- Provide an optimized writing experience on Android tablets.

 8. Backup & Data Protection

- Automatic backup capabilities.
- Encrypted backup archives.
- Restore company information from backup files.
- Support data transfer between devices.
- Protect company data through appropriate storage and security mechanisms.

---

 🛠 Technology Stack

| Component | Technology |
|---|---|
| Platform | Native Android |
| Language | Kotlin |
| UI Framework | Jetpack Compose |
| Design System | Material Design 3 |
| Architecture | Clean Architecture |
| Database | Room |
| Local Data | SQLite |
| Asynchronous Processing | Kotlin Coroutines & Flow |
| Dependency Injection | Hilt |
| Navigation | Navigation Compose |
| Preferences | DataStore |
| File Management | Android Storage APIs |
| Security | Android Keystore |
| Backup Encryption | Authenticated Encryption |
| Input Support | Touchscreen & S Pen |

---

 🏗 Architecture

Hegta follows a modular architecture designed to support maintainability, scalability, testability, and future development.

 Main Architectural Layers

**Presentation Layer**
- Jetpack Compose screens.
- ViewModels.
- UI state management.
- Navigation and user interactions.

**Domain Layer**
- Business entities.
- Use cases.
- Business rules.
- Repository interfaces.

**Data Layer**
- Repository implementations.
- Room database.
- Local data sources.
- File management.
- Backup and restoration.

**Core Layer**
- Common utilities.
- Design system.
- Security components.
- Database infrastructure.
- Shared functionality.

 Suggested Project Structure

```text
Hegta/
│
├── app/
│
├── core/
│   ├── common/
│   ├── designsystem/
│   ├── database/
│   ├── datastore/
│   ├── security/
│   ├── backup/
│   └── files/
│
├── domain/
│
├── data/
│
├── feature/
│   ├── company/
│   ├── dashboard/
│   ├── projects/
│   ├── phases/
│   ├── tasks/
│   ├── employees/
│   ├── documents/
│   ├── calendar/
│   └── notes/
│
├── gradle/
│
├── docs/
│
├── README.md
├── build.gradle.kts
├── settings.gradle.kts
└── gradle.properties
```

---

 🔐 Data Management & Security

Hegta follows an offline-first approach, prioritizing local data ownership and availability without requiring a permanent internet connection.

Key principles:

- Independent data management for each company.
- Clear separation of company-related records.
- Local database storage.
- External file storage to prevent unnecessary database growth.
- Encrypted backup archives.
- Reliable backup restoration.
- Secure handling of sensitive local information.

Company data isolation is a fundamental architectural requirement and must be enforced at the data-access and business-logic levels.

---

 📱 Platform & UI Requirements

| Requirement | Specification |
|---|---|
| Primary Platform | Android |
| Minimum Android Version | Android 7.0 (API 24) |
| Primary Device | Android Tablets |
| UI Framework | Jetpack Compose |
| Landscape Mode | Professional tablet interface |
| Portrait Mode | Adaptive interface |
| Input | Touchscreen |
| Stylus | Samsung S Pen |
| Operation | Offline-first |

The interface should prioritize productivity, information density, clear navigation, and efficient access to management functions.

---

 🗺 Development Roadmap

 Phase 1 – Foundation
- [ ] Project initialization.
- [ ] Modular architecture setup.
- [ ] Design system implementation.
- [ ] Database infrastructure.
- [ ] Navigation framework.

 Phase 2 – Company Management
- [ ] Company creation and editing.
- [ ] Company selection screen.
- [ ] Company data isolation.
- [ ] Company-specific settings.

 Phase 3 – Central Dashboard
- [ ] Management dashboard.
- [ ] Operational overview.
- [ ] Project and task summaries.
- [ ] Employee activity overview.

 Phase 4 – Project & Task Management
- [ ] Project management.
- [ ] Project phases.
- [ ] Task management.
- [ ] Employee responsibility assignment.
- [ ] Progress tracking.

 Phase 5 – Employee Management
- [ ] Employee profiles.
- [ ] Employee documents.
- [ ] Work history.
- [ ] Assignment management.

 Phase 6 – Documents & Calendar
- [ ] File management.
- [ ] Document organization.
- [ ] Work calendar.
- [ ] Scheduling and deadlines.

 Phase 7 – Notes & Stylus Support
- [ ] Digital notes.
- [ ] Handwriting support.
- [ ] S Pen integration.
- [ ] Notes association with projects and tasks.

 Phase 8 – Backup & Security
- [ ] Automatic backups.
- [ ] Backup encryption.
- [ ] Data restoration.
- [ ] Device-to-device data transfer.
- [ ] Security validation.

 Phase 9 – Quality & Release
- [ ] Unit testing.
- [ ] Integration testing.
- [ ] UI testing.
- [ ] Tablet optimization.
- [ ] Performance testing.
- [ ] Release preparation.

---

 🧪 Testing Strategy

Testing should cover:

- Company data isolation.
- Database integrity.
- Project and task workflows.
- Employee assignment management.
- File storage and retrieval.
- Backup and restoration.
- Encryption and data protection.
- Landscape and portrait layouts.
- Touchscreen and S Pen interactions.
- Offline functionality.

---

 📦 Installation & Development

The project is developed using Kotlin and Jetpack Compose.

Required development tools:

- Android Studio.
- Android SDK.
- Kotlin.
- Gradle.
- JDK.
- Android Emulator or physical Android device.

Clone the repository:

```bash
git clone https://github.com/enola1989/hegta.git
```

Open the project in Android Studio, allow Gradle synchronization to complete, and run the application on a supported Android device or emulator.

---

 📄 License

License: To be determined.

---

 🏛 Brand Identity

**Hegta (هگتا)**

Inspired by Hegmataneh, the ancient Iranian center of political and administrative power.

Hegta represents centralization, coordination, organization, and control.

**One Platform. Multiple Companies. Unified Control.**

*From a single center, manage everything.*
