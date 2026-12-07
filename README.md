# einvoice-spring-boot

Learning project: rebuild the eInvoice system (NestJS version at `../einvoice`) as Spring Boot microservices.
Invoice lifecycle `CREATED → SENT → PAID`: PDF, Cloudinary, Stripe Checkout, Kafka mail, Stripe webhook.

- Progress and roadmap: [docs/PLAN.md](docs/PLAN.md)
- Lesson notes: [docs/lessons/](docs/lessons/), topic knowledge: [docs/spring/](docs/spring/)
- AI workflow: [CLAUDE.md](CLAUDE.md)

## Requirements

- JDK 25 (`winget install EclipseAdoptium.Temurin.25.JDK`)
- Docker
- Python 3.13 + uv (only for graphify): `uv venv .venv --python 3.13 && uv pip install --python .venv/Scripts/python.exe -r requirements.txt`
