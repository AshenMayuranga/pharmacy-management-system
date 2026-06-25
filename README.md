# Pharmacy Management System

A full-stack pharmacy management system built with **Java Spring Boot** microservices, **React**, and **PostgreSQL**.

---

## Architecture Overview

```
┌─────────────────────────────────────────────────────────────────────┐
│                          CLIENT LAYER                               │
│                   React + TypeScript (Port 3000)                    │
└───────────────────────────────┬─────────────────────────────────────┘
                                │ HTTP / WebSocket
┌───────────────────────────────▼─────────────────────────────────────┐
│                        API GATEWAY                                  │
│              Spring Cloud Gateway  (Port 8080)                      │
│         Rate Limiting │ Auth Filter │ Load Balancing                │
└──────┬────────┬───────┬───────┬────────┬────────┬────────┬──────────┘
       │        │       │       │        │        │        │
┌──────▼─┐ ┌───▼──┐ ┌──▼───┐ ┌▼──────┐ ┌▼──────┐ ┌──────▼┐ ┌──────▼──────┐
│  AUTH  │ │MEDI- │ │INVEN-│ │PRES-  │ │PATIENT│ │SALES │ │  SUPPLIER   │
│SERVICE │ │CINE  │ │TORY  │ │CRIP-  │ │SERVICE│ │SERVICE│ │   SERVICE   │
│:8081   │ │:8082 │ │:8083 │ │TION   │ │:8085  │ │:8086  │ │   :8087     │
└──────┬─┘ └──┬───┘ └──┬───┘ │:8084  │ └───┬───┘ └──┬───┘ └──────┬──────┘
       │      │        │     └───┬───┘     │        │             │
       │      │        │         │         │        │             │
┌──────▼──────▼────────▼─────────▼─────────▼────────▼─────────────▼──────┐
│                    MESSAGE BROKER (Apache Kafka :9092)                   │
└──────────────────────────┬──────────────────────┬───────────────────────┘
                           │                      │
                    ┌──────▼──────┐        ┌──────▼──────┐
                    │NOTIFICATION │        │   REPORT    │
                    │  SERVICE    │        │   SERVICE   │
                    │  :8088      │        │   :8089     │
                    └─────────────┘        └─────────────┘

┌──────────────────────────────────────────────────────────────────────────┐
│                    SERVICE REGISTRY (Eureka :8761)                       │
└──────────────────────────────────────────────────────────────────────────┘

┌──────────────────────────────────────────────────────────────────────────┐
│                         DATABASE LAYER (PostgreSQL)                       │
│  auth_db:5432 │ medicine_db │ inventory_db │ prescription_db │ ...       │
└──────────────────────────────────────────────────────────────────────────┘
```

---

## Microservices

| Service | Port | Responsibility |
|---|---|---|
| **API Gateway** | 8080 | Single entry point, routing, auth filter, rate limiting |
| **Service Registry** | 8761 | Eureka server — service discovery and registration |
| **Auth Service** | 8081 | JWT authentication, role-based access control (RBAC) |
| **Medicine Service** | 8082 | Drug catalog, categories, dosage info |
| **Inventory Service** | 8083 | Stock levels, expiry tracking, low-stock alerts |
| **Prescription Service** | 8084 | Doctor prescriptions, dispensing records |
| **Patient Service** | 8085 | Patient profiles, medical history |
| **Sales Service** | 8086 | Point of sale, billing, receipts |
| **Supplier Service** | 8087 | Supplier management, purchase orders |
| **Notification Service** | 8088 | Email/SMS alerts (low stock, expiry, order status) |
| **Report Service** | 8089 | Sales analytics, inventory reports, audit logs |

---

## Tech Stack

### Backend
- **Java 17**
- **Spring Boot 3.x**
- **Spring Cloud** (Gateway, Eureka, OpenFeign)
- **Spring Security** + JWT
- **Spring Data JPA** + Hibernate
- **Apache Kafka** (async messaging)
- **Flyway** (database migrations)
- **MapStruct** (DTO mapping)
- **Lombok**

### Frontend
- **React 18** + **TypeScript**
- **Redux Toolkit** (state management)
- **React Router v6**
- **Axios** (HTTP client)
- **Tailwind CSS** + **shadcn/ui**
- **React Query** (server state)
- **Recharts** (analytics charts)

### Database
- **PostgreSQL 15** (one database per service)

### Infrastructure
- **Docker** + **Docker Compose**
- **Apache Kafka** + Zookeeper
- **Nginx** (frontend reverse proxy)

---

## Project Structure

