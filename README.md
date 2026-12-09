# Book Management System Backend Agentic Development For LOLC

The REST API of the Book Manager: create, list, update and delete books (`id`, `title`, `description`, `author`, `isbn`, `price`). Spring Boot 4.2, Java 17, MySQL.

The Angular frontend lives in its own repo, `book-management-system-frontend-agentic-development`.

## Run it

You need Java 17 or later and MySQL 8.0 or later on `localhost:3306`.

```bash
DB_USERNAME=<user> DB_PASSWORD=<password> ./mvnw spring-boot:run
```

The API starts on http://localhost:8080. On first start it creates the `book_manager` database and the `books` table. Set `DB_URL` to use a different database.

## Test it

```bash
./mvnw test
```

The tests run on in-memory H2, so MySQL doesn't need to be running.

## API

| Request | Success | Errors |
|---|---|---|
| `GET /api/books` | 200, every book sorted by `id` | |
| `POST /api/books` | 201, the new book and a `Location` header | 400, 409 |
| `PUT /api/books/{id}` | 200, the updated book | 400, 404, 409 |
| `DELETE /api/books/{id}` | 204 | 400, 404 |

Request body:

```json
{
  "title": "Clean Code",
  "description": "A handbook of agile software craftsmanship.",
  "author": "Robert C. Martin",
  "isbn": "978-0-13-235088-4",
  "price": 39.99
}
```

`description` is optional. The ISBN is stored without spaces or hyphens and must be unique. Errors come back as RFC 9457 Problem Details; a validation error has an `errors` object with one message per field.

CORS allows the Angular origins in `app.cors.allowed-origins` (`http://localhost:4200` and `http://localhost:4000`).
