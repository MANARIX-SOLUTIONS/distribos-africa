# API

Le contrat narratif est le document `Spécification OpenAPI.md` à la racine.
Le socle publie la documentation générée sur `/swagger-ui.html`.
Sprint 1 expose `/me`, `/company`, `/users`, `/warehouses`, `/customers`
et `/products`. Sprint 2 ajoute `/orders`, la confirmation qui réserve le
stock, `/warehouses/{id}/stock`, `/stock/receipts`, `/stock/adjustments`
et `/stock/movements`. Le `companyId` n'est jamais accepté dans ces payloads.
