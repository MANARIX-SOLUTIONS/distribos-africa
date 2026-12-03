# ADR 0002 — Monolithe modulaire déployé en un seul artefact

## Statut

Accepté — Sprint 0.

## Décision

Un seul module Maven `distribos-backend` héberge les packages métier.
Chaque package suit `api`, `application`, `domain`, `infrastructure`.
Les modules ne s'appellent pas entre eux par leur infrastructure. Les
cycles entre packages de premier niveau sont interdits.

Le frontend React est un deuxième artefact, servi à part. PostgreSQL est
la seule base. Les migrations Flyway sont la source du schéma. Hibernate
ne crée pas les tables (`ddl-auto: validate`).

L'authentification OIDC, les tables métier et les cas d'usage restent
hors de ce sprint. Les routes autres que la santé et la documentation
exigent déjà une authentification, afin que les prochains endpoints
naissent fermés.

## Conséquences

Extraire un microservice plus tard reste possible, mais ce n'est pas
l'objectif du MVP. Les tests d'architecture gardent les frontières
visibles dès maintenant.
