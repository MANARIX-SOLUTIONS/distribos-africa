import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { apiGet, apiSend } from "../api/client";
import type { Page, Permissions, Warehouse } from "../api/types";
import { Button, TextField } from "../components/FormControls";
import { Empty, ErrorText, Loading } from "../components/Feedback";

export function WarehousesPage() {
  const queryClient = useQueryClient();
  const [code, setCode] = useState("");
  const [name, setName] = useState("");
  const [address, setAddress] = useState("");
  const permissions = useQuery({
    queryKey: ["permissions"],
    queryFn: () => apiGet<Permissions>("/api/v1/me/permissions"),
  });
  const warehouses = useQuery({
    queryKey: ["warehouses"],
    queryFn: () => apiGet<Page<Warehouse>>("/api/v1/warehouses?size=100"),
  });
  const canWrite = permissions.data?.permissions.includes("WAREHOUSES_WRITE") ?? false;
  const create = useMutation({
    mutationFn: () =>
      apiSend("POST", "/api/v1/warehouses", {
        code,
        name,
        address: address || null,
      }),
    onSuccess: async () => {
      setCode("");
      setName("");
      setAddress("");
      await queryClient.invalidateQueries({ queryKey: ["warehouses"] });
    },
  });

  return (
    <section className="page">
      <p className="eyebrow">Opérations</p>
      <h1>Dépôts</h1>
      <p className="lede">Les dépôts de l'entreprise. Le stock se tient dans Stock.</p>
      {canWrite ? (
        <form
          className="toolbar"
          onSubmit={(event) => {
            event.preventDefault();
            create.mutate();
          }}
        >
          <TextField
            label="Code"
            required
            value={code}
            onChange={(event) => setCode(event.target.value)}
          />
          <TextField
            label="Nom"
            required
            value={name}
            onChange={(event) => setName(event.target.value)}
          />
          <TextField
            label="Adresse"
            value={address}
            onChange={(event) => setAddress(event.target.value)}
          />
          <Button type="submit" disabled={create.isPending}>
            Ajouter
          </Button>
        </form>
      ) : null}
      <ErrorText error={create.error} />
      {warehouses.isPending ? <Loading /> : null}
      <ErrorText error={warehouses.error} />
      {warehouses.data && warehouses.data.items.length === 0 ? (
        <Empty title="Aucun dépôt">Ajoutez le premier dépôt de l'entreprise.</Empty>
      ) : null}
      {warehouses.data && warehouses.data.items.length > 0 ? (
        <table className="table">
          <thead>
            <tr>
              <th>Code</th>
              <th>Nom</th>
              <th>Adresse</th>
              <th>Statut</th>
            </tr>
          </thead>
          <tbody>
            {warehouses.data.items.map((warehouse) => (
              <tr key={warehouse.id}>
                <td>{warehouse.code}</td>
                <td>{warehouse.name}</td>
                <td>{warehouse.address ?? "—"}</td>
                <td>{warehouse.isActive ? "Actif" : "Inactif"}</td>
              </tr>
            ))}
          </tbody>
        </table>
      ) : null}
    </section>
  );
}
