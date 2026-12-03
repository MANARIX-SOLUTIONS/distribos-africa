export type ModuleLink = {
  label: string;
  to: string;
  sprint: string;
  summary: string;
};

export type NavGroup = {
  label: string;
  items: ModuleLink[];
};

export const modules: ModuleLink[] = [
  {
    label: "Commandes",
    to: "/commandes",
    sprint: "Sprint 2",
    summary: "Prise de commande, confirmation et réservation.",
  },
  {
    label: "Clients",
    to: "/clients",
    sprint: "Sprint 1",
    summary: "Fiches clients et état de compte.",
  },
  {
    label: "Préparation",
    to: "/preparation",
    sprint: "Sprint 3",
    summary: "File de préparation du dépôt.",
  },
  {
    label: "Livraisons",
    to: "/livraisons",
    sprint: "Sprint 3",
    summary: "Affectation et livraisons partielles.",
  },
  {
    label: "Stock",
    to: "/stock",
    sprint: "Sprint 2",
    summary: "Physique, réservé, disponible et mouvements.",
  },
  {
    label: "Produits",
    to: "/produits",
    sprint: "Sprint 1",
    summary: "Catalogue, unités et prix.",
  },
  {
    label: "Dépôts",
    to: "/depots",
    sprint: "Sprint 1",
    summary: "Dépôts de l'entreprise.",
  },
  {
    label: "Factures",
    to: "/factures",
    sprint: "Sprint 4",
    summary: "Factures à émettre, puis émission.",
  },
  {
    label: "Créances",
    to: "/creances",
    sprint: "Sprint 4",
    summary: "Soldes nés à l'émission des factures.",
  },
  {
    label: "Paiements",
    to: "/paiements",
    sprint: "Sprint 4",
    summary: "Encaissements et allocations.",
  },
  {
    label: "Rapports",
    to: "/rapports",
    sprint: "Sprint 5",
    summary: "Ventes, stock, créances et encaissements.",
  },
  {
    label: "Utilisateurs et rôles",
    to: "/utilisateurs",
    sprint: "Sprint 1",
    summary: "Invitations et permissions.",
  },
  {
    label: "Paramètres",
    to: "/parametres",
    sprint: "Sprint 1",
    summary: "Paramètres de l'entreprise.",
  },
];

export const navigation: NavGroup[] = [
  {
    label: "Ventes",
    items: modules.filter((item) =>
      ["/commandes", "/clients"].includes(item.to),
    ),
  },
  {
    label: "Opérations",
    items: modules.filter((item) =>
      ["/preparation", "/livraisons", "/stock", "/produits", "/depots"].includes(
        item.to,
      ),
    ),
  },
  {
    label: "Finance",
    items: modules.filter((item) =>
      ["/factures", "/creances", "/paiements"].includes(item.to),
    ),
  },
  {
    label: "Rapports",
    items: modules.filter((item) => item.to === "/rapports"),
  },
  {
    label: "Administration",
    items: modules.filter((item) =>
      ["/utilisateurs", "/parametres"].includes(item.to),
    ),
  },
];

export function findModule(pathname: string): ModuleLink | undefined {
  return modules.find((item) => item.to === pathname);
}
