# ADR 0001 — Référence du MVP

## Statut

Accepté — Sprint 0.

## Contexte

Le dépôt partait de cinq documents de cadrage, sans code. La maquette
`DistribOS Africa.html` (28 écrans, hors dépôt) complète cette base.

## Décision

La conception du MVP s'appuie sur ces sources, dans cet ordre en cas de
tension :

1. Invariants financiers du cahier des charges.
2. Parcours et libellés de la maquette.
3. Architecture C4, spécification OpenAPI, backlog et plan de mise en œuvre.

Décisions figées pour les sprints métier :

- Une livraison validée prépare une facture **À émettre**. La créance est
  créée dans la même transaction que l'**émission** par la Finance, pas à la
  validation de la livraison. « Livré non facturé » n'est pas une créance.
- Le relevé client ne contient que les factures émises et les paiements.
- Une commande peut être confirmée au-delà du disponible. Le manquant est
  **en attente de stock**, le disponible est réservé. Après confirmation, la
  commande est figée.
- Un paiement confirmé est immuable. Le non-alloué reste sur le compte client.
  Une correction passe par une annulation tracée. L'avoir est hors MVP.
- Le module entreprise s'appelle `organization` (le C4 le nomme `company`).
- Multi-tenant logique par `company_id`, résolu côté serveur.
- Montants en `NUMERIC`, devise XOF, fuseau `Africa/Dakar`.

Hors de ce socle : taxes, NINEA, conversions d'unités, listes de prix,
intégrations de paiement, PDF et rapports détaillés.

## Conséquences

Le Sprint 0 livre le monorepo, les frontières de modules et les conventions
techniques. Il n'implémente aucune de ces règles métier.
