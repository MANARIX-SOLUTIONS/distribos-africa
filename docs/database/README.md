# Base de données

PostgreSQL 16. Le schéma évolue uniquement par Flyway, dans
`backend/src/main/resources/db/migration`.

`V1__baseline` ne crée aucune table métier. `V2` ajoute les entreprises,
les utilisateurs, les appartenances, les dépôts, les clients et le
catalogue. `V3` ajoute les commandes et le stock. `V4` ajoute les
livraisons (`deliveries`, `delivery_lines`, `delivery_numbers`), le
`delivered_base_quantity` sur les lignes de commande et le lien
`delivery_id` sur les mouvements de stock. Le jeu de démonstration
`db/local` n'est chargé que par le profil `local`.
