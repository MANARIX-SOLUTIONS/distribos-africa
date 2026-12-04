import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { Link, useParams } from "react-router-dom";
import { apiGet, apiSend } from "../api/client";
import type { Permissions, Product, ProductUnit } from "../api/types";
import { Button, TextField } from "../components/FormControls";
import { ErrorText, Loading } from "../components/Feedback";

type DraftUnit = {
  code: string;
  name: string;
  conversionFactor: string;
  isBase: boolean;
  salePrice: string;
};

export function ProductDetailPage() {
  const { productId = "" } = useParams();
  const queryClient = useQueryClient();
  const product = useQuery({
    queryKey: ["product", productId],
    queryFn: () => apiGet<Product>(`/api/v1/products/${productId}`),
  });
  const permissions = useQuery({
    queryKey: ["permissions"],
    queryFn: () => apiGet<Permissions>("/api/v1/me/permissions"),
  });
  const canWrite = permissions.data?.permissions.includes("CATALOG_WRITE") ?? false;
  const [draft, setDraft] = useState<Product | null>(null);
  const [unitEdits, setUnits] = useState<DraftUnit[] | null>(null);
  const view = draft?.id === product.data?.id ? draft : (product.data ?? null);
  const units =
    draft?.id === product.data?.id && unitEdits
      ? unitEdits
      : (product.data?.units.map(toDraft) ?? []);

  const save = useMutation({
    mutationFn: (isActive?: boolean) => {
      if (!view) {
        throw new Error("Produit introuvable.");
      }
      return apiSend<Product>("PATCH", `/api/v1/products/${productId}`, {
        sku: view.sku,
        name: view.name,
        description: view.description || null,
        category: view.category || null,
        baseUnit: units.find((unit) => unit.isBase)?.code ?? view.baseUnit,
        salePrice: view.salePrice,
        stockAlertThreshold: view.stockAlertThreshold,
        isActive: isActive ?? view.isActive,
        units: units.map((unit) => ({
          code: unit.code,
          name: unit.name,
          conversionFactor: unit.conversionFactor,
          isBase: unit.isBase,
          salePrice: unit.salePrice || null,
        })),
      });
    },
    onSuccess: async (saved) => {
      setDraft(saved);
      setUnits(saved.units.map(toDraft));
      await queryClient.invalidateQueries({ queryKey: ["products"] });
    },
  });

  return (
    <section className="page">
      <p className="eyebrow">Produits</p>
      <h1>{view?.name ?? "Fiche produit"}</h1>
      <p>
        <Link to="/produits">Retour au catalogue</Link>
      </p>
      {product.isPending ? <Loading /> : null}
      <ErrorText error={product.error} />
      {view ? (
        <form
          className="form-grid"
          onSubmit={(event) => {
            event.preventDefault();
            save.mutate();
          }}
        >
          <TextField
            label="Référence"
            value={view.sku}
            disabled={!canWrite}
            onChange={(event) => setDraft({ ...view, sku: event.target.value })}
          />
          <TextField
            label="Nom"
            value={view.name}
            disabled={!canWrite}
            onChange={(event) => setDraft({ ...view, name: event.target.value })}
          />
          <TextField
            label="Catégorie"
            value={view.category ?? ""}
            disabled={!canWrite}
            onChange={(event) => setDraft({ ...view, category: event.target.value })}
          />
          <TextField
            label="Description"
            value={view.description ?? ""}
            disabled={!canWrite}
            onChange={(event) => setDraft({ ...view, description: event.target.value })}
          />
          <TextField
            label={`Prix (${view.currencyCode})`}
            value={view.salePrice}
            disabled={!canWrite}
            onChange={(event) => setDraft({ ...view, salePrice: event.target.value })}
          />
          <TextField
            label="Seuil d'alerte"
            value={view.stockAlertThreshold}
            disabled={!canWrite}
            onChange={(event) =>
              setDraft({ ...view, stockAlertThreshold: event.target.value })
            }
          />
          <h2>Unités et conditionnements</h2>
          {units.map((unit, index) => (
            <fieldset key={`${unit.code}-${index}`} className="card">
              <TextField
                label="Code"
                value={unit.code}
                disabled={!canWrite}
                onChange={(event) => updateUnit(index, { code: event.target.value })}
              />
              <TextField
                label="Nom"
                value={unit.name}
                disabled={!canWrite}
                onChange={(event) => updateUnit(index, { name: event.target.value })}
              />
              <TextField
                label="Facteur vers l'unité de base"
                value={unit.conversionFactor}
                disabled={!canWrite || unit.isBase}
                onChange={(event) =>
                  updateUnit(index, { conversionFactor: event.target.value })
                }
              />
              <TextField
                label="Prix de l'unité"
                value={unit.salePrice}
                disabled={!canWrite}
                onChange={(event) => updateUnit(index, { salePrice: event.target.value })}
              />
              <label className="check">
                <input
                  type="radio"
                  name="base-unit"
                  checked={unit.isBase}
                  disabled={!canWrite}
                  onChange={() => {
                    editUnits((current) =>
                      current.map((item, itemIndex) => ({
                        ...item,
                        isBase: itemIndex === index,
                        conversionFactor: itemIndex === index ? "1" : item.conversionFactor,
                      })),
                    );
                  }}
                />
                Unité de base
              </label>
            </fieldset>
          ))}
          <ErrorText error={save.error} />
          {save.isSuccess ? <p className="ok">Produit enregistré.</p> : null}
          {canWrite ? (
            <div className="toolbar">
              <Button
                type="button"
                className="secondary"
                onClick={() =>
                  editUnits((current) => [
                    ...current,
                    {
                      code: "",
                      name: "",
                      conversionFactor: "1",
                      isBase: false,
                      salePrice: view.salePrice,
                    },
                  ])
                }
              >
                Ajouter une unité
              </Button>
              <Button type="submit" disabled={save.isPending}>
                Enregistrer
              </Button>
              <Button
                type="button"
                className="secondary"
                onClick={() => {
                  const next = !view.isActive;
                  setDraft({ ...view, isActive: next });
                  save.mutate(next);
                }}
              >
                {view.isActive ? "Désactiver" : "Réactiver"}
              </Button>
            </div>
          ) : null}
        </form>
      ) : null}
    </section>
  );

  function editUnits(change: (current: DraftUnit[]) => DraftUnit[]) {
    if (view) {
      setDraft(view);
    }
    setUnits((current) => change(current ?? units));
  }

  function updateUnit(index: number, patch: Partial<DraftUnit>) {
    editUnits((current) =>
      current.map((unit, itemIndex) =>
        itemIndex === index ? { ...unit, ...patch } : unit,
      ),
    );
  }
}

function toDraft(unit: ProductUnit): DraftUnit {
  return {
    code: unit.code,
    name: unit.name,
    conversionFactor: unit.conversionFactor,
    isBase: unit.isBase,
    salePrice: unit.salePrice ?? "",
  };
}
