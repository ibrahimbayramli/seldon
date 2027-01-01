# Seldon

[![CI](https://github.com/ibrahimbayramli/seldon/actions/workflows/ci.yml/badge.svg)](https://github.com/ibrahimbayramli/seldon/actions/workflows/ci.yml)
[![Maven Central](https://img.shields.io/maven-central/v/io.github.ibrahimbayramli/seldon)](https://central.sonatype.com/artifact/io.github.ibrahimbayramli/seldon)
[![License](https://img.shields.io/badge/license-Apache%202.0-blue)](LICENSE)

**English** | [Türkçe](README.tr.md)

> This is the **Spring Boot 3** branch. For Spring Boot 4, see [`main`](https://github.com/ibrahimbayramli/seldon/tree/main) and use `0.2.0`.

A job panel for Spring Boot applications. Seldon discovers the `@Scheduled`, Quartz and Spring Batch jobs in your application and shows their last run, next run and history on one screen. From the panel, or through a JSON API, you can pause a schedule, resume it, or **run a job now**.

Seldon is not a standalone server. You add it to your application as a dependency, Spring Boot auto-configuration starts it, and it serves a self-contained Thymeleaf UI at `/seldon` on the **same port** as your app. No extra service, no database, no configuration required.

![Job list](docs/screenshots/jobs.png)

## Features

- Automatic discovery of Spring `@Scheduled`, Quartz and Spring Batch jobs
- Last run, duration, next run and outcome (succeeded / failed / running)
- In-memory history per job; `JobExplorer` records for Batch jobs
- **Pause / Resume** a schedule, and **Run now** without touching the schedule
- Overview page, lists grouped by status or kind, job detail page
- English and Turkish UI (`EN | TR`)
- Light and dark theme, following the operating system setting
- JSON API for the same operations

![Overview](docs/screenshots/overview.png)

## Requirements

| | |
|---|---|
| Java | 17+ |
| Spring Boot | 3.5.x or 4.x (see the table below) |
| Host | Servlet web application (`spring-boot-starter-web`) |

Pick the Seldon version that matches your Spring Boot version:

| Seldon | Spring Boot | Java | Branch |
|---|---|---|---|
| 0.2.x | 4.x | 17+ | `main` |
| 0.1.x | 3.5.x | 17+ | `boot3` |
| 0.0.1 | 4.x | 21+ | — |

Quartz and Batch are optional. If they are on the classpath and in the Spring context, Seldon picks them up as well; otherwise only Spring scheduled jobs are shown.

## Getting started

Add the dependency to your application.

Maven:

```xml
<dependency>
	<groupId>io.github.ibrahimbayramli</groupId>
	<artifactId>seldon</artifactId>
	<version>0.1.0</version>
</dependency>
```

Gradle:

```kotlin
implementation("io.github.ibrahimbayramli:seldon:0.1.0")
```

You do not need `@ComponentScan` or an extra `@Configuration`. Seldon is registered through `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` and starts by itself in a servlet web application.

For Quartz jobs to show up, the host needs `spring-boot-starter-quartz` (or equivalent) and a `Scheduler` bean. For Batch jobs it needs `spring-boot-starter-batch` and at least one `org.springframework.batch.core.Job` bean.

Start the application, then open:

- UI: `http://localhost:8080/seldon`
- JSON: `http://localhost:8080/seldon/api/jobs`

## Configuration

All keys live under the `seldon` prefix. None of them is required.

```yaml
seldon:
  # Set to false to turn the panel off. Default: true.
  enabled: true
  # Servlet path of the UI and API. No trailing slash.
  path: /seldon
  # Completed runs kept in memory per job (1–500). Default: 50.
  history-size: 50
  # Application name shown in the header.
  # Falls back to spring.application.name (demo-app → Demo App).
  application-name: Demo App
```

| Property | Default | Meaning |
|---|---|---|
| `seldon.enabled` | `true` | When `false`, the auto-configuration is not loaded at all. |
| `seldon.path` | `/seldon` | The UI, static files and `/api` live under this path. |
| `seldon.history-size` | `50` | Length of the in-memory history. Also limits how many `JobExplorer` records are read for Batch. |
| `seldon.application-name` | — | Label in the header. Defaults to `spring.application.name`. |

Seldon does not replace the host's `LocaleResolver` bean. Language selection applies only under `/seldon`, through the `seldon-lang` cookie. Without the cookie, `Accept-Language` is used.

## Security

Seldon does no authentication of its own. The panel and the JSON API can **trigger and pause jobs**, so in production you must protect `/seldon/**` or turn the panel off.

Example with Spring Security:

```java
@Bean
@Order(1)
SecurityFilterChain seldonSecurity(HttpSecurity http) throws Exception {
	http.securityMatcher("/seldon/**")
		.authorizeHttpRequests(auth -> auth.anyRequest().hasRole("ADMIN"))
		.httpBasic(Customizer.withDefaults());
	return http.build();
}
```

- The Thymeleaf forms and `seldon.js` send the Spring Security CSRF token automatically when it is present. If you call the JSON API from a script, send the CSRF token too.
- If you only want the panel in some environments, set `seldon.enabled: false` in your production profile.

## Architecture

Seldon has three layers: discovery, catalog and presentation.

```
Host application
 ├── @Scheduled / TaskScheduler
 ├── Quartz Scheduler           (optional)
 └── Spring Batch Job beans     (optional)
        │
        ▼
 JobSource implementations
        │
        ▼
 JobCatalog  →  JobTriggerService / JobControlService / JobHistoryService
        │
        ├── Thymeleaf UI   /seldon
        └── JSON API       /seldon/api
```

- **`JobSource`**: produces the job list for one mechanism (`ScheduledJobSource`, `QuartzJobSource`, `BatchJobSource`).
- **`JobCatalog`**: merges all sources, sorts by name, and applies search and status/kind filters.
- **`JobRunner` / `JobController`**: "run now" and pause/resume. Each source registers its own runner and controller.
- **`ExecutionTracker`**: in-process run history (time, outcome, duration, whether it was triggered from the UI).
- **`PauseRegistry`**: in-process pause flag for Spring scheduled and Batch jobs. For Quartz, pausing uses the scheduler's own trigger state.

IDs are stable and used in URLs:

| Kind | Example id |
|---|---|
| Spring scheduled | `scheduled:com.example.Jobs.cleanup` |
| Quartz | `quartz:DEFAULT.inventory` |
| Batch | `batch:purge` |

## How discovery works

Seldon does not parse the classpath or your source code. It looks at the beans in the running Spring context, so it reads jobs the same way you defined them.

### 1. Spring `@Scheduled`

Seldon reads the `ScheduledTask` list from the `ScheduledTaskHolder` beans. For each task it extracts:

- **Id / name**: the target class and method, unwrapped from `ScheduledMethodRunnable` (`SampleJobs.ping`).
- **Schedule**: the cron expression for a `CronTask`; the interval for `FixedRateTask` / `FixedDelayTask`; `once` for one-off tasks.
- **Next run**: Spring's `nextExecution()` value.
- **Outcome**: from `ExecutionTracker` through Seldon's wrapped `TaskScheduler`; otherwise Spring's own last-execution outcome.

A `BeanPostProcessor` wraps the host `TaskScheduler` bean in a `SeldonTaskScheduler`. On every scheduled run:

1. If the job is paused, the method is not called at all.
2. The run is recorded as `started` / `succeeded` / `failed`.

**Run now** calls the same method once through reflection and leaves the cron untouched. **Pause** adds the id to `PauseRegistry`, so the next scheduled trigger is skipped. After resuming, the next run time shows up again.

### 2. Quartz

`SeldonQuartzAutoConfiguration` loads only when `org.quartz.Scheduler` is on the classpath and a `Scheduler` bean exists in the context.

- All jobs are read with `scheduler.getJobKeys(GroupMatcher.anyJobGroup())`.
- The schedule comes from the triggers: the cron (`CronTrigger`) or `every Nms` (`SimpleTrigger`).
- Previous / next fire times come from the Quartz triggers.
- Paused state comes from `TriggerState.PAUSED`.

A `SeldonQuartzJobListener` is added to the scheduler to record runs. **Run now** calls `scheduler.triggerJob(...)`. **Pause / Resume** pauses or resumes the job's triggers through the Quartz API.

### 3. Spring Batch

Loads only when the `Job` class is on the classpath and at least one Batch `Job` bean exists.

- All `Job` beans are listed. Batch has no schedule of its own, so that column stays empty. If you trigger a Batch job from `@Scheduled` or Quartz, that trigger also appears as a separate row.
- Last run and history are read from instance/execution records in the `JobExplorer`, when there is one.
- Runs started from the UI are marked with the `seldon.run` job parameter; the overview table shows their source as **UI** or **Automatic**.

**Run now** starts a new execution with `JobLauncher`. **Pause** does not stop a Batch scheduler; it is Seldon's own `PauseRegistry` flag. If the Batch job is also run by `@Scheduled`, pause that row separately.

### Merging the catalog

`JobCatalog` collects every `JobSource` bean in the context through `ObjectProvider`, merges the lists and sorts them by name. To add a new source, define another `JobSource` bean in your application or library. The panel code does not change.

![Failed group](docs/screenshots/groups.png)

## UI

| Path | Page |
|---|---|
| `/seldon` | Job list with live search |
| `/seldon/overview` | Overview: KPIs, last run and kind distribution, recorded runs |
| `/seldon/groups?status=` / `?kind=` | Filtered list (linked from the overview) |
| `/seldon/jobs/{id}` | Detail and run history |
| `/seldon/locale?lang=en\|tr` | Writes the language cookie and returns to the Seldon page you came from |

**Pause** stops the automatic schedule. **Run now** triggers the job once right away without touching the schedule. Because the two buttons sit side by side, their labels and colors are deliberately different (blue / terracotta).

Error text is not shown in the list; the details are on the job page. Paused jobs have no next run time.

![Job detail](docs/screenshots/detail.png)

## JSON API

With `Accept: application/json`, under the same `seldon.path`:

| Method | Path | |
|---|---|---|
| `GET` | `/api/jobs` | List. Query parameters: `q`, `status`, `kind` |
| `GET` | `/api/stats` | Summary counters |
| `GET` | `/api/jobs/{id}` | Job + history |
| `GET` | `/api/jobs/{id}/history` | History only |
| `POST` | `/api/jobs/{id}/run` | Run now |
| `POST` | `/api/jobs/{id}/pause` | Pause the schedule |
| `POST` | `/api/jobs/{id}/resume` | Resume the schedule |

An unknown id returns `404`.

## Contributing

Contributions are welcome. See [CONTRIBUTING.md](CONTRIBUTING.md) to get started. To support a new job mechanism (for example JobRunr or ShedLock), all you need is a new `JobSource` bean.

## Development

```bash
./mvnw verify -Dgpg.skip
```

`SeldonTestApplication` on the test classpath starts the panel with sample `@Scheduled`, Quartz and Batch jobs. The library is not repackaged by `spring-boot-maven-plugin`; the artifact is a plain jar.

## License

[Apache License 2.0](LICENSE)
