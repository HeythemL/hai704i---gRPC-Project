# HAI704I TP4 — Hotel Contract (A1)

**Version**: 1.0 (original, before implementation)
**Date**: 2026-12-03
**Authors**: [Student Names]

---

## 1. Package Strategy

| Package | Value | Purpose |
|---------|-------|---------|
| **Protobuf package** (on the wire) | `hai704i.hotel.v1` | Names the service on the wire: `/hai704i.hotel.v1.Hotel/Rechercher`. Versioned (`v1`) so future breaking changes can live in `v2` alongside. |
| **Java package** (generated code) | `hai704i.hotel.contrat` | Purely for Java compilation. Consumers import `hai704i.hotel.contrat.*`. Never appears on the wire. |

**Why separate**: The wire name is part of the *protocol*; the Java package is an *implementation detail*. Changing the Java package doesn't break compatibility; changing the protobuf package does.

---

## 2. Service Definition

```proto
service Hotel {
  rpc Rechercher(RechercherRequete)       returns (RechercherReponse);       // unary
  rpc ConsulterOffre(ConsulterOffreRequete) returns (ConsulterOffreReponse); // unary
  rpc ObtenirPhoto(ObtenirPhotoRequete)   returns (ObtenirPhotoReponse);     // unary (bytes)
  rpc Reserver(ReserverRequete)           returns (ReserverReponse);         // unary
}
```

### Method Justifications

| Method | Mode | Why |
|--------|------|-----|
| `Rechercher` | **Unary** | Client sends stay criteria (+ optional max price), server returns hotel info + list of matching offers. Single request → single response. No streaming needed; result set is small (tens of offers). |
| `ConsulterOffre` | **Unary** | Client asks for one specific offer by ID (+ stay for price recalculation). One response. |
| `ObtenirPhoto` | **Unary** | Returns `bytes` + media type. Could be large (up to ~4 MB gRPC default). Kept separate from search so search responses stay small and photo is fetched only when user selects an offer. |
| `Reserver` | **Unary** | Booking is a single atomic operation with idempotency key. No streaming needed. |

> **Note**: No server streaming here. The *agency* (A5) will stream search results to the comparator, but the hotel itself serves unary calls.

---

## 3. Message Design: One Request/Response per Method

Each RPC has its own dedicated request and response message types. This allows evolving one method's signature without touching others (e.g., adding a filter to `Rechercher` doesn't affect `ConsulterOffre`).

---

## 4. Field-by-Field Design

### 4.1 Primitive Value Types

#### `Date` — Calendar date (no time, no timezone)
```proto
message Date {
  int32 annee = 1;
  int32 mois  = 2;  // 1-12
  int32 jour  = 3;  // 1-31
}
```
**Why not `google.protobuf.Timestamp`?** A `Timestamp` is an *instant* (UTC, nanoseconds since epoch). A hotel stay date (check-in/check-out) is a *calendar date* — "2027-03-14" means the same day regardless of timezone. Using `Timestamp` would force a midnight UTC convention and introduce DST ambiguity. Our own `Date` message is type-checked and unambiguous.

#### `Prix` — Monetary amount
```proto
message Prix {
  int64 centimes = 1;  // e.g., 12345 = 123.45 EUR
  string devise  = 2;  // ISO 4217: "EUR", "USD"...
}
```
**Why `int64` cents + currency string?** Binary floating point (`float`/`double`) cannot represent 0.1 exactly (0.1 = 0.10000000000000000555...). Financial calculations *must* be exact. Storing integer cents eliminates rounding errors. Currency is a string (ISO 4217) because the set is open-ended and stable.

#### `Adresse`
```proto
message Adresse {
  string pays   = 1;
  string ville  = 2;
  string rue    = 3;
  string numero = 4;
}
```
Simple composition; no special semantics.

---

### 4.2 Domain Messages

#### `Sejour` — Stay criteria
```proto
message Sejour {
  Date arrivee       = 1;
  Date depart        = 2;
  int32 nb_personnes = 3;  // >= 1
}
```
Used in `Rechercher`, `ConsulterOffre`, `Reserver`. The stay is re-sent on `ConsulterOffre` and `Reserver` so the hotel can recalculate the price for those exact nights (rates may vary by date).

