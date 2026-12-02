# Howzapp – notes for development

## Build tool: Kotlin Toolchain (formerly Amper)

This project is developed with **JetBrains Kotlin Toolchain** (the declarative YAML build tool previously called Amper; renamed in 0.11, June 2026). Treat the YAML configuration as the source of truth.

- `project.yaml` (repo root) lists the active modules. Comment/uncomment entries there to enable or disable modules.
- Each module is configured by its own `module.yaml` (`product:`, `apply:`, `settings:`, `dependencies:`, `dependencies@<platform>:`).
- Shared configuration lives in `ktc-templates/*.module-template.yaml` and is applied with `apply: - //ktc-templates/<name>.module-template.yaml`:
  - `base` – Kotlin version (2.4.21), JDK from `JAVA_HOME`. Every module should apply it (`ktc-templates/add-base-template.sh` adds it to all modules via `yq`).
  - `common`, `cmp` (Compose Multiplatform + resources), `koin`, `mokkery`, `compose-uitest`.
- Library versions come from the root `libs.versions.toml`, referenced as `$libs.<alias>`; Compose deps as `$compose.<name>`.
- Internal module dependencies are relative paths, e.g. `- ../shared`, `- ../root/root-di`.
- Use the `kotlin` CLI (Kotlin Toolchain) or IntelliJ IDEA 2026.1.2+ with the Kotlin Toolchain plugin to build, run and test.

### When adding a new module
1. Create the folder with `src/` (and `test/` if needed) and a `module.yaml` – Kotlin Toolchain layout, not `src/commonMain/kotlin`.
2. Apply `//ktc-templates/base.module-template.yaml` plus any other templates it needs.
3. Register the module path in `project.yaml`.

### Legacy Gradle files
Gradle files (`settings.gradle.kts`, `build.gradle.kts`, `gradlew`, `howzapp-frontend/build-logic`, `gradle/*.versions.toml`, `gradle-wrapper-setup.sh`, `howzapp-frontend/module.sh`) are left over from before the migration. Don't use them as the reference for module setup, and don't add new modules to the Gradle settings unless asked.

### Current state
- Active in `project.yaml`: `howzapp-common` and the `howzapp-frontend` modules.
- `howzapp-backend` modules already have `module.yaml` files (`product: jvm/app`) but are commented out in `project.yaml` – migration pending.

## Knowledge base (keep it current)

Per-feature documentation lives in `knowledge-base/frontend/feature-<name>.md` (layers: ui / domain / data, API design,
external dependencies, tests). Existing: `feature-conversation.md`, `feature-status.md`.

- **Whenever you work on a feature, update its knowledge-base file in the same change if anything it describes changes**
  (modules, use cases/tasks/observers, DB entities, API routes/DTOs, websocket events, dependencies, tests, behaviour rules).
- Keep the matching `todo-<feature>.md` (open work) consistent with it.
- A new feature gets a new `knowledge-base/frontend/feature-<name>.md` following the same structure.
