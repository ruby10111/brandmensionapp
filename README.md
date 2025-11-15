# Brand Mention Tracker - Spring Boot Backend


## Quickstart
1. Ensure a MongoDB instance is running. You can use MongoDB Atlas; set `MONGODB_URI` env var or edit `application.properties`.
2. Build the project:
```bash
mvn clean package
```
3. Run:
```bash
java -jar target/brand-tracker-backend-0.0.1-SNAPSHOT.jar
```
4. Test endpoints with Postman:
- POST /api/mentions (body: MentionDto JSON)
- GET /api/mentions/{brand}?limit=50
- GET /api/stream (open as SSE client)
- GET /admin/dump


## Example POST payload
```json
{
"brand": "AcmeCo",
"source": "twitter",
"author": "user123",
"content": "I love the new AcmeCo product, it's amazing and the price is great!",
"timestamp": "2025-11-15T10:15:30Z"
}
```


## Notes & next steps
- Sentiment and topic extraction are simple rule-based implementations to get you started. Replace with ML models (HuggingFace, AWS Comprehend, Google NL API) for production.
- Add authentication, ingestion connectors (Twitter API, RSS scrapers, webhooks), batching, deduplication, and rate limiting.
- Consider using Kafka or RabbitMQ for ingestion at scale and a stream processing layer for near-real-time analytics.
```


---


End of project files.