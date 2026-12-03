# Usage de l'IA — HAI704I TP4

## 2026-12-03 — Phase A0-A1

### Outil : Claude Code (Opus 5.5)

#### Tâches déléguées
1. **Analyse de l'exemple `bonjour-grpc`** : lecture des 6 fichiers sources + pom.xml pour extraire les patterns (structure proto, build Maven, service, serveur, client, tests in-process)
2. **Rédaction de `docs/A0.md`** : tableau comparatif 5 lignes gRPC vs SOAP/WSDL vs REST (contrat, obtention, wire, erreurs, TLS)
3. **Conception du contrat Hotel (A1)** :
   - Rédaction complète de `docs/contrat-A1.md` (design papier avec justifications pour chaque choix)
   - Création de `contrat-hotel/hotel.proto` correspondant
   - Tables : métadonnées, statuts gRPC, mécanisme d'idempotence, règles d'évolution
4. **Squelette multi-module Maven** :
   - Parent POM avec dependencyManagement (gRPC BOM, protobuf BOM, Spring Boot BOM)
   - Modules `contrat-hotel`, `contrat-agence` avec `protobuf-maven-plugin`
   - Modules squelettes `hotel` (Spring Boot), `agence`, `comparateur` (plain grpc-java)
   - `.gitignore` complet
5. **Vérification de compilation** : `mvn clean verify` réussi sur tous les modules

#### Ce qui a été **rejeté/modifié**
- Configuration initiale du `protobuf-maven-plugin` : paramètre `protocVersion` → corrigé en `protoc` + attribut `kind="binary-maven"` sur le plugin (selon l'exemple bonjour-grpc)
- Structure du parent POM : ajout des modules manquants pour que le build racine fonctionne
- `comparateur/pom.xml` : correction typo XML (`<groupId>io.grpc</groupId` → `<groupId>io.grpc</groupId>`)

#### Vérifications effectuées
- `mvn clean verify` sur `contrat-hotel` : génération de 32 classes Java ✓
- `mvn clean verify` sur `contrat-agence` : génération de 10 classes Java ✓
- `mvn clean verify` à la racine : 6 modules buildent sans erreur ✓
- Classes générées inspectées : `HotelGrpc.java`, `HotelOuterClass.java`, messages, builders, stubs

#### Décisions conservées (validation humaine)
- Séparation en **deux modules contrat** (contrainte compile-time pour le comparateur)
- **Hotel = Spring Boot + JPA/H2**, Agence/Comparateur = plain grpc-java
- `Date` custom vs `Timestamp` (pas de timezone pour dates de séjour)
- `Prix` = centimes (int64) + devise (string) — pas de float
- `optional` sur `prix_max_centimes` pour distinguer "non défini" de "0"
- Photo : `bytes` + `type_media` (RPC séparé pour ne pas alourdir la recherche)
- Idempotence via `cle_idempotence` (UUID) + contrainte unique + fingerprint
- Table de statuts avec justifications précises vs codes voisins

---

## Template pour phases futures

### Phase X (A<N>) — Date
**Outil** : Claude Code

**Tâches déléguées** :
- [ ] ...

**Rejeté/Modifié** :
- [ ] ...

**Vérifications** :
- [ ] `mvn clean verify` vert
- [ ] Tests manuels (Postman, CLI)
- [ ] Relecture du code généré / écrit

**Décisions validées** :
- [ ] ...