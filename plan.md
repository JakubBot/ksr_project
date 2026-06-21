# Plan projektu – Zadanie 1 KSR

**Temat:** Realizacja systemu zamawiania jedzenia na wynos  
**Stack:** React (Vite) + Spring Boot (2x) + PostgreSQL + RabbitMQ  
**Tryb:** dev, uruchamianie lokalne + infrastruktura w Dockerze

---

## Architektura (dwa osobne procesy)

```
                    ┌─────────────────────────────┐
  React :5173  ──►  │  web-server :8080           │
                    │  - REST /api/**             │
                    │  - WS /ws (STOMP)           │
                    │  - brak JPA/bazy            │
                    └────────┬───────────┬────────┘
                             │           ▲
                    food.commands   food.replies
                    food.queries         │
                             │           │
                    ┌────────▼───────────┴────────┐
                    │  backend-processor          │
                    │  - brak HTTP                │
                    │  - 2x @RabbitListener       │
                    │    cmd-worker-* (transact.) │
                    │    qry-worker-*             │
                    │  - JPA → PostgreSQL         │
                    └─────────────────────────────┘
```

### Kolejki RabbitMQ

| Kolejka            | Kierunek                        |
|--------------------|----------------------------------|
| `food.commands`    | web-server → backend-processor  |
| `food.queries`     | web-server → backend-processor  |
| `food.replies`     | backend-processor → web-server  |
| `food.commands.dlq`| DLQ dla nieudanych komend       |

### Przepływ żądania (komenda)

```
React  POST /api/orders
  → web-server generuje correlationId (UUID)
  → wysyła CommandMessage na food.commands
  → zwraca 202 { correlationId }

React subskrybuje /topic/replies/{correlationId} przez WebSocket

backend-processor (cmd-worker-N, @Transactional):
  → odbiera CommandMessage
  → przetwarza + zapis do DB
  → wysyła ReplyMessage na food.replies

web-server ReplyListener:
  → odbiera ReplyMessage
  → ws.convertAndSend("/topic/replies/{correlationId}", reply)

React dostaje wynik przez WebSocket
```

---

## Wymagania z zadania (status)

- [x] Frontend WWW + backend jako osobne procesy
- [x] Komendy przez kolejki (CQRS-like)
- [x] Zapytania przez kolejki (oddzielna kolejka `food.queries`)
- [x] Przetwarzanie nieblokujące (202 + WebSocket)
- [x] Oddzielne wątki dla komend i zapytań
- [x] Timeouty (web-server: per-message TTL + TimeoutService → WebSocket po 10s)
- [x] Operacje transakcyjne (@Transactional na metodach serwisowych)
- [x] Docker (+3%) – infrastruktura w compose

### Opcjonalne punkty

- [ ] Osobny serwis powiadomień e-mail (+5%)
- [x] Fail-fast przy problemach z DB (+3%) – HikariCP connection-timeout: 3s
- [x] Circuit breaker (+3%) – Resilience4j @CircuitBreaker(name="database") na wszystkich metodach serwisowych

---

## Struktura repo

```
projekt_ksr/
├── frontend/               # React + Vite
│   ├── src/
│   └── vite.config.js
├── web-server/             # Spring Boot – bramka HTTP/WS (port 8080)
│   ├── pom.xml
│   └── src/main/java/pl/ksr/gateway/
│       ├── GatewayApplication.java
│       ├── config/
│       │   ├── RabbitConfig.java
│       │   ├── WebSocketConfig.java
│       │   └── WebConfig.java
│       ├── messaging/
│       │   ├── CommandMessage.java
│       │   ├── QueryMessage.java
│       │   ├── ReplyMessage.java
│       │   └── ReplyListener.java
│       └── api/
│           ├── OrderController.java
│           └── MenuController.java
├── backend-processor/      # Spring Boot – czysty konsument kolejek (bez HTTP)
│   ├── pom.xml
│   └── src/main/java/pl/ksr/foodorder/
│       ├── FoodOrderApplication.java
│       ├── config/
│       │   └── RabbitConfig.java
│       └── messaging/
│           ├── CommandMessage.java
│           ├── QueryMessage.java
│           ├── ReplyMessage.java
│           ├── CommandProcessor.java
│           └── QueryProcessor.java
├── docker-compose.yml      # postgres:17-alpine + rabbitmq:4-management
└── plan.md
```

---

## Uruchomienie (dev)

```bash
# terminal 1 – infrastruktura
docker compose up -d

# terminal 2 – backend-processor (bez HTTP, czysty konsument)
cd backend-processor
mvn spring-boot:run

# terminal 3 – web-server (HTTP + WebSocket)
cd web-server
mvn spring-boot:run

# terminal 4 – frontend
cd frontend
npm run dev
```

RabbitMQ UI: http://localhost:15672 (guest/guest)  
Web server: http://localhost:8080  
Frontend: http://localhost:5173

---

## Następne kroki

### Krok 3 – Model domeny JPA (backend-processor)

Encje:
- `Restaurant` – nazwa, adres
- `MenuItem` – nazwa, cena, dostępność, restauracja
- `Order` – status (PENDING → IN_PROGRESS → READY → PICKED_UP), klient, suma
- `OrderItem` – pozycja zamówienia, ilość, cena

Repozytoria Spring Data JPA + wypełnienie stubów w `CommandProcessor` / `QueryProcessor`.

### Krok 4 – Timeout

W `CommandProcessor` i `QueryProcessor` obsługa `@RabbitListener` z TTL na kolejce lub per-message expiration. Jeśli czas przekroczony → wiadomość ląduje w DLQ, reply z `success: false`.

### Krok 5 – Frontend (DONE)

- SockJS + STOMP (@stomp/stompjs) – live WebSocket connection status
- MenuView: Pobierz menu (GET_MENU), szybkie zamówienie (CREATE_ORDER)
- SimView: bulk scenarios (3/5/10/20 req), tabela z czasami, timeout demo, CB demo
- ArchView: diagram architektury, checklist punktów, ściąga do prezentacji
- Live Log: correlationId, kolejka, czas, pasek timera dla pending requestów
- DataInitializer: 2 restauracje × 4 dania (Pizza Roma, Burger House)

---

## Notatki z konwersacji

- Praca krok po kroku, użytkownik chce kontrolę nad każdym etapem
- Kod prosty, działający, do prezentacji – bez nadmiaru abstrakcji
- Brak lokalnych obrazów node/maven – backend/frontend uruchamiane lokalnie
- Lokalne obrazy Docker: `postgres:17-alpine`, `rabbitmq:4-management`
- Folder `backend/` (ze starym kodem) można usunąć ręcznie po zamknięciu terminala
