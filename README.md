<p align="center">
  <img src="https://img.shields.io/github/actions/workflow/status/your-username/smart-stock-analyzer/ci.yml?style=for-the-badge&logo=githubactions&logoColor=white" alt="CI Status" />
  <img src="https://img.shields.io/badge/Spring%20Boot-3.2.3-brightgreen?style=for-the-badge&logo=springboot" />
  <img src="https://img.shields.io/badge/Java-17+-orange?style=for-the-badge&logo=openjdk" />
  <img src="https://img.shields.io/badge/MySQL-8.0-blue?style=for-the-badge&logo=mysql&logoColor=white" />
  <img src="https://img.shields.io/badge/Redis-7.0-red?style=for-the-badge&logo=redis&logoColor=white" />
  <img src="https://img.shields.io/badge/Docker-Ready-2496ED?style=for-the-badge&logo=docker&logoColor=white" />
  <img src="https://img.shields.io/badge/Tests-45%20Passing-success?style=for-the-badge&logo=junit5" />
  <img src="https://img.shields.io/badge/License-MIT-yellow?style=for-the-badge" />
</p>

<h1 align="center">📈 Smart Stock Market Analyzer API</h1>

<p align="center">
  <strong>Production-grade Spring Boot REST API for real-time stock technical analysis.</strong><br/>
  Automated BUY / SELL / HOLD signals powered by RSI, MACD, SMA and EMA indicators.
</p>

---

## 📋 Table of Contents

