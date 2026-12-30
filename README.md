<a href="https://fluxzero.io"><img src="https://raw.githubusercontent.com/fluxzero-io/.github/main/assets/brand/2026-09/repository-header.svg" alt="Fluxzero — The cloud for the AI era" width="1280"></a>

# Fluxzero CLI

Command-line tools for creating, developing, and deploying [Fluxzero](https://fluxzero.io) applications.

## Installation

### Option 1: Package Managers (Recommended)

**macOS or Linux with Homebrew:**
```bash
brew install fluxzero-io/tap/fluxzero
```

**Windows with WinGet:**
```powershell
winget install --source winget --exact --id Fluxzero.FluxzeroCLI
```

Package-manager installations receive normal `brew upgrade` and `winget upgrade` support.

### Option 2: Automated Installation

**Unix/Linux/macOS:**
```bash
curl -sSL https://github.com/fluxzero-io/fluxzero-cli/releases/latest/download/install.sh | sh
```

**Windows PowerShell:**
```powershell
iwr -useb https://github.com/fluxzero-io/fluxzero-cli/releases/latest/download/install.ps1 | iex
```

The installer will:
- 🎯 **Auto-detect** your platform and architecture
- 📦 **Download the native package** (no Java required; the Windows package includes its Visual C++ runtime)
- ⚡ **Install to `~/.fluxzero/bin/fz`** 
- 🔗 **Add to PATH** (optional - you'll be prompted)
- ✅ **Verify installation** with test commands

### Option 3: Manual Native Download

Download the native package or executable for your platform from the [releases page](https://github.com/fluxzero-io/fluxzero-cli/releases):

- **Linux x86_64**: `flux-linux-amd64`
- **macOS Intel**: `flux-macos-amd64`
- **macOS Apple Silicon**: `flux-macos-arm64`
- **Windows x64**: `flux-windows-amd64.zip` (extract all files into one directory)

The raw Windows `.exe` release asset is retained for compatibility and tooling. On a clean Windows installation, use
WinGet, `install.ps1`, or the complete ZIP so the required runtime libraries are installed as well.

```bash
# Example for macOS Apple Silicon
curl -L -o fz https://github.com/fluxzero-io/fluxzero-cli/releases/latest/download/flux-macos-arm64
chmod +x fz
sudo mv fz /usr/local/bin/fz
```

**Benefits of native downloads:**
- ⚡ **5x faster startup** (~0.27s vs ~1.36s for JAR)
- 📦 **No Java installation required**
- 🚀 **Instant execution** (no JVM warm-up time)
- 🌍 **Cross-platform** (Linux, macOS, Windows)

### Option 4: Manual JAR Installation (Legacy)

1. Download the latest `fluxzero-cli.jar` from the [releases page](https://github.com/fluxzero-io/fluxzero-cli/releases)
2. Run it with Java: `java -jar fluxzero-cli.jar`

## Uninstallation

To remove FluxZero CLI from your system:

**Unix/Linux/macOS:**
```bash
curl -sSL https://github.com/fluxzero-io/fluxzero-cli/releases/latest/download/uninstall.sh | sh
```

**Windows PowerShell:**
```powershell
iwr -useb https://github.com/fluxzero-io/fluxzero-cli/releases/latest/download/uninstall.ps1 | iex
```

The uninstaller will:
- 🔍 **Detect installations** (both current `.fluxzero` and legacy `.flux` directories)
- 📋 **Show what will be removed** with confirmation prompts
- 🗑️ **Clean removal** of binaries, directories, and PATH entries
- ✨ **Complete cleanup** leaves no traces

Add `--force` (Unix) or `-Force` (Windows) to skip confirmation prompts.

## Project Versioning

The installed `fz` executable has its own version. Projects retain their selected dev-server
version under `.fluxzero/dev/launcher`; SDK versions belong to the Maven or Gradle build.
Updating the CLI does not change either project selection or restart a running environment.

## Usage

Once installed, you can use the CLI with either the short `fz` command or the equivalent `fluxzero` command:

```bash
# Initialize a new project (interactive template selection)
fz init my-project

# List available templates
fz templates list

# Start the local Fluxzero development environment
fz dev

# Expose the active environment to an MCP client over stdio
fz mcp

# Show version
fz version

# Upgrade CLI to latest version
fz upgrade
```

### Local development

`fz dev` (or `fluxzero dev`) starts the newest compatible stable Fluxzero dev server from
[Fluxzero Packages](https://packages.fluxzero.io/). It supervises the local runtime,
proxy, IDP, application reloads, background tests, optional frontend process, diagnostics, and MCP endpoint. Ports and
credentials are allocated and discovered automatically through `.fluxzero/dev/session.json`.

The application main class is detected from compiled Java or Kotlin classes. Use `--main-class` only when a project
contains multiple executable entrypoints and the intended one is ambiguous.

Fluxzero uses Java 25 for local development. When it is not available, interactive use offers to install it through
Homebrew or the WinGet community source (without querying Microsoft Store). Agent-driven use reports the same requirement without opening a prompt, so the agent can ask for
permission, perform the installation, and retry the original command.

```bash
fz dev
```

The default command starts the environment independently from the terminal and attaches a live semantic event view.
Type `q` or `quit` and press Enter to open a menu, use the arrow keys to select an action, and press Enter to confirm.
Type `d` or `detach` and press Enter to leave it running. `Ctrl-C` and an unexpected terminal disconnect stop the
environment and all applications; background ownership is therefore always an explicit choice. When no Maven or
Gradle project exists in the selected folder, interactive use offers to create a project in that folder or a new
subfolder before startup. Common overrides include:

```bash
fz dev --fast-compiler
fz dev --app app
fz dev --app app --app audittrail
fz dev --environment dev
fz dev --port 4200
fz dev --idp external
fz dev --frontend-command "npm run dev"
fz dev --frontend-directory frontend --frontend-setup-command "npm install --prefer-offline --no-audit --no-fund"
fz dev --frontend-url http://localhost:5173
fz dev --no-tests
```

Attach to an existing project environment with `fz dev attach`; a bare `fz dev` does the same when the environment is
already running. Events produced while detached are replayed from the last attach cursor before live events resume.
Use background mode to start and return immediately after readiness without opening the attached view:

```bash
fz dev --background
fz dev list
fz dev list --json
fz dev attach
fz dev status
fz dev status --json
fz dev logs --follow
fz dev logs --follow --errors
fz dev logs --follow --app orders
fz dev restart
fz dev stop
fz dev stop --force
fz dev stop --all
fz dev config
```

`fz dev list` is global: run it from any directory to see every known Fluxzero development environment, including its
project, applications, browser URL, and whether it is running, unresponsive, or stale. Project-specific control
commands still use the current project or `--project-dir`.
`fz dev stop --all` stops every registered environment and removes stale or legacy macOS launchd registrations.

`fz dev restart` performs a complete reinitialization: it stops the current environment and all managed processes,
starts a fresh in-memory runtime from the current project configuration and any supplied start options, waits for
readiness, and returns with the new environment running in the background. Startup commands run again against the new
runtime. If no environment is active, `restart` starts one. For example, use `fz dev restart --profile auditlog` to
restart with a named configuration profile.

`logs --follow` closes automatically when the environment stops, so it is safe to use as a long-running agent command.
`fz dev config` prints the complete, valid `.fluxzero/dev.yaml` reference owned by the current compatible dev-server
version. This gives humans and coding agents the exact supported field names, nesting, and frontend routing options
without requiring a repository checkout or separate documentation lookup.

Only one dev session may be active per project. `status`, `logs`, `stop`, MCP discovery, and the next `dev` launch
reconcile stale session state when the supervisor was killed unexpectedly. Because that also means the embedded test
runtime lost its in-memory data, startup commands run again in the next session. Detaching keeps that state alive when a
terminal closes, but also keeps the environment's processes and memory in use until `fz dev stop` or its configured
idle timeout.

Start options:

| Option | Meaning |
|--------|---------|
| `--app <selector>` | Start one module, main class, test app, or named app configuration; repeatable. |
| `--main-class <class>` | Override main-class detection. |
| `--application-name <name>` | Override the Fluxzero runtime application name. |
| `--profile <name>` | Select a named development profile from `.fluxzero/dev.yaml`. |
| `--environment <name>` | Set `ENVIRONMENT`; defaults to `local`. |
| `--namespace <name>` | Set the Fluxzero namespace. |
| `--port <port>` | Prefer a public browser/gateway port; dynamic by default. |
| `--idp managed|external` | Start the local IDP or use application-owned IDP configuration. |
| `--no-idp` | Alias for `--idp external`. |
| `--frontend-command <command>` | Start a managed frontend; use `{port}` for its private upstream port. |
| `--frontend-directory <path>` | Working directory for managed frontend commands. |
| `--frontend-setup-command <command>` | Run setup once before the managed frontend starts for this dev session. |
| `--frontend-url <url>` | Proxy an externally managed frontend. |
| `--no-frontend` | Run a backend-only environment. |
| `--backend-path <path>` | Route an extra public path directly to Fluxzero; repeatable. |
| `--fast-compiler` | Enable the Maven-correct fast Java path; Maven remains the fallback. |
| `--no-tests` | Disable background test selection and execution. |
| `--no-watch` | Disable source watching. |
| `--no-compile-on-start` | Start infrastructure without compiling applications. |
| `--app-arg <argument>` | Pass an application argument; repeatable. |
| `--startup-timeout-ms <ms>` | Override application/frontend readiness timeout. |
| `--graceful-shutdown-timeout-ms <ms>` | Override rolling app shutdown timeout. |
| `--debounce-ms <ms>` | Override source-change debounce. |
| `--idle-timeout <duration>` | Stop an inactive environment; defaults to `24h`, use `disabled` to opt out. |
| `--background`, `--detach`, `-d` | Start without an attached live view and return after startup succeeds or fails. |

Shared project defaults belong in the tracked `.fluxzero/dev.yaml`; session state, logs, tokens, and build snapshots
remain ignored under `.fluxzero/dev/`:

```yaml
version: 1
environment: local
apps:
  - app
port: 4200
idp: external
frontend:
  command: "cd frontend && npm start -- --host 127.0.0.1 --port {port}"
  backendPaths:
    - /api
lifecycle:
  idleTimeout: 24h
applicationConfig:
  rebound-encrypted:
    application: rebound
    applicationName: rebound
    env:
      FEATURE_MODE: local
    secrets:
      ENCRYPTION_KEY: "op://Fluxzero Cloud/flux_cloud_flux-encryption-key/local encryption-key"
commands:
  create-admin:
    type: com.example.CreateUser
    payload:
      name: Local Admin
```

For multiple complete local setups, define named profiles and select one explicitly or configure a default. Legacy
top-level settings remain supported and cannot be mixed with `profiles`:

```yaml
version: 1
defaultProfile: encrypted
profiles:
  encrypted:
    environment: local
    apps: [rebound-encrypted]
    frontend:
      directory: frontend
      command: "npm run dev -- --port {port}"
  reporting:
    environment: local
    apps: [rebound, reporting]
```

Run the non-default setup with `fz dev --profile reporting`. A single profile is selected automatically when no
`defaultProfile` is configured.

`apps` may contain direct selectors or keys from `applicationConfig`. Secret values never belong in this file: only
tracked `op://` references are allowed, and `op run` injects their values directly into the selected child process.
YAML commands execute in declaration order, followed by JSON commands under
`src/test/resources/fluxzero/dev/commands` in filename order.

Command-line options override environment variables, which override `dev.yaml`; built-in defaults apply last.
Unknown keys and unsupported config versions fail startup instead of being silently ignored.

`fz mcp` or `fluxzero mcp` is intended as the stdio command in an agent's MCP configuration. It discovers the active environment from
the project directory and reads the dynamic endpoint and token without exposing either in agent configuration. Agent plugins can
use `--ensure-dev` to start exactly one background environment when needed; an already active project session is reused:

```bash
fz mcp --ensure-dev --project-dir /path/to/project
```

For distributions containing `DevServerBootstrapMain`, the dev-server distribution owns coordinated
start/reuse, preflight, readiness and process lifetime. The CLI and Maven/Gradle launchers select Java and
the artifact, then delegate to that entrypoint. Older distributions continue through the existing launcher
path. Both paths use `.fluxzero/dev/ensure.lock` to coordinate with older CLI releases;
new distributions acquire that lock themselves, so the CLI must not hold it while delegating.
The stdio `start_dev` tool uses the same bootstrap directly without invoking the CLI.
A project pinned to an older distribution retains that distribution's tool surface; upgrade the
dev-server distribution to use `start_dev` and standalone docs.

Once connected, the dev environment owns source watching, compilation, application replacement, configured startup commands, and
background test execution. Coding agents should consume its structured MCP feedback rather than start duplicate builds, tests,
applications, watchers, or unbounded log followers.

`fz dev` resolves the newest stable dev-server `1.x` release for a new environment. The verified standalone JAR is
cached under `~/.fluxzero/cache/dev-server`, while `.fluxzero/dev/launcher` pins the concrete version used by the
project. Attach, status, logs, stop, and MCP commands keep using that pinned version. Set
`FLUXZERO_DEV_SERVER_VERSION` or pass `--dev-server-version` only when testing a specific local or prerelease build.

Project-local launchers provide the same environment without a globally installed CLI:

```bash
./mvnw fluxzero:dev
./mvnw fluxzero:dev -Dfluxzero.dev.background=true

./gradlew fluxzeroDev
./gradlew fluxzeroDev -Pfluxzero.dev.background=true
```

The Gradle plugin also owns `fluxzeroDevMetadata`, the compile/classpath contract consumed by the dev server. Apply the
plugin to the root project so multi-project applications are discovered together.

### CLI Commands & Parameters

#### `fz init` - Initialize a new project

**Basic usage:**
```bash
fz init [OPTIONS]
```

**Options:**

| Parameter | Description | Example |
|-----------|-------------|---------|
| `--template` | Name of the template to use | `--template flux-basic-kotlin` |
| `--template-path` | Path to custom template directory or ZIP file | `--template-path ./my-templates` |
| `--name` | Project name (1-50 chars: 0-9, a-z, -, _) | `--name my-app` |
| `--dir` | Parent directory for the named project, or the exact target with `--in-place` | `--dir ./projects` |
| `--in-place` | Generate directly in `--dir` (or the current directory); the target must be empty except for managed `.fluxzero/dev` state | `--in-place` |
| `--package` | Java package name | `--package com.example.myapp` |
| `--group-id` | Maven/Gradle group ID | `--group-id com.example` |
| `--artifact-id` | Maven/Gradle artifact ID | `--artifact-id my-app` |
| `--application-id` | Fluxzero application ID to configure for package publishing | `--application-id app-...` |
| `--description` | Project description | `--description "My application"` |
| `--build` | Build system (`maven` or `gradle`) | `--build gradle` |
| `--git` | Initialize Git repository | `--git` |

**`fz init` examples:**

```bash
# Interactive mode (prompts for all options)
fz init

# With built-in template
fz init --template flux-basic-kotlin --name my-app --package com.example.myapp --build gradle

# Into the current empty workspace while pre-init Fluxzero dev state is present
fz init --in-place --template flux-basic-java --name my-app --package com.example.myapp --build maven

# Using custom template directory
fz init --template-path ./my-templates --template custom-template --name my-project

# Using custom template ZIP file
fz init --template-path ./templates/my-template.zip --template my-template --name my-project

# Full example with all options
fz init \
  --template flux-basic-java \
  --name awesome-app \
  --dir ./workspace \
  --package com.company.awesome \
  --group-id com.company \
  --artifact-id awesome-app \
  --description "An awesome application" \
  --build maven \
  --git
```

#### Custom Templates

The `--template-path` parameter allows you to use templates from:

1. **Local directory containing multiple templates:**
   ```bash
   # Directory structure:
   # my-templates/
   # ├── web-template/
   # ├── api-template/
   # └── cli-template/
   fz init --template-path ./my-templates --template web-template
   ```

2. **Single ZIP file template:**
   ```bash
   fz init --template-path ./my-template.zip --template my-template
   ```

Templates should follow the same structure as built-in templates with optional `refactor.yaml` for customization.

#### `fz templates list` - List available templates

```bash
# List built-in templates
fz templates list

# List templates from custom directory (not currently supported - use fz init with --template-path)
```

#### `fz version` - Show version information

```bash
fz version
```

#### `fz upgrade` - Upgrade CLI to latest version

```bash
fz upgrade
```

Agent-plugin onboarding enables background CLI updates unless a preference already exists:

```bash
fz upgrade --auto-update enable-if-unset
fz upgrade --auto-update status
```

Use `fz upgrade --auto-update enable` or `disable` to change that preference explicitly.
These options only configure updates; they do not install an update immediately. Without
onboarding or explicit enablement, automatic installation remains off; update notifications still work.

Ordinary CLI use starts a separate worker at most once every three days. Help, version and
upgrade commands do not start it. Availability is cached and shown on a subsequent command,
at most once every three days for the same available version, even when automatic installation
is disabled. Notifications can also announce a new major; automatic installation selects
only a newer stable release in the current major; development and prerelease builds are excluded. Network errors, unavailable
packages and installation failures are recorded without delaying or failing the user's command.
There is no scheduled job and no check while the CLI is unused.

Homebrew and WinGet installations are updated through their package manager, preserving pins.
Homebrew upgrades are deferred if its current formula differs from the selected release or
if a Homebrew update opt-out is set. The formula verifies the selected version before
installation, so a concurrent tap refresh cannot silently install a different release.
Older formulae without this guard defer automatic updates; explicit upgrades remain available.
Old kegs are retained for running processes. WinGet uses
the exact selected version without interactive prompts. Direct native and JAR installations
require the release asset's SHA-256 digest and a successful version check before replacement.
On Windows, the worker runs from a private executable copy. Existing executables are
replaced atomically without first removing them; locked targets are deferred. Changes to
bundled DLLs require a manual upgrade, preventing mixed runtime versions after interruption.
Read-only installations are deferred. Running CLI/dev-server processes keep their version;
SDK dependencies and project files are not upgraded.

`FLUXZERO_CLI_AUTO_UPDATE=false` suppresses automatic installation while keeping update
notifications. `FLUXZERO_CLI_UPDATE_CHECK=false` or `CI=true` suppresses both background
checks and automatic installation.
Preferences, the last attempt/result and its diagnostic log are stored in
`~/.fluxzero/updates/settings.properties`, `state.properties` and `last-run.log` respectively.
Manual `fz upgrade` remains available and is not restricted to the current major. If another
updater holds the installation lock, it exits immediately with a retry instruction and log path.

See `fz --help` or `fz <command> --help` for detailed help on any command.

## Installation Location

FluxZero CLI installs to:
- **Directory**: `~/.fluxzero/bin/fz` (or `fz.exe` on Windows)
- **PATH Integration**: 
  - **Unix**: `/usr/local/bin/fz` → `~/.fluxzero/bin/fz`
  - **Windows**: `~/.fluxzero/bin` added to user PATH
- **Legacy Support**: Also detects and can upgrade from old `.flux/fluxzero-cli.jar` installations

## Requirements

- **Native executables**: Self-contained for regular CLI commands
- **Development server**: Java 25 or higher; `fz dev` detects it and can offer installation through Homebrew or WinGet
- **JAR version**: Java 21 or higher for regular CLI commands; `fz dev` has the development-server requirement above

## Templates

Template sources live in `templates/src/main/template-sources` and are versioned, tested, and released atomically with
the CLI and its Maven and Gradle plugins. The `:templates:packageTemplates` task creates the embedded ZIP resources and
injects the current release version into each generated project's plugin configuration. Development builds use the
configured released fallback plugin version by default; pass `-PtemplatePluginVersion=<version>` when validating a
different locally published version.

When creating a built-in starter, the CLI and API look up the latest stable SDK BOM (2.x) and IDP BFF client
(0.x) on Fluxzero Packages. The generated Maven or Gradle build pins concrete versions. Each lookup can fall back
to its own last successful result under `~/.fluxzero/cache/starters`, then to the version bundled with the CLI.
Cached versions older than the bundled version are ignored. Existing projects and custom templates are unaffected.

**Template features:**
- Package name replacement
- File removal based on configuration
- Line-by-line content modification
- File permission management
- Interactive customization during project creation

Available templates:
- `flux-basic-java` - Java starter with Maven and Gradle wrappers
- `flux-basic-kotlin` - Kotlin starter with Maven and Gradle wrappers

These are generic starters. Generated code must still be adapted to the actual product requirements. The templates do
not contain local AI-agent manuals; current Fluxzero guidance is distributed by the separately installable Fluxzero
Codex plugin and its MCP server. Existing projects may still opt into local instruction files through the supported
Gradle plugin or Maven `sync-project-files` goal described below.

New projects pin `fluxzero.defaults.version` in `src/main/resources/fluxzero.properties` to the local calendar date
at generation time (`yyyy.MM.dd`). This is a literal project setting, not the CLI release date or a build-time value.
Keep it unchanged during SDK upgrades; advance it only as an intentional defaults migration.

### Template Customization with `refactor.yaml`

Templates can include a `refactor.yaml` file to customize the generated project. This file defines operations that are applied during project initialization.

#### Supported Operations

**`replace` - Text replacement**
```yaml
- type: replace
  files: ["**/*.kt", "**/*.java"]     # Glob patterns for files to modify
  find: "com\\.example\\.template"    # Text or regex to find
  replace: "${package}"               # Replacement text (supports variables)
  regex: true                         # Whether to use regex matching (default: false)
```

**`delete` - File removal**
```yaml
- type: delete
  files: ["**/*.tmp", "build/"]       # Glob patterns for files/directories to delete
```

**`rename` - File/directory renaming**
```yaml
- type: rename
  from: "src/main/kotlin/com/example/template"
  to: "src/main/kotlin/${packagePath}"
```

**`createDirectory` - Directory creation**
```yaml
- type: createDirectory
  directory: "logs"                   # Directory path (supports variables)
```

**`chmod` - File permission management**
```yaml
- type: chmod
  files: ["gradlew", "scripts/*.sh"]  # Glob patterns for files to modify
  mode: "755"                         # Standard Unix permissions: 755 (executable), 644 (read-only), 777 (full access)
```

**`cleanupEmptyDirectories` - Remove empty directories**
```yaml
- type: cleanupEmptyDirectories
  paths: ["src/main", "src/test"]     # Directory paths to clean (default: ["src/main", "src/test"])
```

#### Variable Substitution

The following variables are available for use in `replace`, `rename`, `createDirectory` operations:

- `${package}` - Java package name (e.g., `com.example.myapp`)
- `${packagePath}` - Package as file path (e.g., `com/example/myapp`)
- `${projectName}` - Project name
- `${groupId}` - Maven/Gradle group ID
- `${artifactId}` - Maven/Gradle artifact ID
- `${description}` - Project description

Variables can be used in either `${variable}` or `{{variable}}` format.

#### Example `refactor.yaml`

```yaml
operations:
  # Replace package names in source files
  - type: replace
    files: ["**/*.kt"]
    find: "package com\\.example\\.template"
    replace: "package ${package}"
    regex: true

  # Update build files
  - type: replace
    files: ["pom.xml", "build.gradle.kts"]
    find: "com.example.template"
    replace: "${package}"

  # Make scripts executable
  - type: chmod
    files: ["gradlew", "scripts/*.sh"]
    mode: "755"

  # Make config files read-only
  - type: chmod
    files: ["config/*.conf"]
    mode: "644"

  # Rename package directories
  - type: rename
    from: "src/main/kotlin/com/example/template"
    to: "src/main/kotlin/${packagePath}"

  # Clean up temporary files
  - type: delete
    files: ["**/*.tmp"]

  # Create log directory
  - type: createDirectory
    directory: "logs"
```

Build the embedded template resources directly with `./gradlew :templates:packageTemplates`. They are written to
`templates/build/generated/resources/templates` and are included automatically in CLI JARs and native executables.

## Build Plugins

Fluxzero provides Gradle and Maven plugins that run the local development environment, publish layered Java OCI
packages, and optionally synchronize AI agent instruction files.

### Gradle Plugin

**build.gradle.kts**
```kotlin
plugins {
    id("io.fluxzero.tools.gradle.plugin") version "1.0.0"
}

// Minimal setup - everything is auto-detected
fluxzero {
    projectFiles {
        enabled.set(true)
    }
    packagePublishing {
        packageName.set("my-service")
        images.add("registry.fluxzero.io/\${organisationId}/\${packageName}")
        authentications {
            create("fluxzero") {
                host.set("registry.fluxzero.io")
                githubOidc {
                    audience.set("https://cloud.fluxzero.io")
                }
            }
        }
    }
}

// Or with explicit configuration
fluxzero {
    projectFiles {
        // Keep the plugin configured but skip all syncing when false (default: true).
        enabled.set(true)

        // Sync once from the root project in multi-module builds (default: true).
        rootProjectOnly.set(true)

        // Re-download and rewrite files even when local sync metadata is current (default: false).
        forceUpdate.set(false)

        // Use only when language detection is wrong or unavailable. Values: "kotlin" or "java".
        overrideLanguage.set("kotlin")

        // Use only when the SDK version cannot be inferred from dependencies, BOMs, or properties.
        overrideSdkVersion.set("1.2.0")
    }
}
```

**settings.gradle.kts**
```kotlin
pluginManagement {
    repositories {
        maven { url = uri("https://packages.fluxzero.io/maven") }
        gradlePluginPortal()
        mavenCentral()
    }
}
```

**Command line properties:**
```bash
./gradlew build -Pfluxzero.projectFiles.enabled=false
./gradlew build -Pfluxzero.projectFiles.overrideLanguage=kotlin
./gradlew syncProjectFiles -Pfluxzero.projectFiles.forceUpdate=true
./gradlew build fluxzeroPublishPackage
```

### Maven Plugin

Add the plugin repository to `pom.xml` (or merge it with the existing section):

```xml
<pluginRepositories>
    <pluginRepository>
        <id>fluxzero-plugins</id>
        <url>https://packages.fluxzero.io/maven</url>
        <snapshots><enabled>false</enabled></snapshots>
    </pluginRepository>
</pluginRepositories>
```

**pom.xml**
```xml
<build>
    <plugins>
        <plugin>
            <groupId>io.fluxzero.tools</groupId>
            <artifactId>fluxzero-maven-plugin</artifactId>
            <version>1.0.0</version>
            <executions>
                <execution>
                    <goals>
                        <goal>sync-project-files</goal>
                    </goals>
                </execution>
            </executions>
        </plugin>
    </plugins>
</build>
```

**With explicit configuration:**
```xml
<plugin>
    <groupId>io.fluxzero.tools</groupId>
    <artifactId>fluxzero-maven-plugin</artifactId>
    <version>1.0.0</version>
    <configuration>
        <!-- Keep the plugin configured but skip all syncing when false (default: true). -->
        <enabled>true</enabled>

        <!-- Sync once from the execution root in multi-module builds (default: true). -->
        <rootProjectOnly>true</rootProjectOnly>

        <!-- Re-download and rewrite files even when local sync metadata is current (default: false). -->
        <forceUpdate>false</forceUpdate>

        <!-- Use only when language detection is wrong or unavailable. Values: "kotlin" or "java". -->
        <overrideLanguage>kotlin</overrideLanguage>

        <!-- Use only when the SDK version cannot be inferred from dependencies, BOMs, or properties. -->
        <overrideSdkVersion>1.75.1</overrideSdkVersion>
    </configuration>
    <executions>
        <execution>
            <goals>
                <goal>sync-project-files</goal>
            </goals>
        </execution>
    </executions>
</plugin>
```

**Command line properties:**
```bash
mvn clean install -Dfluxzero.projectFiles.enabled=false
mvn clean install -Dfluxzero.projectFiles.overrideLanguage=kotlin
mvn clean install -Dfluxzero.projectFiles.forceUpdate=true
```

### Plugin Documentation

For detailed documentation, troubleshooting, and advanced examples:
- [Gradle Plugin README](gradle-plugin/README.md)
- [Maven Plugin README](maven-plugin/README.md)

## Development

### Building the CLI

```bash
./gradlew build :cli:shadowJar
```

### Building Native Executable

Requires GraalVM with native-image support:

Local and release builds use `-march=compatibility` so AMD64 executables do not require
the default GraalVM x86-64-v3 instruction set (including AVX/AVX2). Keep this option in
both `cli/build.gradle.kts` and `.github/workflows/native-build.yml`; avoid `-march=native`
for distributed binaries. OS and native-library requirements still apply.
Linux CI runs the built executable under QEMU's Nehalem CPU model to check startup and
template access without AVX/AVX2. Windows compatibility must also be checked with the
complete Windows package on a VM exposing the supported CPU baseline.

```bash
# Select a GraalVM 25 JDK as JAVA_HOME, matching the configured native launcher.

# Build native executable
./gradlew :cli:nativeCompile

# Test the native executable
./cli/build/native/nativeCompile/flux version
```

### Running

```bash
./gradlew run
# or
java -jar cli/build/libs/fluxzero-cli-dev.jar version
```

### Testing

```bash
./gradlew test
```

For the starter authentication HTTP regression, generate both Java and Kotlin starters from the candidate templates
and start each with `fz dev`. Pass their local gateway origins to
`python3 scripts/verify-starter-session.py JAVA_ORIGIN KOTLIN_ORIGIN`. The check uses the managed local IDP to log in
and verifies that both anonymous (401) and authenticated (200) session bodies are JSON objects after one parse.

## Dependency maintenance

Captain Patch maintains the build modules, Actions and toolchains under `.captainpatch.yml`.
The SDK and IDP versions in `templates/template-versions.properties` define supported majors and local build
fallbacks. Keep these out of routine dependency updates so a package release does not trigger a CLI release.
PR and release builds bundle the current stable pair and verify all four projects with that exact pair and the
candidate plugins, even when a new package arrives during the build.

The **Starter compatibility** workflow checks Fluxzero Packages every two hours. For a new combination of
released CLI, SDK and IDP versions it runs `scripts/verify-embedded-templates.sh` with the published CLI JAR,
checking the generated versions and building and testing Java and Kotlin with both Maven and Gradle.
If the package versions change during a check, the next run tests the new combination in full.
Only successful checks of a single combination are cached. Run the workflow manually to force a fresh check.
This detects incompatibilities after publication. It does not delay package releases or block project generation.

The CLI JVM artifact retains its Java 21 bytecode floor; native images use the separately configured GraalVM 25
builder. The Maven plugin compiles against provided Maven 3.9.6 interfaces to preserve its consuming-runtime floor;
those Maven classes are supplied by the host and are not shipped in the plugin. Build and test Maven can advance
independently. Check the generated descriptor before changing that API dependency.

GitHub alerts use Dependency Graph plus native automatic Gradle submission. This inventory and Captain Patch update
jobs must both work. For build-plugin changes, use `scripts/test-plugin-publication.sh` and
`scripts/verify-embedded-templates.sh` to qualify signed artifacts, independent consumers and all four starters.
The native workflow also exercises the Unix terminal prompt through a real PTY.

The pinned WinGetCreate release in `config/publishing-tools.properties` currently requires .NET 9;
`scripts/prepare-winget-create.ps1` checks that it starts before publication. Its runtime major follows the
published upstream target framework. The API Worker is bundled in PR CI without deployment credentials;
container-image rollout and Cloudflare/Fly activation remain separate deployment operations.

## Architecture

- **Kotlin-based** with Clikt for command-line parsing and JLine for interactive prompts
- **Template system** with ZIP-based project scaffolding and YAML-based customization
- **Multi-platform builds** via GitHub Actions for Linux, macOS, and Windows (ARM64/x86_64)
- **Native image compilation** using GraalVM for optimal performance
- **Automated installation** with platform detection and PATH integration
- **Per-project dev-server selection** independent of CLI and SDK versions

## CI/CD

- **Native Build Workflow**: Builds native executables for Linux, macOS, and Windows with integration testing
- **Release Workflow**: Auto-versioning with git tags and comprehensive artifact releases
- **Package-manager publishing**: Opens tested Homebrew formula updates and submits WinGet manifests from immutable release assets without rebuilding the CLI
- **Automated testing**: 
  - Unit tests with MockK
  - Integration tests (CLI functionality + project generation)
  - Installation script verification
  - Cross-platform build verification
- **Release Artifacts**:
  - Native executables for all platforms
  - WinGet-compatible portable Windows archive
  - JAR for cross-platform compatibility
  - Installation and uninstallation scripts

Package-manager publishing requires the organization secrets `FLUXZERO_BOT_APP_ID` and
`FLUXZERO_BOT_PRIVATE_KEY` for the `fluxzero-io/homebrew-tap` repository. WinGet publishing uses two tokens from the
account that has accepted Microsoft's contributor license agreement:

- `WINGET_CREATE_GITHUB_TOKEN`: a classic PAT with only the `public_repo` scope for WingetCreate submissions to
  `microsoft/winget-pkgs`.
- `WINGET_FORK_SYNC_GITHUB_TOKEN`: a fine-grained PAT limited to that account's `winget-pkgs` fork, with
  `Contents: Read and write` and `Workflows: Read and write`, for synchronizing the fork before WingetCreate runs.
  GitHub requires the latter whenever the upstream synchronization includes changes under `.github/workflows`.

Keeping these tokens separate avoids granting a classic PAT the broad `repo` scope that GitHub automatically requires
when its `workflow` scope is selected.

### Build-plugin releases

The release workflow publishes the existing Maven and Gradle publications (including
`io.fluxzero.tools.gradle.plugin`'s marker) to `https://packages.fluxzero.io/publish/maven`
with standard Gradle Maven Publish tasks, then verifies independent consumers using
`https://packages.fluxzero.io/maven`. GitHub CLI releases and package-manager updates
require successful Packages publication and verification. New plugin releases are available only
from Fluxzero Packages; existing Maven Central releases remain available.
GitHub OIDC uses audience `https://packages.fluxzero.io/publish/maven`; only the publishing job
has `id-token: write`. A fresh short-lived token is requested before each publication;
the Gradle marker is uploaded after its implementation. Existing GPG signing secrets
remain in use.

A reserved version is never uploaded again on a workflow rerun. If Packages
contains an incomplete release, fix the cause and start a new Release workflow to
reserve the next version. Do not rebuild or overwrite already published release bytes.

Run `scripts/test-plugin-publication.sh` to publish with an ephemeral signing key to a
temporary file repository, verify the existing attachments/signatures, and execute Maven
and Gradle consumers with empty caches. Run `scripts/verify-published-plugins.sh VERSION
https://packages.fluxzero.io/maven` to qualify a live release. The Maven consumer checks
repository provenance; Gradle exclusively routes Fluxzero coordinates, including the
plugin marker, to the repository being qualified. Central is used for third-party dependencies.

## License

The CLI and build plugins are licensed under the EUPL-1.2; see `LICENSE`. The embedded starter-template sources under
`templates/src/main/template-sources` retain their Apache-2.0 license; see `templates/LICENSE`.

## Contributing

Contributions are welcome! Please feel free to submit a Pull Request.


---

<p align="center"><strong>Are you a builder or coding agent?</strong><br>We welcome your ideas, issues, and pull requests!</p>

<p align="center">
  <a href="https://github.com/fluxzero-io/fluxzero-sdk-java"><picture><source media="(max-width: 520px) and (prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/fluxzero-io/.github/21a1ad90e2cd306a35b6f7f9f969f500e99dd70a/assets/brand/2026-09/profile/sdk-mobile-dark.svg"><source media="(max-width: 520px)" srcset="https://raw.githubusercontent.com/fluxzero-io/.github/21a1ad90e2cd306a35b6f7f9f969f500e99dd70a/assets/brand/2026-09/profile/sdk-mobile-light.svg"><source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/fluxzero-io/.github/21a1ad90e2cd306a35b6f7f9f969f500e99dd70a/assets/brand/2026-09/profile/sdk-dark.svg"><img src="https://raw.githubusercontent.com/fluxzero-io/.github/21a1ad90e2cd306a35b6f7f9f969f500e99dd70a/assets/brand/2026-09/profile/sdk-light.svg" alt="SDK — Connect your code to Fluxzero"></picture></a>
  <a href="https://github.com/fluxzero-io/fluxzero-agent-plugins"><picture><source media="(max-width: 520px) and (prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/fluxzero-io/.github/21a1ad90e2cd306a35b6f7f9f969f500e99dd70a/assets/brand/2026-09/profile/agents-mobile-dark.svg"><source media="(max-width: 520px)" srcset="https://raw.githubusercontent.com/fluxzero-io/.github/21a1ad90e2cd306a35b6f7f9f969f500e99dd70a/assets/brand/2026-09/profile/agents-mobile-light.svg"><source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/fluxzero-io/.github/21a1ad90e2cd306a35b6f7f9f969f500e99dd70a/assets/brand/2026-09/profile/agents-dark.svg"><img src="https://raw.githubusercontent.com/fluxzero-io/.github/21a1ad90e2cd306a35b6f7f9f969f500e99dd70a/assets/brand/2026-09/profile/agents-light.svg" alt="Agent plugins — Guide your coding agent"></picture></a>
  <a href="https://github.com/fluxzero-io/fluxzero-cli"><picture><source media="(max-width: 520px) and (prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/fluxzero-io/.github/21a1ad90e2cd306a35b6f7f9f969f500e99dd70a/assets/brand/2026-09/profile/cli-mobile-dark.svg"><source media="(max-width: 520px)" srcset="https://raw.githubusercontent.com/fluxzero-io/.github/21a1ad90e2cd306a35b6f7f9f969f500e99dd70a/assets/brand/2026-09/profile/cli-mobile-light.svg"><source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/fluxzero-io/.github/21a1ad90e2cd306a35b6f7f9f969f500e99dd70a/assets/brand/2026-09/profile/cli-dark.svg"><img src="https://raw.githubusercontent.com/fluxzero-io/.github/21a1ad90e2cd306a35b6f7f9f969f500e99dd70a/assets/brand/2026-09/profile/cli-light.svg" alt="CLI — Create, run, and deploy apps"></picture></a>
  <a href="https://github.com/fluxzero-io/fluxzero-dev-server"><picture><source media="(max-width: 520px) and (prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/fluxzero-io/.github/21a1ad90e2cd306a35b6f7f9f969f500e99dd70a/assets/brand/2026-09/profile/dev-server-mobile-dark.svg"><source media="(max-width: 520px)" srcset="https://raw.githubusercontent.com/fluxzero-io/.github/21a1ad90e2cd306a35b6f7f9f969f500e99dd70a/assets/brand/2026-09/profile/dev-server-mobile-light.svg"><source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/fluxzero-io/.github/21a1ad90e2cd306a35b6f7f9f969f500e99dd70a/assets/brand/2026-09/profile/dev-server-dark.svg"><img src="https://raw.githubusercontent.com/fluxzero-io/.github/21a1ad90e2cd306a35b6f7f9f969f500e99dd70a/assets/brand/2026-09/profile/dev-server-light.svg" alt="Dev Server — Develop and test locally"></picture></a>
</p>

<p align="center">
  <a href="https://fluxzero.io/">Website</a> &nbsp;·&nbsp;
  <a href="https://fluxzero.io/how-it-works">How it works</a> &nbsp;·&nbsp;
  <a href="https://fluxzero.io/docs">Docs</a> &nbsp;·&nbsp;
  <a href="https://fluxzero.io/about">About us</a> &nbsp;·&nbsp;
  <a href="https://fluxzero.io/contact">Contact us</a>
</p>

### Devboard update checks

Launches pass their update policy to the dev server. An update-aware Devboard can periodically call
`fz dev check-update --current-version <version> --project-dir <project> --json` and show a restart action.
`fz dev prepare-update --current-version <version> --dev-server-version <candidate> --project-dir <project> --json`
rechecks that candidate and downloads the standalone artifact through the existing verified cache. Both
commands return JSON; preparation leaves running processes and project configuration untouched.

Only newer stable releases in the supported dev-server major are offered. Explicit `--dev-server-version`
and `FLUXZERO_DEV_SERVER_VERSION` selections control the launch version. Devboard can still offer newer
releases for a manually confirmed session update; it checks and prepares those updates without forwarding
the environment pin to the CLI subprocess. Direct CLI checks still respect that environment pin.
The launch policy is retained beside
the project's cached launcher so subsequent MCP/control launches preserve that choice. Old cached launchers
without a policy are treated conservatively until a fresh CLI start. Devboard requires confirmation before
replacing its process and resetting local application/monitoring data. Agent plugin updates remain managed
by the host agent application.