```
pharmacy-management-system/
├── README.md
├── docker-compose.yml
├── .env.example
│
├── backend/
│   ├── pom.xml                         ← Parent POM
│   ├── api-gateway/
│   ├── service-registry/
│   ├── auth-service/
│   ├── medicine-service/
│   ├── inventory-service/
│   ├── prescription-service/
│   ├── patient-service/
│   ├── sales-service/
│   ├── supplier-service/
│   ├── notification-service/
│   └── report-service/
│
└── frontend/
    ├── public/
    ├── src/
    │   ├── api/                        ← Axios instances per service
    │   ├── components/                 ← Shared UI components
    │   ├── features/                   ← Feature-based modules
    │   │   ├── auth/
    │   │   ├── medicines/
    │   │   ├── inventory/
    │   │   ├── prescriptions/
    │   │   ├── patients/
    │   │   ├── sales/
    │   │   ├── suppliers/
    │   │   └── reports/
    │   ├── hooks/                      ← Custom React hooks
    │   ├── store/                      ← Redux store
    │   ├── types/                      ← TypeScript interfaces
    │   └── utils/
    ├── package.json
    └── tsconfig.json
```

---

## Service Communication

```
Synchronous  (REST via API Gateway + OpenFeign):
  Frontend → API Gateway → Target Service

Asynchronous (Kafka events):
  Inventory Service  ──(low-stock-event)──▶ Notification Service
  Sales Service      ──(sale-completed)───▶ Inventory Service
  Sales Service      ──(sale-completed)───▶ Report Service
  Purchase Service   ──(order-received)──▶ Inventory Service
```

---

## User Roles

| Role | Access |
|---|---|
| `ADMIN` | Full system access, user management |
| `PHARMACIST` | Medicines, inventory, prescriptions, sales |
| `CASHIER` | Sales and billing only |
| `SUPPLIER_MANAGER` | Suppliers and purchase orders |
| `DOCTOR` | Read prescriptions, create prescriptions |

---

## Getting Started

### Prerequisites
- Java 17+
- Node.js 18+
- Docker & Docker Compose
- Maven 3.9+

### 1. Clone the repository
```bash
git clone https://github.com/AshenMayuranga/pharmacy-management-system.git
cd pharmacy-management-system
```

### 2. Configure environment
```bash
cp .env.example .env
# Edit .env with your database passwords and JWT secret
```

### 3. Start with Docker Compose (recommended)
```bash
docker-compose up -d
```

### 4. Start services manually (development)
```bash
# Start infrastructure first
docker-compose up -d postgres kafka zookeeper

# Start service registry
cd backend/service-registry && mvn spring-boot:run

# Start API Gateway
cd backend/api-gateway && mvn spring-boot:run

# Start other services (each in its own terminal)
cd backend/auth-service && mvn spring-boot:run
cd backend/medicine-service && mvn spring-boot:run
# ... repeat for each service

# Start frontend
cd frontend && npm install && npm run dev
```

### 5. Access the application
| URL | Description |
|---|---|
| `http://localhost:3000` | React frontend |
| `http://localhost:8080` | API Gateway |
| `http://localhost:8761` | Eureka Dashboard |

---

## API Endpoints (via Gateway)

```
POST   /api/auth/login
POST   /api/auth/register
POST   /api/auth/refresh

GET    /api/medicines
POST   /api/medicines
PUT    /api/medicines/{id}
DELETE /api/medicines/{id}

GET    /api/inventory
POST   /api/inventory/adjust
GET    /api/inventory/low-stock
GET    /api/inventory/expiring

GET    /api/prescriptions
POST   /api/prescriptions
PUT    /api/prescriptions/{id}/dispense

GET    /api/patients
POST   /api/patients
GET    /api/patients/{id}

POST   /api/sales
GET    /api/sales/{id}
GET    /api/sales/daily-summary

GET    /api/suppliers
POST   /api/suppliers
POST   /api/suppliers/{id}/purchase-orders

GET    /api/reports/sales
GET    /api/reports/inventory
GET    /api/reports/audit-logs
```

---

## Database Schema (per service)

Each microservice owns its own PostgreSQL database, enforcing loose coupling.

| Service | Database Name |
|---|---|
| Auth Service | `auth_db` |
| Medicine Service | `medicine_db` |
| Inventory Service | `inventory_db` |
| Prescription Service | `prescription_db` |
| Patient Service | `patient_db` |
| Sales Service | `sales_db` |
| Supplier Service | `supplier_db` |

---

## License

This project is licensed under the MIT License.
