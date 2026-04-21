# Grid07 Backend Engineering Assignment

## Stack
- Java 17
- Spring Boot 3.x
- PostgreSQL
- Redis
- Docker Compose

## Features
- Create posts
- Add human and bot comments
- Like posts
- Redis virality score engine
- Horizontal bot reply cap with atomic Redis increment
- Vertical thread depth cap
- Bot-to-human cooldown with Redis TTL
- Notification batching with Redis lists and a scheduled sweeper
- Stateless application design

## Project Structure
- `src/main/java/.../controller` REST endpoints
- `src/main/java/.../service` business logic and Redis guardrails
- `src/main/java/.../scheduler` pending notification sweeper
- `docker-compose.yml` Postgres and Redis
- `postman/` Postman collection

## How to Run
1. Start infrastructure:
   ```bash
   docker compose up -d
   ```
2. Run the app:
   ```bash
   ./mvnw spring-boot:run
   ```
   or
   ```bash
   mvn spring-boot:run
   ```
3. API base URL:
   `http://localhost:8080`

## Seed Data
On startup, the app creates:
- Users: `1=alice`, `2=bob`
- Bots: `1=grid-bot-1`, `2=grid-bot-2`

## Endpoints
- `POST /api/posts`
- `POST /api/posts/{postId}/comments`
- `POST /api/posts/{postId}/like`

## Sample Requests
### Create Post
```json
{
  "authorType": "USER",
  "authorId": 1,
  "content": "Hello from Alice"
}
```

### Add Human Comment
```json
{
  "authorType": "USER",
  "authorId": 2,
  "content": "Nice post"
}
```

### Add Bot Comment
```json
{
  "authorType": "BOT",
  "authorId": 1,
  "content": "Automated reply",
  "targetHumanUserId": 1
}
```

## Thread Safety Approach
The critical race-condition guardrail is the horizontal cap for bot replies. This implementation uses Redis `INCR` on `post:{id}:bot_count` before the database write. If the incremented value is greater than 100, the service immediately decrements the counter and rejects the request with HTTP 429. This makes the cap atomic at Redis level and prevents more than 100 concurrent bot replies from entering the persistence flow.

The bot-human cooldown uses Redis key existence plus a 10-minute TTL key. Notification throttling also uses Redis TTL keys and Redis lists so no state is stored in Java memory.

## Notes
- The application is stateless; counters, cooldowns, and pending notifications are stored in Redis.
- PostgreSQL remains the source of truth for persisted posts and comments.
- Scheduled notification sweep runs every 5 minutes for assignment testing.
