# Real-Time Stock Portfolio Tracker

A full-stack stock portfolio simulator with live WebSocket price updates, JWT auth, and a modern dark-theme dashboard.

---

## Tech Stack

| Layer     | Technology |
|-----------|------------|
| Backend   | Java 17, Spring Boot 3.2, Spring Security, Spring WebSocket |
| Database  | MySQL 8.0 |
| Auth      | JWT (JJWT 0.11.5) |
| API Docs  | Springdoc OpenAPI (Swagger UI) |
| Frontend  | Pure HTML + CSS + Vanilla JS + Chart.js |
| DevOps    | Docker, Docker Compose |

---

## Pre-loaded Stocks

| Symbol      | Name                        | Initial Price |
|-------------|-----------------------------|---------------|
| RELIANCE    | Reliance Industries Ltd     | ₹2,500        |
| TCS         | Tata Consultancy Services   | ₹3,800        |
| INFY        | Infosys Limited             | ₹1,500        |
| HDFC        | HDFC Bank                   | ₹1,600        |
| WIPRO       | Wipro Limited               | ₹450          |
| BAJFINANCE  | Bajaj Finance               | ₹6,800        |
| MARUTI      | Maruti Suzuki India         | ₹10,500       |
| TATAMOTORS  | Tata Motors                 | ₹850          |
| ICICIBANK   | ICICI Bank                  | ₹1,100        |
| SBIN        | State Bank of India         | ₹750          |

Prices update automatically every **5 seconds** via a background thread.

---

## Quick Start — Docker (Recommended)

```bash
# Clone / enter the project root
cd stock-portfolio-tracker

# Build and start everything (MySQL + Spring Boot app)
docker-compose up --build

# Open the frontend
open frontend/index.html        # macOS
start frontend/index.html       # Windows
xdg-open frontend/index.html    # Linux
```

**First run takes ~3 minutes** (Maven downloads dependencies inside the container).

---

## Quick Start — Local (without Docker)

### Prerequisites
- Java 17+
- Maven 3.9+
- MySQL 8.0 running locally

### Steps

```bash
# 1. Create the database
mysql -u root -p -e "CREATE DATABASE IF NOT EXISTS stockdb;"

# 2. Update DB credentials in backend/src/main/resources/application.properties
#    spring.datasource.username=your_user
#    spring.datasource.password=your_password

# 3. Build and run
cd backend
mvn spring-boot:run
```

```bash
# 4. Open the frontend (in a new terminal or browser)
open ../frontend/index.html
```

---

## REST API Endpoints

| Method | Endpoint                   | Auth | Description                    |
|--------|----------------------------|------|--------------------------------|
| POST   | /api/auth/register         | No   | Register (starts with ₹1L)    |
| POST   | /api/auth/login            | No   | Login → returns JWT token      |
| GET    | /api/stocks                | Yes  | All stocks with live prices    |
| POST   | /api/portfolio/buy         | Yes  | Buy shares                     |
| POST   | /api/portfolio/sell        | Yes  | Sell shares                    |
| GET    | /api/portfolio             | Yes  | Holdings with live P&L         |
| GET    | /api/portfolio/history     | Yes  | Transaction history            |
| GET    | /api/portfolio/stats       | Yes  | Invested / Value / P&L summary |

### Swagger UI
```
http://localhost:8080/swagger-ui.html
```

---

## WebSocket — Live Prices

**Endpoint:** `ws://localhost:8080/ws/prices`

Prices broadcast automatically every 5 seconds. No authentication required for the WS connection.

### Message Format

```json
{
  "type": "PRICE_UPDATE",
  "stocks": [
    {
      "symbol": "RELIANCE",
      "name": "Reliance Industries Ltd",
      "currentPrice": 2512.35,
      "change": 12.35,
      "changePercent": 0.49
    }
  ]
}
```

### Test in Browser Console

```javascript
// Open http://localhost:8080 (or just open the browser console on any page)
const ws = new WebSocket('ws://localhost:8080/ws/prices');
ws.onopen = () => console.log('✅ Connected');
ws.onmessage = (e) => {
  const data = JSON.parse(e.data);
  console.table(data.stocks.map(s =>
    ({ symbol: s.symbol, price: s.currentPrice, change: s.changePercent + '%' })
  ));
};
ws.onclose = () => console.log('❌ Disconnected');
```

### Test with wscat (CLI)

```bash
npm install -g wscat
wscat -c ws://localhost:8080/ws/prices
```

---

## Example API Calls (curl)

```bash
# Register
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"username":"trader1","email":"trader1@test.com","password":"secret123"}'

# Login
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"trader1","password":"secret123"}' | python -c "import sys,json;print(json.load(sys.stdin)['token'])")

# Get stocks
curl http://localhost:8080/api/stocks -H "Authorization: Bearer $TOKEN"

# Buy 5 shares of RELIANCE
curl -X POST http://localhost:8080/api/portfolio/buy \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"symbol":"RELIANCE","quantity":5}'

# Portfolio P&L
curl http://localhost:8080/api/portfolio -H "Authorization: Bearer $TOKEN"

# Stats
curl http://localhost:8080/api/portfolio/stats -H "Authorization: Bearer $TOKEN"
```

---

## Project Structure

```
stock-portfolio-tracker/
├── backend/
│   ├── src/main/java/com/portfolio/
│   │   ├── StockPortfolioApplication.java   # @EnableScheduling
│   │   ├── config/
│   │   │   ├── SecurityConfig.java          # JWT + CORS
│   │   │   └── WebSocketConfig.java         # WS handler registration
│   │   ├── controller/
│   │   │   ├── AuthController.java
│   │   │   ├── StockController.java
│   │   │   └── PortfolioController.java
│   │   ├── dto/                             # Request/Response DTOs
│   │   ├── entity/                          # JPA entities
│   │   ├── exception/                       # GlobalExceptionHandler
│   │   ├── repository/                      # Spring Data JPA repos
│   │   ├── security/                        # JWT filter + provider
│   │   ├── service/
│   │   │   ├── AuthService.java
│   │   │   ├── StockService.java            # @PostConstruct stock init
│   │   │   ├── PortfolioService.java
│   │   │   └── PriceSimulatorService.java   # @Scheduled price updates
│   │   └── websocket/
│   │       └── PriceWebSocketHandler.java   # Manages WS sessions
│   ├── Dockerfile
│   └── pom.xml
├── frontend/
│   └── index.html                           # Complete SPA (no framework)
├── docker-compose.yml
└── README.md
```

---

## Frontend Features

- **Login / Register** with validation and error messages
- **Live ticker bar** — all 10 stocks with price flash on update
- **Stats cards** — Total Invested, Current Value, P&L (updates every 5s)
- **Portfolio table** — holdings with live P&L calculation
- **Quick Trade** — buy/sell with cost estimate before confirming
- **Portfolio value chart** — rolling 60-point line chart (Chart.js)
- **Transaction history** — full table with buy/sell badges
- **Auto-reconnect WebSocket** — retries every 3 seconds on disconnect
- **JWT persistence** — token stored in localStorage, session survives refresh

---

## Troubleshooting

| Problem | Solution |
|---------|----------|
| `Connection refused` on port 8080 | Wait for Spring Boot to fully start (~30s) |
| MySQL connection error | Ensure MySQL is running; check credentials in `application.properties` |
| Docker build slow on first run | Maven downloads ~200MB of dependencies; subsequent builds use cache |
| CORS error in browser | Backend serves CORS headers for all origins; open `frontend/index.html` directly as a file |
| `The JWT key is too small` | The secret in `application.properties` must be ≥ 32 characters (already set correctly) |
