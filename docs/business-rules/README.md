# Règles métier

Les invariants sont figés dans
[ADR 0001](../adr/0001-reference-mvp.md) et dans le cahier des charges.

## Codés (Sprints 1–3)

- Multi-tenant strict : le `companyId` vient du jeton / appartenance.
- Confirmation de commande : réserve le stock disponible, back-order le
  reste (ADR 0001).
- Disponibilité stock : `physique − réservé`, jamais négative sous
  concurrence.
- Une commande peut avoir plusieurs livraisons (RM-013).
- Les quantités livrées sont bornées par le reliquat commandé (RM-014) ;
  dépassement → `ORDER_QUANTITY_EXCEEDED`.
- La validation de livraison déduit le stock livré et consomme la
  réservation (RM-015) ; mouvement `SHIPMENT`.
- Une livraison validée est immuable et traçable (RM-016) ; `invoiceEligible`
  est posé, sans émettre de facture (Sprint 4 / RM-017).

## Pas encore codés

Facturation, créances, paiements et allocations (Sprint 4).
