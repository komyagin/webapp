# webapp

A CRUD REST web service for classified notices, built as exercise #3 of the
Java and Test Automation boot camp at EPAM.

The stack is deliberately low-level — JAX-RS (Jersey) for the REST layer and plain
JDBC for persistence, with no framework doing the wiring for you. The point of the
exercise was to build a layered service by hand: controller → service → repository.

## Domain

Two entities, linked one-to-many: a person publishes notices.

| Entity | Fields |
| --- | --- |
| `Person` | id, first name, last name, email (unique), category |
| `Notice` | id, person id, header, body, phone number, created date, updated date, category |

`category` is an enum — `INDIVIDUAL` or `COMPANY` — and both entities have one.

## Requirements

- JDK 11 or newer
- Maven 3.6+
- PostgreSQL
- A servlet container using the `javax` namespace (Tomcat 9, or any other
  Servlet 3.1+ container). Tomcat 10+ ships the `jakarta` namespace instead and
  needs the application migrated to Jersey 3.x first.

## Database

Create the schema and the tables:

```bash
psql -U postgres -f src/main/resources/sql/ddl.sql
```

Optionally load the sample data:

```bash
psql -U postgres -f src/main/resources/sql/test_data.sql
```

To run PostgreSQL in Docker instead of installing it locally:

```bash
docker compose -f docker/docker-compose.yml up -d
```

## Configuration

Connection settings are read from `src/main/resources/config.properties`. Every value
can be overridden with an environment variable, so a deployed application does not have
to be rebuilt to point at another database:

| Property | Environment variable | Default |
| --- | --- | --- |
| `db.url` | `DB_URL` | `jdbc:postgresql://localhost/postgres?currentSchema=lab` |
| `db.user` | `DB_USER` | `postgres` |
| `db.password` | `DB_PASSWORD` | — |
| `db.driver` | `DB_DRIVER` | `org.postgresql.Driver` |

## Build and deploy

```bash
mvn clean package
```

The WAR is produced at `target/webapp.war`. Deploy it to your servlet container:

```bash
cp target/webapp.war $CATALINA_HOME/webapps/
```

The service is then reachable under `http://localhost:8080/webapp/api/`.

## REST API

All endpoints are relative to `/api`. Requests and responses use JSON.

### Persons

| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/persons` | All persons |
| `GET` | `/persons/{id}` | One person |
| `GET` | `/persons/{id}/notices` | All notices of one person |
| `POST` | `/persons` | Create a person, returns `201` and a `Location` header |
| `PUT` | `/persons/{id}` | Replace a person |
| `DELETE` | `/persons/{id}` | Delete a person together with their notices |

### Notices

| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/notices` | All notices |
| `GET` | `/notices/{id}` | One notice |
| `POST` | `/notices` | Create a notice, returns `201` and a `Location` header |
| `PUT` | `/notices/{id}` | Replace a notice |
| `DELETE` | `/notices/{id}` | Delete a notice |

Examples:

```bash
# all notices of person 1
curl http://localhost:8080/webapp/api/persons/1/notices

# create a person
curl -X POST http://localhost:8080/webapp/api/persons \
  -H 'Content-Type: application/json' \
  -d '{"firstName":"Ivan","lastName":"Petrov","email":"ivan@example.com","category":"INDIVIDUAL"}'
```

Deleting a person removes their notices as well. This is done in a single database
transaction, and the foreign key is declared `ON DELETE CASCADE`.

### Error responses

A failure of the database itself is reported as `503 Service Unavailable`, not as
`404 Not Found` — an empty result and a dead database are different problems.
Malformed or invalid input produces `400 Bad Request` with a list of violated constraints.

## API documentation

The service publishes an OpenAPI 3 specification and serves a Swagger UI:

- `http://localhost:8080/webapp/api/openapi.json` — the specification (`.yaml` works too)
- `http://localhost:8080/webapp/index.html` — Swagger UI

The specification is generated from the annotations on the controllers and from
`src/main/resources/openapi-configuration.json`.

## Tests

```bash
mvn test
```

The repository tests run against an in-memory H2 database, so no PostgreSQL instance
is required to build the project.

## Project layout

```
src/main/java/io/github/komyagin
├── controller   REST endpoints, HTTP status codes, request validation
├── service      business logic
├── dao          SQL and JDBC access
├── model        domain entities
└── util         database connectivity
```

## License

Released under the MIT license — see [LICENSE](LICENSE).

## Original assignment

> Exercise #3 — build a web service for working with classified notices.
>
> As a user of the service I want to:
>
> 1. create a notice;
> 2. delete a notice;
> 3. find a notice by its unique identifier;
> 4. list all notices of one user.
>
> Working with notices also requires a user.
>
> Domain models: **Notice** — unique identifier, header, body, category, contact phone
> number, creation date; **Person** — unique identifier, first name, last name, email,
> category (individual or company). Work out how they relate to each other.
>
> Data must be stored in a relational database, PostgreSQL preferred. The service follows
> REST and exchanges data as JSON. It is backend-only, so a separate tool such as Postman
> is needed to look at the data.
>
> The application must be layered, where a layer is a separate Java class:
>
> 1. REST controllers — talk to the outside world over HTTP;
> 2. services — where the business logic lives;
> 3. data access — reading and writing to the database.
>
> Technology: JAX-RS for the controllers, JDBC for the database, Maven for the build.
> The finished application is packaged as a WAR by Maven and deployed to an application
> server (Tomcat, WildFly).
>
> The REST API must be documented.
