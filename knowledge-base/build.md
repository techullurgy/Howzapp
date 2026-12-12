# Build: loading only part of the repository

The root Gradle build (`settings.gradle.kts`) holds every active module: about 95 frontend, backend and shared modules.
Loading all of them makes every IDE sync and configuration slower than it needs to be when you work on one area. A personal,
gitignored settings file chooses which modules are included. Without that file, everything is included (this is what CI
and fresh clones get).

## Module groups

`settings.gradle.kts` registers the modules in three maps (name → folder):

| Map | Contents | Included |
|---|---|---|
| `commonModules` | `howzapp-common` | always (in group modes) |
| `frontendModules` | `howzapp-frontend/*` and `howzapp-fake-server` | when `frontend` is on |
| `backendModules` | `howzapp-new-backend/*` | when `backend` is on |

A new module goes into the matching map (see "When adding a new module" in `CLAUDE.md`).

## The local settings file

Put **one** of these files in the repo root, next to `settings.gradle.kts`:

- `settings.local.properties`
- `settings.local.yaml`

Both are gitignored (`*.local.properties`, `*.local.yaml`), so your selection stays on your machine. If both exist, the
build fails. To start, copy the committed example:

```sh
cp settings.local.properties.example settings.local.properties
```

After you edit the file, run a **Gradle sync** in IntelliJ / Android Studio. On the command line, the next `./gradlew` run picks the
change up by itself: the file is a configuration-cache input.

## How the selection is made

The first rule that applies wins:

1. **Module list:** `modules` is present and not empty. Only those modules are included, **plus every module they depend
   on**. The dependencies are found by reading each module's `build.gradle.kts` for `project(":name")` and typesafe
   `projects.camelName` references (for when `TYPESAFE_PROJECT_ACCESSORS` is enabled), repeated until nothing new turns up.
   The `frontend` / `backend` flags are ignored in this mode.
2. **Group flags:** `howzapp-common` plus the enabled groups. A flag that isn't set counts as `true`. Each flag can be
   overridden with a Gradle property: `-Phowzapp.frontend=…` / `-Phowzapp.backend=…` (on the command line, or in
   `~/.gradle/gradle.properties`). The `-P` value wins over the file.
3. **Nothing set:** every module.

A partial build prints a line such as:

```
Howzapp settings: settings.local.properties modules -> 12 of 95 modules
Howzapp settings: flags (frontend) -> 64 of 95 modules
```

## Examples

### Work on one feature

```properties
# settings.local.properties
modules=chats-presentation-impl, androidApp
```

```yaml
# settings.local.yaml (the same selection)
modules:
  - chats-presentation-impl
  - androidApp
# or on one line: modules: [chats-presentation-impl, androidApp]
```

In `.properties`, separate names with commas and/or spaces. A trailing `\` continues the list on the next line.

### Frontend only / backend only

```properties
# frontend + howzapp-fake-server + howzapp-common
backend=false
```

```properties
# new backend + howzapp-common
frontend=false
```

`.properties` files have no end-of-line comments: put `#` comments on their own line.

### One run, no file

```sh
./gradlew -Phowzapp.backend=false compileKotlinJvm            # frontend only
./gradlew -Phowzapp.frontend=false :auth-service-app:bootRun  # backend only
./gradlew -Phowzapp.backend=true build                        # turn the backend back on despite backend=false in the file
```

### Everything again

Delete `settings.local.*` (and don't pass `-Phowzapp.*=false`).

## YAML subset

`settings.local.yaml` is read by a small parser in `settings.gradle.kts` (no YAML library is on the settings classpath).
It understands only:

- `frontend: true|false`, `backend: true|false`
- `modules:` followed by `- name` lines, or `modules: [a, b]`
- `#` comments and blank lines

Anything else fails with the file name, line number and the line itself.

## Errors

| Message | Cause |
|---|---|
| `Both settings.local.properties and settings.local.yaml exist: keep only one` | Delete one of the two files |
| `…: unknown modules: … (did you mean one of: …)` | A name in `modules` is not registered; module name = folder name |
| `… depends on :x, which is not registered in settings.gradle.kts` | A build script references a module missing from the maps |
| `Both frontend and backend are disabled: enable at least one` | Both flags are `false` (in the file or through `-P`) |
| `…: unknown keys …` / `settings.local.yaml:N: …` | Typo in a key, or YAML outside the supported subset |
| `Cannot locate tasks that match ':x:…' as project 'x' not found` | That module isn't loaded: add it to `modules`, turn its group on, or delete the file |

## Notes

- Tasks of modules that aren't loaded don't exist. `./gradlew build`, `compileKotlinJvm` and so on cover only the modules that are loaded.
- The module diagrams (`diagrams/`) always describe the full build, whatever your local selection is.
- CI (`.github/workflows/draft-release.yml`): the Android job builds everything (no local file); the desktop, iOS and server jobs write a `settings.local.properties` with just the module they need (`desktopApp`, `iosApp`, `howzapp-fake-server`) so they need no Android SDK.
