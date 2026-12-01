# Spring Boot URL Shortener

A small URL shortener REST API built with Spring Boot. It turns long URLs into short
6-character codes and redirects visitors to the original destination while counting visits.

## Features

- Shorten a URL (`POST /api/urls`)
- Resolve / redirect a short code (`GET /{shortCode}`)
- View stats for a short code (`GET /api/urls/{shortCode}`)
- Auto-normalizes URLs missing a scheme (prepends `https://`)
- Rejects anything that is not a valid `http`/`https` URL with a host
- In-memory H2 database with the H2 console enabled
- Bean Validation on input

## Tech Stack

- Java 17
- Spring Boot (Web MVC, Data JPA, Validation)
- H2 (in-memory database)

## Running

```bash
./mvnw spring-boot:run
```

The app starts on http://localhost:8080. H2 console: http://localhost:8080/h2-console
(user `sa`, empty password). The database name is generated on each start, so copy the
JDBC URL from the startup log line `H2 console available at '/h2-console'. Database
available at 'jdbc:h2:mem:...'`.

## API

| Method | Path                  | Description                          |
|--------|-----------------------|--------------------------------------|
| POST   | `/api/urls`           | Create a short link                  |
| GET    | `/{shortCode}`        | Redirect to the original URL         |
| GET    | `/api/urls/{shortCode}` | Get stats for a short code         |

### Example

```bash
curl -X POST http://localhost:8080/api/urls \
  -H "Content-Type: application/json" \
  -d '{"originalUrl": "https://spring.io/projects/spring-boot"}'
```

Response:

```json
{
  "id": 1,
  "shortCode": "aB3xY9",
  "originalUrl": "https://spring.io/projects/spring-boot",
  "shortUrl": "http://localhost:8080/aB3xY9",
  "createdAt": "2026-11-24T18:00:00Z",
  "visitCount": 0
}
```

### Errors

Errors are returned as RFC 7807 `ProblemDetail` JSON:

- `400` for a blank or over-long `originalUrl` (with an `errors` object naming the field),
  or for a URL that is not a valid `http`/`https` link (including one that exceeds 2048
  characters once `https://` is prepended)
- `404` for an unknown short code, on both `/{shortCode}` and `/api/urls/{shortCode}`
