import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { Link, useParams } from "react-router-dom";
import { apiGet, apiSend } from "../api/client";
import type { Customer, Permissions } from "../api/types";
import { customerTypeLabels } from "../api/types";
import { Button, SelectField, TextField } from "../components/FormControls";
import { ErrorText, Loading } from "../components/Feedback";

export function CustomerDetailPage() {
  const { customerId = "" } = useParams();
  const queryClient = useQueryClient();
  const customer = useQuery({
    queryKey: ["customer", customerId],
    queryFn: () => apiGet<Customer>(`/api/v1/customers/${customerId}`),
  });
  const permissions = useQuery({
    queryKey: ["permissions"],
    queryFn: () => apiGet<Permissions>("/api/v1/me/permissions"),
  });
  const canWrite = permissions.data?.permissions.includes("CUSTOMERS_WRITE") ?? false;
  const [edited, setEdited] = useState<Customer | null>(null);
  const form = edited?.id === customer.data?.id ? edited : (customer.data ?? null);

  function update(next: Customer) {
    setEdited(next);
  }

  const save = useMutation({
    mutationFn: (next: Customer) =>
      apiSend<Customer>("PATCH", `/api/v1/customers/${customerId}`, {
        customerCode: next.customerCode,
        name: next.name,
        phone: next.phone || null,
        email: next.email || null,
        address: next.address || null,
        customerType: next.customerType,
        creditLimit: next.creditLimit,
        paymentTermDays: next.paymentTermDays,
        isActive: next.isActive,
      }),
    onSuccess: async (saved) => {
      setEdited(saved);
      await queryClient.invalidateQueries({ queryKey: ["customers"] });
    },
  });

  return (
    <section className="page">
      <p className="eyebrow">Clients</p>
      <h1>{form?.name ?? "Fiche client"}</h1>
      <p>
        <Link to="/clients">Retour à la liste</Link>
      </p>
      {customer.isPending ? <Loading /> : null}
      <ErrorText error={customer.error} />
      {form ? (
        <form
          className="form-grid"
          onSubmit={(event) => {
            event.preventDefault();
            save.mutate(form);
          }}
        >
          <TextField
            label="Code"
            value={form.customerCode}
            disabled={!canWrite}
            onChange={(event) => update({ ...form, customerCode: event.target.value })}
          />
          <TextField
            label="Nom"
            value={form.name}
            disabled={!canWrite}
            onChange={(event) => update({ ...form, name: event.target.value })}
          />
          <SelectField
            label="Type"
            value={form.customerType}
            disabled={!canWrite}
            onChange={(event) => update({ ...form, customerType: event.target.value })}
          >
            {Object.entries(customerTypeLabels).map(([value, label]) => (
              <option key={value} value={value}>
                {label}
              </option>
            ))}
          </SelectField>
          <TextField
            label="Téléphone"
            value={form.phone ?? ""}
            disabled={!canWrite}
            onChange={(event) => update({ ...form, phone: event.target.value })}
          />
          <TextField
            label="E-mail"
            type="email"
            value={form.email ?? ""}
            disabled={!canWrite}
            onChange={(event) => update({ ...form, email: event.target.value })}
          />
          <TextField
            label="Adresse"
            value={form.address ?? ""}
            disabled={!canWrite}
            onChange={(event) => update({ ...form, address: event.target.value })}
          />
          <TextField
            label="Plafond de crédit"
            value={form.creditLimit}
            disabled={!canWrite}
            onChange={(event) => update({ ...form, creditLimit: event.target.value })}
          />
          <TextField
            label="Échéance (jours)"
            type="number"
            value={form.paymentTermDays}
            disabled={!canWrite}
            onChange={(event) =>
              update({ ...form, paymentTermDays: Number(event.target.value) })
            }
          />
          <ErrorText error={save.error} />
          {save.isSuccess ? (
            <p className="ok" role="status">
              Fiche enregistrée.
            </p>
          ) : null}
          {canWrite ? (
            <div className="toolbar">
              <Button type="submit" disabled={save.isPending}>
                Enregistrer
              </Button>
              <Button
                type="button"
                className="secondary"
                onClick={() => save.mutate({ ...form, isActive: !form.isActive })}
              >
                {form.isActive ? "Désactiver" : "Réactiver"}
              </Button>
            </div>
          ) : null}
        </form>
      ) : null}
    </section>
  );
}
