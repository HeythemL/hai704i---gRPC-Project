# HAI704I TP4 — gRPC Hotel Booking System

Distributed booking application with three tiers:
- **Comparator** (CLI, gRPC client only)
- **Agencies** (gRPC server for comparator; gRPC client of hotels)
- **Hotels** (gRPC server + JPA/H2 persistence)

## Architecture

```
comparateur (CLI) → agence-A (50061) / agence-B (50062)
                      → hotel-1 (50051) / hotel-2 (50052) / hotel-3-slow (50053)
```

Each level only knows the level directly below. Projects share **only `.proto` contracts**.

## Modules

| Module | Type | Dependencies | Port |
|--------|------|--------------|------|
| `contrat-hotel` | Contract (protobuf) | — | — |
| `contrat-agence` | Contract (protobuf) | — | — |
| `hotel` | Spring Boot gRPC server + JPA/H2 | `contrat-hotel` | 50051, 50052, 50053 |
| `agence` | Plain grpc-java (server + client) | `contrat-hotel`, `contrat-agence` | 50061, 50062 |
| `comparateur` | Plain grpc-java CLI client | `contrat-agence` only | — |

## Build

```bash
# From root: generate, compile, test everything
mvn clean verify

# Build single module + its contract dependencies
mvn -pl hotel -am verify
```

## Run

### Hotel (Spring Boot)
```bash
# Hotel 1
mvn -pl hotel spring-boot:run -Dspring-boot.run.arguments=--server.port=50051,--hotel.id=hotel-1,--hotel.config=config/hotel-1.yml

# Hotel 2
mvn -pl hotel spring-boot:run -Dspring-boot.run.arguments=--server.port=50052,--hotel.id=hotel-2,--hotel.config=config/hotel-2.yml

# Hotel 3 (slow)
mvn -pl hotel spring-boot:run -Dspring-boot.run.arguments=--server.port=50053,--hotel.id=hotel-3,--hotel.config=config/hotel-3.yml
```

### Agency (plain grpc-java)
```bash
# Agence A
mvn -pl agence exec:java@serveur -Dexec.args="50061 config/agence-a.yml"

# Agence B
mvn -pl agence exec:java@serveur -Dexec.args="50062 config/agence-b.yml"
```

### Comparator (CLI)
```bash
mvn -pl comparateur exec:java@cli -Dexec.args="--sejour-arrivee=2027-03-14 --sejour-depart=2027-03-17 --personnes=2"
```

## Configuration

| File | Purpose |
|------|---------|
| `config/hotel-1.yml` | Hotel 1: port, id, name, rooms, base prices, photos, partner agencies |
| `config/hotel-2.yml` | Hotel 2: same structure, different data |
| `config/hotel-3.yml` | Hotel 3: slow-by-config (latence-artificielle-ms) |
| `config/agence-a.yml` | Agency A: hotels list (host:port + credentials), own identity/secret |
| `config/agence-b.yml` | Agency B: different identity/secret/rate |

## Postman Testing

1. New → **gRPC**
2. URL: `localhost:50051` (hotel) or `localhost:50061` (agency)
3. TLS: **Off**
4. Enable **Use server reflection**
5. Select method, fill request, invoke

## Database Reset

Delete `donnees/hotel-*.mv.db` files and restart the hotel.

## Contract Evolution (A7)

See `docs/contrat-A1.md` for original contract and evolution rules.

## Deliverables

- `Compte-Rendu.pdf` — Report with contract, decisions, diagrams, screenshots
- `README.pdf` — This file as PDF
- `video/` — Screen recording of running app
- `NOM1_NOM2_HAI704I_TP4.zip` — Source code (no target/, no generated code, no DB files)