# Contribuer

Les branches partent de `develop` lorsqu'elle existe, sinon de `main`.

```text
feature/EPIC-01-project-foundation
fix/invoice-calculation
```

Les messages de commit et de pull request suivent le domaine touché :

```text
feat(orders): implement sales order creation
```

Une pull request décrit le résultat attendu et la façon de le vérifier.
Les opérations de stock, de facture, de créance et de paiement ne sont
pas terminées sans test du workflow. L'isolation entre entreprises se
teste dès qu'une donnée métier est lue ou écrite.

Les secrets, fichiers `.env` et mots de passe ne sont pas versionnés.
