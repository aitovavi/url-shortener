# URL Shortener Service 🔗

A powerful URL shortening service like bit.ly with advanced features including custom short codes, click tracking, statistics, and QR code generation.

## 🚀 Technologies
- Java 17
- Spring Boot 3.5.11
- MongoDB
- Redis (caching)
- Spring Web
- Lombok
- Swagger/OpenAPI
- ZXing (QR Code generation)
- Docker

## 📋 Features
- ✅ Create short URLs with auto-generated or custom codes
- ✅ Click tracking and detailed statistics
- ✅ Redis caching for fast redirects
- ✅ URL expiration (optional)
- ✅ QR code generation for each short URL
- ✅ Statistics by day, browser, and referer
- ✅ Swagger API documentation
- ✅ URL validation and accessibility check

## 🏃 How to run locally

### Prerequisites
- Java 17
- MongoDB (port 27017)
- Redis (port 6379)

### Application properties
Configure `application.properties`:
```properties
spring.data.mongodb.host=localhost
spring.data.mongodb.port=27017
spring.data.mongodb.database=url_shortener_db
spring.data.redis.host=localhost
spring.data.redis.port=6379

## Run
bash
./mvnw spring-boot:run

🐳 Docker support

bash
# Build image
docker build -t url-shortener .

# Run container
docker run -p 3000:3000 --name url-container url-shortener
📚 API Documentation
After running, visit: http://localhost:3000/swagger-ui.html

Endpoints
text
POST   /api/urls/shorten              - Create short URL
GET    /api/urls/{shortCode}/stats    - Get URL statistics
GET    /api/urls/{shortCode}/qrcode   - Get QR code
GET    /{shortCode}                    - Redirect to original URL
📊 Example request
json
POST /api/urls/shorten
{
    "originalUrl": "https://github.com/aitovavi",
    "customShortCode": "gitvik",
    "expiresInDays": 365
}
📦 Response
json
{
    "shortCode": "gitvik",
    "originalUrl": "https://github.com/aitovavi",
    "shortUrl": "http://localhost:3000/gitvik",
    "createdAt": "2026-03-05T15:39:51",
    "expiresAt": "2027-03-05T15:39:51",
    "clickCount": 0
}
📊 Statistics response
json
{
    "shortCode": "gitvik",
    "totalClicks": 42,
    "clicksByDay": {
        "2026-03-05": 15,
        "2026-03-04": 27
    },
    "clicksByBrowser": {
        "Chrome": 30,
        "Firefox": 12
    }
}
👩‍💻 Author
Viktoriia Aitova

GitHub: @aitovavi

LinkedIn: linkedin.com/in/aitovavi 
