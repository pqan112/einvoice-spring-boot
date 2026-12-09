---
paths:
  - 'services/**'
  - 'libs/**'
  - 'proto/**'
  - 'docker/**'
---

# Architecture

```text
Client ──HTTP──► bff (Spring Cloud Gateway Server WebMVC, auth, rate limit)
                  │ @HttpExchange (RestClient)        │ gRPC (Spring gRPC)
                  ▼                                   ▼
        invoice / product / user-access        authorizer, user-access
           │                    │
           │ Mongo              │ Postgres
           │
           ├─ saga: pdf-generator → media (Cloudinary) → Stripe Checkout
           └─ Kafka invoice-sent ──► mail (Thymeleaf template, PDF + payment link)
Stripe webhook ──► bff ──► invoice: status PAID
```

## Communication choices

| Need                                        | Choice                                               | NestJS version              |
| ------------------------------------------- | ---------------------------------------------------- | --------------------------- |
| Client → system                             | BFF on Spring Cloud Gateway Server WebMVC            | `apps/bff`                  |
| Sync internal call, simple CRUD             | HTTP Interface `@HttpExchange` + `RestClient`        | TCP transport               |
| Sync internal call, frequent, strict schema | Spring gRPC + `.proto` in `proto/`                   | gRPC authorizer/user-access |
| Async event                                 | spring-kafka (`KafkaTemplate`, `@KafkaListener`)     | Kafka emit                  |
| Multi-service transaction                   | Saga orchestration, state in Mongo                   | `libs/saga-orchestration`   |
| Retry / concurrency limit                   | Spring Framework 7 `@Retryable`, `@ConcurrencyLimit` | -                           |

Why not:

- **OpenFeign:** in maintenance mode; HTTP Interface is the built-in replacement.
- **Eureka / Config Server:** Docker DNS (`http://invoice:8080`) and env vars solve discovery and config here.
- **WebFlux:** servlet stack + virtual threads gives the same scalability with plain blocking code.

## Rules

- Each service owns its database. No service reads another service's tables or collections.
- Shared contracts: HTTP DTO records in `libs/`, gRPC in `proto/`, Kafka event records in `libs/`.
- Money: `BigDecimal` in Java, string or integer minor units on the wire, never `double`.
