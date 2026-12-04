# Base de données

PostgreSQL 16. Le schéma évolue uniquement par Flyway, dans
`backend/src/main/resources/db/migration`.

`V1__baseline` ne crée aucune table métier. `V2` ajoute les entreprises,
les utilisateurs, les appartenances, les dépôts, les clients et le
catalogue. `V3` ajoute les commandes et le stock. Le jeu de démonstration
`db/local` n'est chargé que par le profil `local`.
