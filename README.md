# sellora-backend

Backend API for **Sellora_Web** (B2B F&B ordering platform), built as a **Modular Monolith** following the OpenAPI 3.1 contract in `../API_Documentation` (`v0.4.0`).

## Tech Stack
- **Java 25** · **Spring Boot 4.0.11** (Maven Wrapper `./mvnw`)
- **PostgreSQL 16** · **Flyway** (`ddl-auto: validate`)
- **Spring Security** (stateless JWT) · **WebSocket** · **Validation** · **Actuator**

## Module Ownership
| Package | Owner | Scope |
|---|---|---|
| `com.sellora.modules.auth` | Member 1 | Register, Login, Refresh, Logout, Verify Email, Forgot/Reset Password |
| `com.sellora.modules.user` | Member 1 | Profile, Delivery Addresses (`lat`/`lng`), Media Presign, Admin Users |
| `com.sellora.modules.store` | Member 1 | Stores/Branches (`active`/`suspended`), `store_members`, Opening Hours, Radius |
| `com.sellora.modules.catalog` | Member 1 | Categories, Products, Modifiers (Size/Topping/Sugar/Ice), Inventory Logs |
| `com.sellora.modules.report` | Member 1 | Seller & Admin Dashboard Metrics, XLSX Export |
| `com.sellora.modules.storefront` | Member 2 | Public browse, search/filter, cross-selling |
| `com.sellora.modules.cart` | Member 2 | Single-store cart with modifiers & item notes |
| `com.sellora.modules.order` | Member 2 | Checkout, order state machine, 10-min stock hold |
| `com.sellora.modules.delivery` | Member 2 | `DeliveryProvider` (`SELF_DELIVERY`, future 3PL) |
| `com.sellora.modules.payment` | Member 3 | COD & QR bank transfer, webhook verification |
| `com.sellora.modules.notification` | Member 3 | Email, inbox notifications, WebSocket events |
| `com.sellora.modules.chatbot` | Member 3 | AI assistant, chat history, human escalation |

## Run Locally
```powershell
# 1. Start PostgreSQL 16
Copy-Item .env.example .env
docker compose up -d

# 2. Run unit tests
.\mvnw.cmd test

# 3. Start backend (applies Flyway V1–V3 automatically)
.\mvnw.cmd spring-boot:run
```

Health check: `http://localhost:8080/actuator/health`
API contract: `../API_Documentation/index.html`
