# DistribOS Africa

SaaS de gestion opérationnelle et financière pour distributeurs B2B.
Ce dépôt contient le socle Sprint 0 : API Spring Boot, interface React,
PostgreSQL et la chaîne d'intégration. Les règles métier ne sont pas
encore implémentées.

La référence produit est dans les documents à la racine et dans
[docs/adr/0001-reference-mvp.md](docs/adr/0001-reference-mvp.md).

## Prérequis

- Java 21 (le JDK par défaut de la machine peut être plus ancien)
- Maven 3.9, ou le wrapper `backend/mvnw` une fois généré
- Node.js 22
- Docker, pour PostgreSQL et les tests d'intégration

## Démarrage local

```bash
export JAVA_HOME="$HOME/.sdkman/candidates/java/21.0.8-tem"
export PATH="$JAVA_HOME/bin:$PATH"

docker compose up -d postgres

cd backend
mvn spring-boot:run

cd frontend
npm install
npm run dev
```

- Interface : http://localhost:5173
- API santé : http://localhost:8080/api/v1/health
- OpenAPI : http://localhost:8080/swagger-ui.html

Le mot de passe PostgreSQL de développement est dans
[.env.example](.env.example). Il ne doit pas être réutilisé en production.
Le profil `prod` exige `DB_URL`, `DB_USERNAME` et `DB_PASSWORD` sans valeur
par défaut.

## Pile complète en conteneurs

```bash
docker compose up --build
```

L'interface construite est servie sur http://localhost:8088 et proxifie l'API.

## Vérifications

```bash
cd backend && mvn -B verify
cd frontend && npm run lint && npm run build
```

`mvn verify` démarre PostgreSQL avec Testcontainers. Docker doit être lancé.
Si le CLI Docker fonctionne mais que les tests ne voient pas le socket,
exporter l'endpoint du contexte actif, par exemple avec OrbStack :

```bash
export DOCKER_HOST="unix://${HOME}/.orbstack/run/docker.sock"
```

## Ce qui n'est pas dans ce socle

Authentification réelle, clients, commandes, stock, livraisons, factures,
créances et paiements. Les routes métier répondent `401 UNAUTHENTICATED`
tant que l'identité n'est pas branchée.
