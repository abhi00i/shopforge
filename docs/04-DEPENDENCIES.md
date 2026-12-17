# 04 · Dependencies

## Tools you install (or use in the cloud)
| Tool | Version | Why | Where |
|---|---|---|---|
| JDK (Temurin) | 21 (LTS) | compile + run Java | office: portable zip · home: winget |
| Maven | 3.9.x | build, dependencies, tests | office: portable zip · Codespaces: preinstalled |
| VS Code | latest | editor | already on office PC |
| VS Code: Extension Pack for Java, Spring Boot Extension Pack, Docker | latest | IntelliSense, run/debug, Spring tooling | Extensions panel (Ctrl+Shift+X) |
| Docker (Desktop / Engine) | 24+ | local Postgres/Redis/RabbitMQ, Testcontainers, image build | home laptop or Codespaces |
| Git | 2.4x | version control | home laptop only (office uses browser upload) |
| PostgreSQL / Redis / RabbitMQ | 16 / 7 / 3.13 | data / cache + tokens / messaging | Docker images or free cloud plans |

## Libraries (declared in `pom.xml`; Maven downloads them)
| Library | Purpose |
|---|---|
| spring-boot-starter-web | REST controllers, JSON |
| spring-boot-starter-validation | `@Valid` request validation |
| spring-boot-starter-data-jpa (Hibernate) | database access, entities, transactions |
| spring-boot-starter-security | authentication, authorization, BCrypt |
| jjwt (api / impl / jackson) 0.12.x | create and verify JWTs |
| spring-boot-starter-data-redis + starter-cache | Redis client, `@Cacheable` |
| spring-boot-starter-amqp | RabbitMQ producer/consumer, retries |
| spring-boot-starter-actuator | `/actuator/health` for Docker/Render |
| flyway-core + flyway-database-postgresql | versioned SQL migrations |
| postgresql (JDBC driver) | connect to Postgres |
| springdoc-openapi-starter-webmvc-ui 2.8.x | Swagger UI + OpenAPI document |
| lombok | removes getter/constructor boilerplate |
| spring-boot-starter-test, spring-security-test | JUnit 5, Mockito, AssertJ, MockMvc |
| testcontainers (postgresql, rabbitmq) | real databases in tests |

Spring Boot manages the versions of everything except jjwt and springdoc, which have explicit versions in `pom.xml`.

## Maven commands
| Command | Meaning |
|---|---|
| `mvn -v` | check Maven and Java versions |
| `mvn spring-boot:run` | run the app |
| `mvn test` | unit tests only (fast, no Docker) |
| `mvn verify` | unit + integration tests (needs Docker) |
| `mvn clean package -DskipTests` | build `target/shopforge-0.1.0.jar` |
| `mvn dependency:tree` | see all transitive dependencies |
| `mvn versions:display-dependency-updates` | check for newer versions |

## Adding a dependency
Find it on https://central.sonatype.com , paste the `<dependency>` block into `pom.xml`, save; VS Code reloads automatically. Record it in this table in the same commit.
