# Simple URL Shortener (CodeAlpha Task 1)

Spring Boot REST API with a lightweight built-in web UI that shortens valid HTTP/HTTPS URLs into unique Base62 short codes stored in PostgreSQL and redirects short links back to their original URLs.

## Tech Stack
- Java 21, Spring Boot 3.5.16
- Spring Web, Bean Validation, Spring Data JPA
- PostgreSQL (runtime) & H2 PostgreSQL mode (automated tests)
- Static HTML/CSS/JS frontend served at `/`
- JUnit 5, Spring Boot Test (`MockMvc`), Mockito

## Configuration

Copy `.env.example` or export environment variables before running locally:

```powershell
$env:SERVER_PORT="8081"
$env:DB_URL="jdbc:postgresql://localhost:5432/url_shortener_db"
$env:DB_USERNAME="postgres"
$env:DB_PASSWORD="replace_with_local_postgres_password"
$env:APP_BASE_URL="http://localhost:8081"
```

Create the local PostgreSQL database first:

```sql
CREATE DATABASE url_shortener_db;
```

## Run & Test

```powershell
# Run automated tests
.\mvnw.cmd test

# Start the application (default port: 8081)
.\mvnw.cmd spring-boot:run
```

Once running, open **http://localhost:8081/** in your browser to shorten URLs, copy short links, and inspect short codes from the web UI.

## API Endpoints

| Method | Path | Description | Status Codes |
| --- | --- | --- | --- |
| `GET` | `/` | Built-in web frontend | `200` |
| `POST` | `/api/urls` | Create a short URL from an HTTP/HTTPS URL | `201`, `400`, `503` |
| `GET` | `/{shortCode}` | Redirect to the original URL (`Location` header) | `302`, `404` |
| `GET` | `/api/urls/{shortCode}` | Retrieve metadata for a short code | `200`, `404` |

### Example Request & Response

```bash
curl -X POST http://localhost:8081/api/urls \
  -H "Content-Type: application/json" \
  -d '{"url":"https://example.com/docs/spring-boot?section=jpa"}'
```

```json
{
  "shortCode": "aB3xY9z",
  "shortUrl": "http://localhost:8081/aB3xY9z",
  "originalUrl": "https://example.com/docs/spring-boot?section=jpa",
  "createdAt": "2026-12-13T04:30:00Z"
}
```

```bash
curl -i http://localhost:8081/aB3xY9z
# HTTP/1.1 302 Found
# Location: https://example.com/docs/spring-boot?section=jpa
```
