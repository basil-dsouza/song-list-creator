# Architecture

This document describes the architectural principles and structure used in this project, based on Domain-Driven Design (DDD) and Hexagonal Architecture (Ports and Adapters).

## Principles

Our architecture is divided into three main layers: **Domain**, **Application**, and **Infrastructure**.

### 1. Domain Layer
The Domain layer is the core of the application. It contains:
- **Entities & Value Objects:** The critical domain-specific logic and models (e.g., `Song`, `SetList`).
- **Domain Services:** Logic that doesn't naturally fit into an entity (e.g., `Transposer`).
- **Repository Interfaces:** The interfaces for data access (e.g., `SongRepository`). By keeping these interfaces in the domain, we ensure that the domain layer has **no dependencies** on the outside world.

### 2. Application Layer
The Application layer contains the use cases of the system. It connects to the domain to perform specific business operations. 
- **Use Case Breakdown:** Each distinct business operation gets its own dedicated class.
- **Package Structure:** Use cases are grouped by domain and operation (e.g., `application.song.create.SongCreator`).
- **Domain Natural Naming:** We prefer natural, action-oriented names (e.g., `SongUpdater`, `SetListProvider`, `SetListSongAdder`) rather than generic suffixes like `UseCase` or `Service`.

### 3. Infrastructure Layer
The Infrastructure layer contains the specific implementations required to connect the business logic to actual infrastructure.
- **Adapters:** This includes REST controllers, database implementations (JPA, SQL), external API clients, and file system logic.
- **Separation:** While the `core` modules define the domain and application logic, the implementations of the infrastructure (e.g., Spring Web Controllers, Spring Data Repositories) often reside here or in a separate deployment module (e.g., `appengine`).

## Example Structure

```
src/main/java/com/yourproject/core
├── domain
│   └── song
│       ├── Song.java                 (Entity)
│       └── SongRepository.java       (Repository Interface)
├── application
│   └── song
│       ├── create
│       │   └── SongCreator.java      (Use Case)
│       └── get
│           └── SongProvider.java     (Use Case)
└── infrastructure
    └── (REST Controllers, JPA Repositories, Config)
```
