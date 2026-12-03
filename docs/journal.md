# Journal de développement — HAI704I TP4

## 2026-12-03 — Phase 0 (A0) & Phase 1 (A1)

### A0 : Bonjour gRPC
- Exemple `bonjour-grpc` compilé et testé avec succès (`mvn clean verify` ✓)
- Serveur lancé sur port 50051, client invoqué : appel unaire + flux serveur fonctionnent
- Tests unitaires in-process passent (4/4)
- Comparaison gRPC vs SOAP/WSDL vs REST rédigée dans `docs/A0.md`

### A1 : Contrat Hotel
- **Rédaction de `docs/contrat-A1.md`** : contrat complet sur papier avec justifications
  - Paquet Protobuf `hai704i.hotel.v1` vs Java `hai704i.hotel.contrat`
  - 4 méthodes : `Rechercher`, `ConsulterOffre`, `ObtenirPhoto`, `Reserver` (toutes unaires)
  - Types : `Date` (calendaire, pas Timestamp), `Prix` (centimes int64 + devise), `Sejour`, `InfoHotel`, `Offre`, `Personne`
  - `optional int64 prix_max_centimes` pour distinguer "pas de limite" de "max 0"
  - Photo : `bytes` + `type_media` (pas Base64)
  - Idempotence : `cle_idempotence` (UUID) dans `ReserverRequete`
  - Métadonnées : `x-agence-id`, `x-agence-secret` (intercepteur côté serveur)
  - Table de statuts complète avec justifications vs codes voisins
  - Mécanisme de replay idempotent détaillé (contrainte unique + fingerprint)
  - Règles d'évolution pour A7

- **Création de `contrat-hotel/src/main/proto/hai704i/hotel/v1/hotel.proto`** : implémentation fidèle du contrat papier
- **Modules Maven** : parent + `contrat-hotel` + `contrat-agence` + squelettes `hotel`/`agence`/`comparateur`
- **Build complet** : `mvn clean verify` depuis la racine ✓ (6 modules)
- **Classes générées** : 32 fichiers dans `contrat-hotel/target/generated-sources/protobuf/`, 10 dans `contrat-agence/`

### Décisions notables
1. **Deux modules contrat séparés** : garantie à la compilation que `comparateur` ne dépend pas de `contrat-hotel`
2. **Hotel = Spring Boot + JPA/H2** (suivant Annexe 2), Agence/Comparateur = plain grpc-java (suivant bonjour-grpc)
3. **Dates** : message `Date` propre (annee/mois/jour) plutôt que `Timestamp` — pas de fuseau horaire pour des dates de séjour
4. **Prix** : `int64` centimes + `string` devise — jamais de float/double
5. **Recherche sans résultat** = `OK` + liste vide (pas d'erreur)
6. **Idempotence** : clé portée par le comparateur, transmise inchangée par l'agence, stockée avec contrainte unique `(agence_id, cle_idempotence)` + fingerprint

### Prochaine étape : Phase 2 (Skeleton) → Phase 3 (A2) Hotel Service
- Implémenter `HotelService` dans module `hotel` (Spring Boot)
- Configuration par fichier YAML (port, hotel_id, données chambres, photos, agences partenaires)
- Reflection gRPC activée
- Tests in-process style `ServiceAccueilTest`
- Lancer 2 hôtels sur ports 50051/50052 avec données différentes