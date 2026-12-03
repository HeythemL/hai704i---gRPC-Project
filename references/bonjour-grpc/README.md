# Bonjour gRPC : l'exemple minimal

Un contrat, un service, un serveur, un client, en **gRPC Java seul** : ni Spring, ni base de
données. C'est le plus petit programme qui montre tout le cycle :

```
accueil.proto  --(Maven + protoc)-->  messages + AccueilGrpc (stubs, AccueilImplBase)
ServiceAccueil  : votre code, qui hérite de AccueilImplBase
ServeurBonjour  : démarre un Server sur le port 50051, avec la réflexion
ClientBonjour   : un ManagedChannel, un stub bloquant, deux appels avec deadline
```

Il sert aussi de **service de repli pour l'étape A0** du TP 4 : il offre la réflexion, un appel
unaire, un flux serveur et un statut d'erreur, sans dépendre d'Internet.

## Pile

JDK 17, Maven 3.9, grpc-java **1.84.1**, Protocol Buffers **4.36.2**,
`io.github.ascopes:protobuf-maven-plugin` **5.1.12** (les versions que gère Spring Boot 4.1.3).

Sous Windows, construisez dans un dossier au **chemin court** (`C:\dev\tp4`) : au-delà
d'environ 260 caractères, `protoc` ne parvient plus à lancer son greffon.

## Construire, lancer

```
mvn clean verify                                   engendre, compile, 4 tests
mvn -q exec:java@serveur                           terminal 1 : le serveur (Ctrl+C pour l'arrêter)
mvn -q exec:java@client                            terminal 2 : « Ada », 3 messages
mvn -q exec:java@client -Dexec.args="Grace 5"      autre prénom, 5 messages
mvn -q exec:java@client -Dexec.args="' ' 3"        prénom vide : INVALID_ARGUMENT
```

Autre port : `mvn -q exec:java@serveur -Dexec.args=50052`, puis
`mvn -q exec:java@client -Dexec.args="Ada 3 localhost:50052"`.

La cible du client est **`hôte:port`**, pas une URL : `http://localhost:50051` est refusé
(*Could not find a NameResolverProvider*).

## Avec Postman (étape A0, hors ligne)

Nouvelle requête **gRPC**, adresse `localhost:50051`, **TLS désactivé**, puis « Use server
reflection ». Postman propose `hai704i.bonjour.v1.Accueil` :

| Méthode | Message | Résultat |
|---|---|---|
| `Saluer` | `{"prenom": "Ada"}` | `OK`, « Bonjour, Ada ! » |
| `Saluer` | `{}` | `INVALID_ARGUMENT` |
| `SaluerPlusieursFois` | `{"prenom": "Ada", "nombre": 5, "intervalle_ms": 1000}` | cinq messages, un par seconde, puis `OK` |
| `SaluerPlusieursFois` | `{"prenom": "Ada", "nombre": 50}` | `INVALID_ARGUMENT`, aucun message |

Activez TLS et rejouez : l'erreur vient alors du **transport**, pas du service.

Sans réflexion, importez `src/main/proto/hai704i/bonjour/v1/accueil.proto`.
