# CLAUDE.md — data-jpa-event-producer-spring-boot-starter

Spring Boot starter (part of the `spring-data-jpa-events` org). Annotate a JPA entity with `@EventProducer(topic = "...")` and Hibernate post-insert/update/delete hooks publish CREATED/UPDATED/DELETED JSON events to Kafka. Counterpart repo: `data-jpa-event-consumer-spring-boot-starter` (`@EventDriven`). Both share the same event JSON shape: `{action, timestamp, entity}`.

## Modules (Gradle multi-project, root name `data-jpa-event-producer`)
- `data-jpa-event-producer` — core: `EntityEventToKafkaEventHandler` (per-entity handler, sends via `KafkaTemplate<String,String>`), `jpa/listener/HibernateEventListener` (dispatches Hibernate events by entity class name), `mapper/EntityToEventMapper(+DefaultImpl)` (Jackson serialization), `mapper/EntityEvent` (`Action` enum).
- `data-jpa-event-producer-spring-boot-autoconfigure` — `@EventProducer` annotation + `DataJpaEventProducerAutoconfiguration` (scans JPA metamodel for annotated entities, registers listeners on Hibernate `EventListenerRegistry`, provides a `@Primary JpaTransactionManager`). Registered via `META-INF/spring/...AutoConfiguration.imports`.
- `data-jpa-event-producer-spring-boot-starter` — empty aggregator exposing the two modules as `api`.
- `data-jpa-event-producer-spring-boot-sample-app` — sample app + the only tests (`SampleApplicationIT`: Postgres via Testcontainers JDBC URL, `@EmbeddedKafka`, Awaitility).
- `buildSrc` — convention plugin `jpa-events.java-convention` (Java 17 toolchain, Lombok, Spotless/google-java-format 1.37.0 (does not run on JDK 17; 2.0.0 exists but not adopted), Spring Boot 4.2.1 BOM via Gradle `platform()` imports, publishing to GitHub Packages, Jackson 3 (`tools.jackson`) managed by the Boot BOM, test filter `*Test|*IT|*CT`).

## Commands
- `./gradlew build` / `./gradlew test` (CI runs both; ITs need Docker for Testcontainers; `SampleApplicationIT` runs 5 tests).
- Run Gradle on **JDK 25**: google-java-format 1.37.0 does not run on JDK 17, and versions before 1.30.0 do not run on JDK 25. CI (`gradle.yml`, `gradle-publish.yml`) uses JDK 25 (Temurin); the compile toolchain stays Java 17. When bumping the formatter, JDK or Boot version, change the consumer repo's `buildSrc` too.
- `./gradlew spotlessApply` before committing; Spotless uses `ratchetFrom 'origin/main'` so only changed files are checked.
- Release flow: squash-merge a PR to `main` (the PR title is the commit message; use conventional commits: `feat:`/`fix:` cut a release, `build:`/`ci:`/`docs:`/`chore:`/`refactor:` do not) -> the `release` job in `gradle.yml` runs `semantic-release` with a **GitHub App token** (`vars.RELEASE_APP_CLIENT_ID`, `secrets.RELEASE_APP_PRIVATE_KEY`; releases created with the default `GITHUB_TOKEN` do not trigger other workflows) -> the release triggers `gradle-publish.yml`, which builds and publishes to GitHub Packages. `gradle-publish.yml` can also be run by hand with a `tag` input. The version comes from the latest git tag (`com.palantir.git-version`) without the leading `v` (`build.gradle`).
- Transitive dependencies Dependabot cannot update (it only edits declared versions) are pinned with Gradle constraints in the convention plugin (`snappy-java`, `lz4-java`); remove them once Boot's managed Kafka ships fixed versions. Prefer Spring Boot's managed versions otherwise.

## Conventions & gotchas
- Package root: `com.github.spring.data.jpa.event.producer[...]`. Lombok is used heavily (`@Slf4j`, `@AllArgsConstructor`, `@Value`).
- Handlers are keyed by `entity.getClass().getName()`; a Hibernate proxy/subclass would not match.
- Known rough edges in current code (check before relying on them): `onPostInsert` only sends when the id is a `UUID` (other id types are silently not sent, and it keys the record by id while update/delete send without a key); extensive `log.info` and joke-y `"HIBERNATE ... LISTENERRRRRR"` debug logs; `requiresPostCommitHandling` returns `false` so events fire inside the transaction (sample enables Kafka `transaction-id-prefix` for this).
- Kafka is the only supported transport. Keep the JSON contract compatible with the consumer repo's `EntityEvent`.
- Don't create PRs/commit unless asked; develop on the assigned feature branch.