#### `InfoHotel` — Hotel identity + static info
```proto
message InfoHotel {
  string hotel_id = 1;   // e.g., "hotel-1", stable identifier
  string nom      = 2;   // display name
  Adresse adresse = 3;
  int32 etoiles   = 4;   // 1-5
}
```
Returned in search and offer consultation. `hotel_id` is the key the agency uses to distinguish hotels (composite offer ID = `hotel_id` + `offre_id`).

#### `Offre` — A bookable room offer for a given stay
```proto
message Offre {
  string offre_id     = 1;  // e.g., "CHAMBRE_101" (room identifier, stable)
  string type_chambre = 2;  // "Simple", "Double", "Suite"...
  int32 nb_lits       = 3;
  Prix prix_sejour    = 4;  // total price for the stay (base × agency rate)
}
```
**Stateless design**: `offre_id` = room identifier. The stay is *not* embedded in the offer; the client re-sends the stay on `ConsulterOffre`/`Reserver`. This avoids storing per-stay offer objects with TTLs (simpler, no expiration logic).

#### `Personne` — Main guest
```proto
message Personne {
  string nom      = 1;
  string prenom   = 2;
}
```
Minimal for booking confirmation.

---

### 4.3 RPC Messages

#### `RechercherRequete` / `RechercherReponse`
```proto
message RechercherRequete {
  Sejour sejour = 1;
  optional int64 prix_max_centimes = 2;  // absent = no limit
}

message RechercherReponse {
  InfoHotel hotel = 1;
  repeated Offre offres = 2;  // empty list = no match (OK, not an error)
}
```
**`optional` on `prix_max_centimes`**: In proto3, a plain `int64` defaults to `0`. Without `optional`, "no limit" and "max 0 cents" are indistinguishable. `optional` lets us detect "field not set" vs "field set to 0".

#### `ConsulterOffreRequete` / `ConsulterOffreReponse`
```proto
message ConsulterOffreRequete {
  string offre_id = 1;
  Sejour sejour   = 2;  // re-sent for price recalculation
}

message ConsulterOffreReponse {
  InfoHotel hotel = 1;
  Offre offre     = 2;
}
```

#### `ObtenirPhotoRequete` / `ObtenirPhotoReponse`
```proto
message ObtenirPhotoRequete {
  string offre_id = 1;
}

message ObtenirPhotoReponse {
  bytes contenu     = 1;  // raw image bytes (JPEG, PNG...)
  string type_media = 2;  // "image/jpeg", "image/png"...
}
```
**Why `bytes` + `type_media`?** Base64 inside a `string` inflates ~33% and loses typing. On the wire, gRPC sends raw bytes. Postman shows base64 only because *JSON* has no bytes type. A separate RPC keeps search responses small; photo fetched only on demand. Mind the 4 MB default gRPC message size limit.

#### `ReserverRequete` / `ReserverReponse`
```proto
message ReserverRequete {
  string offre_id             = 1;
  Sejour sejour               = 2;
  Personne personne_principale = 3;
  string cle_idempotence      = 4;  // UUID generated by comparator per booking intent
}

message ReserverReponse {
  string reference    = 1;  // booking reference (e.g., "RES-20270314-001")
  Prix prix_total     = 2;  // total price for the stay (base × agency rate)
}
```
**`cle_idempotence`**: Generated once by the comparator per *booking intent* (same user, same offer, same stay). Reused on every retry. The hotel stores `(agence_id, cle_idempotence)` with a unique constraint + request fingerprint. Same key + same content → return stored reference. Same key + different content → `INVALID_ARGUMENT`.

---

## 5. What Does NOT Travel in Messages

| Data | Where It Lives | Why Not in Messages |
|------|----------------|---------------------|
| **Base price** (per room, per night/season) | Hotel config / DB | Internal pricing logic; agencies see only *final* price (base × their rate). |
| **Agency secret** | Metadata (`x-agence-secret`) | Authentication concern, not business data. Interceptor reads it before service logic. |
| **Agency rate** (multiplier) | Hotel config (per agency) | Business contract; not the client's concern. |
| **Internal DB IDs** (reservation PK, etc.) | Hotel DB only | Implementation detail; external reference is `reference` string. |
| **Photo file paths** | Hotel config / filesystem | Internal; client only receives bytes. |