- [Overview](#overview)
- [Features](#features)
- [Tech Stack](#tech-stack)
- [Architecture](#architecture)
- [Project Structure](#project-structure)
- [Quick Start — Docker](#quick-start--docker)
- [Local Development Setup](#local-development-setup)
- [Environment Variables](#environment-variables)
- [API Documentation](#api-documentation)
- [Example curl Commands](#example-curl-commands)
- [Running Tests](#running-tests)
- [GitHub Release](#github-release)

---

## Overview

Smart Stock Market Analyzer is a **RESTful backend API** that fetches live stock data, calculates technical indicators, and generates intelligent trading signals. It combines JWT-secured user accounts, per-user watchlists, RSI/MACD/SMA/EMA analysis, and Redis-powered caching for fast repeated queries.

> Built as an internship project to demonstrate production-level Spring Boot engineering: layered architecture, comprehensive testing, containerization, and Swagger documentation.

---

## Features

| Feature | Details |
|---------|---------|
| 🔐 **JWT Authentication** | Stateless register/login with BCrypt-hashed passwords |
| 📊 **Technical Analysis** | RSI (14), MACD (12/26/9), SMA (20/50), EMA (12/26) |
| 🤖 **Trading Signals** | Automated BUY / SELL / HOLD with STRONG / MODERATE / WEAK strength rating |
| 📋 **Watchlist** | Per-user watchlist with live signal polling |
| 🔔 **Alerts** | RSI overbought/oversold & MACD crossover push alerts |
| ⚡ **Redis Caching** | TTL-based caching (5 min stock data, 5 min analysis, 15 min history) |
| ⏰ **Auto Refresh** | Market-hours scheduler refreshes watchlisted stocks every 15 min |
| 📖 **Swagger UI** | Full interactive API docs with JWT authorization |
| 🐳 **Docker Ready** | Multi-stage Dockerfile + docker-compose (MySQL + Redis + App) |
| 🧪 **Testing** | 45 tests — unit (Mockito) + WebMvcTest slice tests |
| 📊 **Actuator** | `/actuator/health`, `/actuator/metrics`, `/actuator/caches` |
| 📑 **Pagination** | Paginated stock history endpoint |

---

## Tech Stack

| Layer | Technology |
|-------|-----------|
| **Language** | Java 17+ |
| **Framework** | Spring Boot 3.2.3 |
| **Security** | Spring Security 6 + JWT (jjwt 0.12) |
| **Database** | MySQL 8.0 (JPA / Hibernate) |
| **Cache** | Redis 7 (Spring Cache + Lettuce) |
| **API Docs** | SpringDoc OpenAPI 3 (Swagger UI) |
| **Monitoring** | Spring Boot Actuator |
| **Build** | Apache Maven 3.8+ |
| **Testing** | JUnit 5, Mockito, Spring Boot Test, H2 (in-mem) |
| **Container** | Docker, Docker Compose |
| **Stock Data** | Yahoo Finance API / Alpha Vantage API |

---

## Architecture

```
┌────────────────────────────────────────────────────────────────┐
│                        Client (REST)                           │
│           Swagger UI / curl / Postman / Frontend               │
└──────────────────────────┬─────────────────────────────────────┘
                           │ HTTPS + Bearer JWT
┌──────────────────────────▼─────────────────────────────────────┐
│                   Spring Boot Application                       │
│                                                                │
│  ┌──────────────────┐   ┌──────────────────────────────────┐  │
│  │ JwtAuthentication│   │    GlobalExceptionHandler        │  │
│  │     Filter       │   │    (ApiResponse error wrapper)   │  │
│  └────────┬─────────┘   └──────────────────────────────────┘  │
│           │                                                    │
│  ┌────────▼──────────────────────────────────────────────┐    │
│  │                 Controller Layer                        │    │
│  │  AuthController  StockController  AnalysisController  │    │
│  │  WatchlistController              AlertController      │    │
│  └────────┬──────────────────────────────────────────────┘    │
│           │                                                    │
│  ┌────────▼──────────────────────────────────────────────┐    │
│  │                  Service Layer                          │    │
│  │  AuthService       StockService   SignalEngineService  │    │
│  │  WatchlistService  AlertService   TechnicalIndicator   │    │
│  │  StockDataFetcherService          CustomUserDetails    │    │
│  └────────┬─────────────────────────┬───────────────────┘    │
│           │                         │                          │
│  ┌────────▼────────┐      ┌─────────▼──────────────────┐     │
│  │  Redis Cache    │      │    Repository Layer         │     │
│  │  (Lettuce)      │      │    JPA / Hibernate / MySQL  │     │
│  │  5-min TTL      │      └────────────────────────────┘     │
│  └─────────────────┘                                          │
│                                                               │
│  ┌────────────────────────────────────────────────────────┐  │
│  │              External Stock APIs                        │  │
│  │  Yahoo Finance (free, no key)  /  Alpha Vantage        │  │
│  └────────────────────────────────────────────────────────┘  │
└────────────────────────────────────────────────────────────────┘
```

---

## Project Structure

```
src/main/java/com/smartstock/analyzer/
├── SmartStockAnalyzerApplication.java     # Entry point (@SpringBootApplication)
│
├── config/
│   ├── AppConfig.java                     # RestTemplate, ObjectMapper beans
│   ├── OpenApiConfig.java                 # Swagger / OpenAPI 3 config
│   ├── RedisConfig.java                   # Redis CacheManager (5-min TTL, @Profile "!test")
│   └── SecurityConfig.java               # JWT filter chain, CORS, public routes
│
├── controller/
│   ├── AuthController.java                # POST /api/auth/register, /login
│   ├── StockController.java               # GET/POST /api/stocks/**
│   ├── AnalysisController.java            # GET /api/analysis/**
│   ├── WatchlistController.java           # GET/POST/DELETE /api/watchlist/**
│   └── AlertController.java              # GET/POST /api/alerts/**
│
├── service/
│   ├── AuthService.java                   # Registration, login, token issuing
│   ├── StockService.java                  # Stock CRUD + history
│   ├── SignalEngineService.java           # Full analysis + BUY/SELL/HOLD engine
│   ├── TechnicalIndicatorService.java     # RSI, MACD, SMA, EMA calculations
│   ├── StockDataFetcherService.java       # Yahoo Finance / Alpha Vantage client
│   ├── WatchlistService.java              # Watchlist management
│   ├── AlertService.java                  # Alert generation & retrieval
│   └── CustomUserDetailsService.java     # Spring Security UserDetailsService
│
├── repository/
│   ├── UserRepository.java
│   ├── StockRepository.java
│   ├── StockHistoryRepository.java
│   ├── SignalRepository.java
│   ├── WatchlistRepository.java
│   └── AlertRepository.java
│
├── model/                                 # JPA entities
│   ├── User.java, Stock.java, StockHistory.java
│   ├── Signal.java, Watchlist.java, Alert.java
│
├── dto/                                   # Request/Response DTOs
│   ├── ApiResponse.java                   # Generic wrapper {success, data, message, timestamp}
│   ├── AnalysisDto.java, SignalDto.java
│   ├── AuthResponse.java, LoginRequest.java, RegisterRequest.java
│   ├── StockDto.java, WatchlistDto.java, WatchlistRequest.java
│
├── security/
│   ├── JwtTokenProvider.java              # Token creation & validation
│   └── JwtAuthenticationFilter.java      # Per-request JWT extraction
│
├── scheduler/
│   └── MarketDataScheduler.java          # @Scheduled refresh every 15 min (market hours)
│
└── exception/
    └── GlobalExceptionHandler.java        # @RestControllerAdvice → ApiResponse errors

src/main/resources/
├── application.yml                        # All config; sensitive values from env vars
└── data.sql                              # Sample stocks + demo users (idempotent)

src/test/java/com/smartstock/analyzer/
├── config/TestSecurityConfig.java
├── controller/
│   ├── AuthControllerTest.java
│   ├── StockControllerTest.java
│   └── AnalysisControllerTest.java
└── service/
    ├── TechnicalIndicatorServiceTest.java
    ├── WatchlistServiceTest.java
    └── AlertServiceTest.java
```

---

## Quick Start — Docker

> **Prerequisites:** [Docker Desktop](https://www.docker.com/products/docker-desktop/) installed and running.

```bash
# 1. Clone the repo
git clone https://github.com/your-username/smart-stock-analyzer.git
cd smart-stock-analyzer

# 2. Create your environment file
cp .env.example .env
# ⚠️  Edit .env — at minimum change JWT_SECRET and DB passwords

# 3. Start everything (MySQL + Redis + Spring Boot)
docker-compose up --build

# 4. Wait ~60 seconds for the app to boot, then open:
open http://localhost:8080/swagger-ui.html
```

**Service URLs after startup:**

| Service | URL |
|---------|-----|
| **Swagger UI** | http://localhost:8080/swagger-ui.html |
| **Health Check** | http://localhost:8080/actuator/health |
| **API Docs JSON** | http://localhost:8080/api-docs |
| **MySQL** | `localhost:3306` (user/pass from `.env`) |
| **Redis** | `localhost:6379` |

---

## Local Development Setup

### Prerequisites

- **Java 17+** (tested with Java 22)
- **MySQL 8.0** running locally
- **Redis** running locally (`brew install redis && brew services start redis`)
- **Maven 3.8+**

### Steps

```bash
# 1. Clone
git clone https://github.com/your-username/smart-stock-analyzer.git
cd "smart-stock-analyzer"

# 2. Create MySQL database
mysql -u root -p -e "CREATE DATABASE smart_stock_db;"

# 3. Copy and configure environment
cp .env.example .env
# Edit .env with your local MySQL password and desired JWT_SECRET

# 4. Export environment variables (or let Spring use defaults in application.yml)
export SPRING_DATASOURCE_PASSWORD=your_password
export JWT_SECRET=your-very-long-secret-key-at-least-32-chars

# 5. Run
mvn spring-boot:run

# Or if using Java 22:
JAVA_HOME=$(/usr/libexec/java_home -v 22) mvn spring-boot:run
```

**Application starts on:** `http://localhost:8080`  
**Swagger UI:** `http://localhost:8080/swagger-ui.html`

---

## Environment Variables

| Variable | Default (development) | Description |
|----------|-----------------------|-------------|
| `SPRING_DATASOURCE_URL` | `jdbc:mysql://localhost:3306/smart_stock_db?...` | MySQL JDBC URL |
| `SPRING_DATASOURCE_USERNAME` | `root` | MySQL username |
| `SPRING_DATASOURCE_PASSWORD` | `your_mysql_password` | MySQL password **⚠️ change!** |
| `REDIS_HOST` | `localhost` | Redis hostname |
| `REDIS_PORT` | `6379` | Redis port |
| `REDIS_PASSWORD` | *(empty)* | Redis password (optional) |
| `JWT_SECRET` | placeholder | **Must be 256-bit+ random string ⚠️** |
| `STOCK_API_PROVIDER` | `yahoo-finance` | `yahoo-finance` or `alpha-vantage` |
| `ALPHA_VANTAGE_API_KEY` | `demo` | Free key from [alphavantage.co](https://www.alphavantage.co/support/#api-key) |
| `SERVER_PORT` | `8080` | HTTP port |
| `SCHEDULER_ENABLED` | `true` | Enable/disable market data scheduler |

> **Copy `.env.example` → `.env`** and populate before running. Never commit `.env` to git.

---

## API Documentation

Full interactive documentation is available via Swagger UI at **`http://localhost:8080/swagger-ui.html`**.

*(Add a screenshot of your Swagger UI here:)*
![Swagger UI Screenshot](https://raw.githubusercontent.com/swagger-api/swagger-ui/master/dist/favicon-32x32.png "Swagger UI")

All protected endpoints require the `Authorization: Bearer <token>` header.

### Auth Endpoints (Public)

| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/api/auth/register` | Create a new account |
| `POST` | `/api/auth/login` | Login and receive JWT token |

### Stock Endpoints 🔒

| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/api/stocks` | List all tracked stocks |
| `GET` | `/api/stocks/{symbol}` | Get stock info (cached 5 min) |
| `POST` | `/api/stocks/{symbol}/refresh` | Force-refresh from external API |
| `POST` | `/api/stocks/{symbol}/history/fetch` | Fetch historical data |
| `GET` | `/api/stocks/{symbol}/history` | Paginated history (30 bars/page) |

### Analysis Endpoints 🔒

| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/api/analysis/{symbol}` | Full RSI+MACD+SMA+EMA → BUY/SELL/HOLD |
| `GET` | `/api/analysis/{symbol}/signal` | Latest cached signal |
| `GET` | `/api/analysis/{symbol}/signals` | Full signal history |

### Watchlist Endpoints 🔒

| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/api/watchlist` | Get user's watchlist |
| `POST` | `/api/watchlist` | Add stock to watchlist |
| `DELETE` | `/api/watchlist/{symbol}` | Remove from watchlist |

### Alert Endpoints 🔒

| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/api/alerts` | View user's alerts |
| `POST` | `/api/alerts/check` | Trigger manual alert scan |

### Actuator (Public)

| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/actuator/health` | Service health + DB + Redis status |
| `GET` | `/actuator/metrics` | JVM / HTTP metrics |
| `GET` | `/actuator/caches` | Cache statistics |

---

## Example curl Commands

### 1. Register a new user

```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "johndoe",
    "email":    "john@example.com",
    "password": "Password123!"
  }'
```

**Response:**
```json
{
  "success": true,
  "data": {
    "token":     "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "tokenType": "Bearer",
    "expiresIn": 86400000,
    "username":  "johndoe",
    "email":     "john@example.com"
  },
  "message": "Registration successful",
  "timestamp": "2026-03-06T10:00:00Z"
}
```

### 2. Login

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"usernameOrEmail": "johndoe", "password": "Password123!"}'

# Save the token:
TOKEN="eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
```

### 3. Get full stock analysis (BUY / SELL / HOLD)

```bash
curl http://localhost:8080/api/analysis/AAPL \
  -H "Authorization: Bearer $TOKEN"
```

**Response:**
```json
{
  "success": true,
  "data": {
    "symbol":         "AAPL",
    "currentPrice":   185.50,
    "rsi":            52.34,
    "rsiSignal":      "NEUTRAL",
    "macd":           1.234,
    "macdSignal":     0.987,
    "macdHistogram":  0.247,
    "macdTrend":      "BULLISH",
    "sma20":          183.20,
    "sma50":          179.80,
    "smaTrend":       "UPTREND",
    "ema12":          184.50,
    "ema26":          181.90,
    "emaTrend":       "BULLISH",
    "overallSignal":  "BUY",
    "signalStrength": "MODERATE",
    "reasoning":      "SMA20 > SMA50 → uptrend; MACD bullish crossover; EMA12 > EMA26",
    "analysisTime":   "2026-03-06T10:00:00Z"
  },
  "message": "Analysis complete — signal: BUY",
  "timestamp": "2026-03-06T10:00:00Z"
}
```

### 4. Add stock to watchlist

```bash
curl -X POST http://localhost:8080/api/watchlist \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"symbol": "TSLA", "alertEnabled": true, "rsiAlertThreshold": 70}'
```

### 5. List all stocks

```bash
curl http://localhost:8080/api/stocks \
  -H "Authorization: Bearer $TOKEN"
```

### 6. Get paginated price history

```bash
curl "http://localhost:8080/api/stocks/AAPL/history?days=90&page=0&size=30" \
  -H "Authorization: Bearer $TOKEN"
```

### 7. Health check (no auth)

```bash
curl http://localhost:8080/actuator/health
# → {"status":"UP","components":{"db":{"status":"UP"},"redis":{"status":"UP"}}}
```

---

## Running Tests

Tests use **H2 in-memory database** and **simple in-memory cache** — no MySQL or Redis required.

```bash
# Run all 45 tests
mvn test

# Run with coverage report
mvn verify
# → open target/site/jacoco/index.html

# Run specific test class
mvn test -Dtest=TechnicalIndicatorServiceTest

# Run with Java 22 (if JAVA_HOME not set to 17):
JAVA_HOME=$(/usr/libexec/java_home -v 22) mvn test
```

**Test summary:**

| Class | Count | Type |
|-------|-------|------|
| `TechnicalIndicatorServiceTest` | 14 | Unit — pure math |
| `WatchlistServiceTest` | 5 | Unit — Mockito |
| `AlertServiceTest` | 5 | Unit — Mockito |
| `AuthControllerTest` | 7 | WebMvcTest |
| `StockControllerTest` | 7 | WebMvcTest |
| `AnalysisControllerTest` | 7 | WebMvcTest |
| **Total** | **45** | **All passing ✅** |

---

## Technical Indicators — How They Work

### RSI (Relative Strength Index)
- **Period:** 14 days (Wilder's smoothing)
- `RSI < 30` → **Oversold** → bullish signal
- `RSI > 70` → **Overbought** → bearish signal

### MACD
- Fast EMA: **12** | Slow EMA: **26** | Signal line EMA: **9**
- `MACD > Signal line` → **Bullish crossover**
- `MACD < Signal line` → **Bearish crossover**

### SMA / EMA
- SMA periods: **20** (short-term) and **50** (long-term)
- `SMA20 > SMA50` → Uptrend
- EMA periods: **12** and **26**

### Signal Scoring Engine
The `SignalEngineService` awards points for each bullish/bearish indicator:
- **≥ 70% bullish** → **BUY** (STRONG if 6+ points)
- **≤ 30% bullish** → **SELL**
- Otherwise → **HOLD**

---

## GitHub Release

### Push to GitHub

```bash
# 1. Initialize git (if not already done)
git init

# 2. Add all files
git add .

# 3. Initial commit
git commit -m "feat: Initial commit - Smart Stock Market Analyzer API v1.0.0

- JWT authentication (register/login)
- RSI, MACD, SMA, EMA technical indicators
- BUY/SELL/HOLD signal engine
- Redis caching with TTL
- Paginated stock history
- Docker + docker-compose (MySQL + Redis + App)
- 45 tests (unit + WebMvcTest)
- Swagger UI at /swagger-ui.html
- Spring Boot Actuator health endpoints"

# 4. Set main branch and push
git branch -M main
git remote add origin https://github.com/YOUR_USERNAME/smart-stock-analyzer.git
git push -u origin main
```

### Recommended GitHub Repository Settings

1. **Add topics:** `spring-boot`, `java`, `stock-analysis`, `rest-api`, `docker`, `jwt`, `redis`
2. **Branch protection:** Enable "Require PR reviews" on `main`
3. **Secrets:** Add `JWT_SECRET`, `DB_PASSWORD` as repository secrets for CI/CD
4. **Actions:** Add a Maven build + test GitHub Actions workflow

### Optional: GitHub Actions CI

Create `.github/workflows/ci.yml`:
```yaml
name: CI
on: [push, pull_request]
jobs:
  test:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with: { java-version: '17', distribution: 'temurin' }
      - run: mvn test --no-transfer-progress
```

---

## License

MIT © 2026 — Smart Stock Market Analyzer  
Built with ❤️ using Spring Boot 3, Redis, MySQL and Yahoo Finance API.
