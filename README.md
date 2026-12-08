# SSCS - Common Library

A shared library for SSCS projects, providing utilities for interacting with CCD, Idam, and other services.

## Table of Contents
- [Background](#background)
- [Build](#build)
- [Usage](#usage)
- [Utility](#utility)
- [Azure DevOps Artifacts Integration](#Azure-DevOps-Artifacts-Integration)
- [Upgrading a consumer to 7.x (Spring Boot 4)](#upgrading-a-consumer-to-7x-spring-boot-4)

## Background

The SSCS Common Library is part of the SSCS ecosystem, offering reusable components for managing cases, authentication, and service integrations. It includes CCD domain objects, case operations, and token generation utilities.

## Build

To build the library locally:

```bash
./gradlew publishToMavenLocal
```

This will create a JAR file in the project's `build/libs` directory with the version `DEV-SNAPSHOT`. To use this locally without publishing, add the following to your `build.gradle` file:

```gradle
dependencies {
    implementation group: 'com.github.hmcts', name: 'sscs-common', version: 'DEV-SNAPSHOT'
}
```

## Usage

To use this library, configure the following properties in your `application.yaml`:

```yaml
idam:
  s2s-auth:
    totp_secret: ${IDAM.S2S-AUTH.TOTP_SECRET:AAAAAAAAAAAAAAAC}
    microservice: ${IDAM.S2S-AUTH.MICROSERVICE:sscs}
    url: ${IDAM.S2S-AUTH:http://localhost:4502}
  oauth2:
    user:
      email: ${IDAM_SSCS_SYSTEMUPDATE_USER:SSCS_SYSTEM_UPDATE}
      password: ${IDAM_SSCS_SYSTEMUPDATE_PASSWORD:SSCS_SYSTEM_UPDATE}
    client:
      id: ${IDAM_OAUTH2_CLIENT_ID:sscs}
      secret: ${IDAM_OAUTH2_CLIENT_SECRET:QM5RQQ53LZFOSIXJ}
    url: ${IDAM_URL:http://localhost:4501}
    redirectUrl: ${IDAM_SSCS_URL:https://localhost:9000/poc}
core_case_data:
  api:
    url: ${CORE_CASE_DATA_URL:http://localhost:4452}
  caseTypeId: Benefit
  jurisdictionId: SSCS
```

Dependent projects must implement the Spring annotation `@EnableScheduling` on the class defined as the `@SpringBootApplication`.

## Utility

### Panel Category Map Generation

The `PanelCategoryMapParser` utility reads data from the `JOHTier_PanelMemberComposition_1.2.csv` file, converts it into JSON, and overwrites `panel-category-map.json`. Do not manually edit `panel-category-map.json` as changes will be overwritten during regeneration.

To generate the panel category map:

```bash
./gradlew generatePanelCategoryMap
```

File locations:
- `src/main/resources/reference-data/JOHTier_PanelMemberComposition_1.2.csv`
- `src/main/resources/reference-data/panel-category-map.json`

## Azure DevOps Artifacts Integration

This library is hosted on Azure DevOps Artifacts and can be used in your project by adding the following to your `build.gradle` file:

 ```gradle
repositories {
  maven {
    url = uri('https://pkgs.dev.azure.com/hmcts/Artifacts/_packaging/hmcts-lib/maven/v1')
  }
}

 dependencies {
   implementation 'com.github.hmcts:sscs-common:LATEST_TAG'
 }
 ```

## Upgrading a consumer to 7.x (Spring Boot 4)

| Line | Branch | Spring Boot / Cloud | Jackson | HMCTS clients |
|---|---|---|---|---|
| 6.x | `master` | 3.5 / 2025.0 | 2 | ccd 5.2, idam 3.1, s2s 5.3 |
| 7.x | `spring-boot-4` | 4.2 / 2026.0 | **2 only** (2.21.x) | ccd 5.4, idam 4.0, s2s 6.1 |

Changes for both lines are made on `master` and merged forward into `spring-boot-4`; Boot-4-only changes go to `spring-boot-4`.

What a consumer must do when moving to 7.x:

1. **Spring Boot 4.2 / Spring Cloud 2026.0**, Java 21, Gradle 9.
2. **Stay on Jackson 2.** Add `org.springframework.boot:spring-boot-jackson2` (not `spring-boot-starter-json` /
   `spring-boot-starter-jackson`, which are Jackson 3 in Boot 4) and set
   `spring.http.converters.preferred-json-mapper: jackson2`. In Boot 4 the Jackson 2 version property is
   `jackson-2-bom.version`; `jackson-bom.version` now means Jackson 3.
3. **Feign:** OpenFeign 5 shares one converter list between encoders and decoders and may contain a Jackson 3
   converter. Make sure Jackson 2 handles JSON and that `StringHttpMessageConverter` stays ahead of it (String
   bodies such as CCD search queries must not be quoted). See `FeignJsonConvertersCustomizer` in
   sscs-ccd-case-migration for a tested example.
4. **IDAM:** idam-java-client 4.0.0 sends `/o/token` and `/o/userinfo` to `idam.api.url`. To keep using the OIDC
   host, set `idam.api.url: ${IDAM_OIDC_URL}`.
5. **Reference data:** set `sscs.reference-data.fail-fast: true` so start-up fails if RPC, venue or AIR data does
   not load (it uses `jakarta.annotation.PostConstruct`; Spring Framework 7 ignores `javax`).
6. **Tests:** Boot 4 removed `@MockBean`/`@SpyBean`; use `@MockitoBean`/`@MockitoSpyBean` on test-class fields.
   It also removed the listener that initialised plain Mockito `@Mock` fields in `SpringExtension` tests: add
   `@ExtendWith(MockitoExtension.class)` (or `MockitoAnnotations.openMocks`) where those tests have no Spring context.
   `wiremock-spring-boot` 3.x conflicts with Boot 4's Jetty; use 4.x.
7. **Removed from sscs-common's dependencies** (unused here; declare them yourself if you need them):
   `spring-boot-starter-actuator`, `spring-webmvc` (now `spring-web`), `javax.validation`, `javax.annotation`,
   `nimbus-jose-jwt`, `logstash-logback-encoder`, `java-logging`, `feign-form`, `junidecode`, and explicit
   `logback`/`snakeyaml` (still provided by Spring Boot). Lombok is now `compileOnly` (no longer a runtime dependency of sscs-common).

## Updating dependent repositories

Each update to this library must be reflected in all dependent projects regardless of the change. The current dependencies are:

* sscs-tribunals-case-api
* sscs-case-loader
* sscs-ccd-case-migration

Any dependant not directly required as part of the change can be updated at the point that sscs-common is released and the required dependents are updated.

Prior to releasing a new version of this library, changes can be tested in dependents across non-prod environments using the build tag that the Jenkins build produces (update the sscs-common version in the dependant build.gradle file). 

When ready to release, sscs-common should be released first and all dependants updated with the actual release version