---

## 6. Metadata Table

| Key | Direction | Content | Handled By |
|-----|-----------|---------|------------|
| `x-agence-id` | Client → Server | Agency identifier (e.g., "agence-A") | ServerInterceptor → Context |
| `x-agence-secret` | Client → Server | Shared secret (plaintext without TLS) | ServerInterceptor → Context |

**Keys are lowercase ASCII** (gRPC metadata requirement).

---

## 7. Status Code Table

| Situation | gRPC Status | Client Action | Justification vs Near-Misses |
|-----------|-------------|---------------|------------------------------|
| Missing/unknown agency in metadata / wrong secret | `UNAUTHENTICATED` | No retry; config incident | "Who are you?" vs `PERMISSION_DENIED` ("I know you, but no") |
| Known agency, not allowed for this operation | `PERMISSION_DENIED` | No retry; business refusal | Authorization failure, not authentication |
| Inconsistent dates (depart ≤ arrivee), bad guest count (≤ 0) | `INVALID_ARGUMENT` | Fix request, no retry | Client-side validation error |
| Unknown `offre_id` | `NOT_FOUND` | Tell user it doesn't exist | Resource doesn't exist |
| Room already booked for overlapping nights | `FAILED_PRECONDITION` | Offer other rooms; retrying same offer pointless | State must change first (room freed) vs `ABORTED` (concurrency conflict, retry at higher level) vs `ALREADY_EXISTS` (the *reservation* doesn't exist; the *room* is taken) |
| Replay key (`cle_idempotence`) reused with **different** request content | `INVALID_ARGUMENT` | Programming error on caller side | Idempotency contract violated |
| Hotel unreachable (network down) | `UNAVAILABLE` (from transport) | Name hotel as down; reads may be retried later | Transport-level failure |
| Hotel too slow (deadline exceeded) | `DEADLINE_EXCEEDED` | Name hotel as slow; for booking, replay with **same** key | Client-side timeout |
| Unexpected bug (uncaught exception) | `INTERNAL` | Log it; never let it surface as `UNKNOWN` | Server-side failure |
| Search with no matching offers | **`OK` + empty list** | Not an error; show "no results" | Empty result ≠ error |

---

## 8. Idempotent Replay Mechanism

1. **Comparator** generates a UUID `cle_idempotence` per *booking intent* (user clicks "Book" on a specific offer+stay).
2. **Agency** forwards the key **unchanged** in `ReserverRequete`.
3. **Hotel** stores `(agence_id, cle_idempotence)` with the reservation + a fingerprint of the request (hash of `offre_id + sejour + personne`), under a **unique constraint**.
4. On `Reserver`:
   - If key exists AND fingerprint matches → return stored `reference` (no second booking).
   - If key exists BUT fingerprint differs → `INVALID_ARGUMENT` (programming error).
   - Else: check overlap, insert reservation + key, return new reference.
5. **Race safety**: One `@Transactional` method + unique constraint → two simultaneous identical calls cannot both insert.
6. **Overlap test**: Existing booking overlaps new stay iff `existing.arrivee < new.depart AND existing.depart > new.arrivee`.
7. Only non-idempotent calls are retried *because* this mechanism exists. Reads (`Rechercher`, `ConsulterOffre`, `ObtenirPhoto`) can be retried freely.

---

## 9. Evolution Rules (for A7)

- Only **add** fields with **new, never-used numbers**.
- **Never renumber**, never change a field's type.
- A removed field's number goes into `reserved` so nobody reuses it.
- Don't change the meaning of an existing field.
- Breaking change ⇒ new package `v2` served **alongside** `v1`.
- **Why adding is safe**: Unknown fields are skipped (kept as unknown) by older readers.
- **Why renumbering is dangerous**: The bytes are still *valid*, so the old reader decodes them as the wrong field, often with **no error at all**.