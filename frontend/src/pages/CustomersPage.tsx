import { useQuery } from "@tanstack/react-query";
import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { apiGet, apiSend } from "../api/client";
import type { Customer, Page, Permissions } from "../api/types";
import { customerTypeLabels } from "../api/types";
import { Button, SelectField, TextField } from "../components/FormControls";
import { Empty, ErrorText, Loading } from "../components/Feedback";
import { Pager } from "../components/Pager";

export function CustomersPage() {
  const navigate = useNavigate();
  const [page, setPage] = useState(0);
  const [query, setQuery] = useState("");
  const [submitted, setSubmitted] = useState("");
  const [error, setError] = useState<unknown>(null);
  const permissions = useQuery({
    queryKey: ["permissions"],
    queryFn: () => apiGet<Permissions>("/api/v1/me/permissions"),
  });
  const customers = useQuery({
    queryKey: ["customers", page, submitted],
    queryFn: () =>
      apiGet<Page<Customer>>(
        `/api/v1/customers?page=${page}&size=20&q=${encodeURIComponent(submitted)}`,
      ),
  });
  const canWrite = permissions.data?.permissions.includes("CUSTOMERS_WRITE") ?? false;

  return (
    <section className="page">
      <p className="eyebrow">Ventes</p>
      <h1>Clients</h1>
      <form
        className="toolbar"
        onSubmit={(event) => {
          event.preventDefault();
          setPage(0);
          setSubmitted(query);
        }}
      >
        <TextField
          label="Recherche"
          value={query}
          onChange={(event) => setQuery(event.target.value)}
          placeholder="Nom, code ou téléphone"
        />
        <Button type="submit">Rechercher</Button>
      </form>
      {canWrite ? (
        <CustomerCreate
          onCreated={(id) => navigate(`/clients/${id}`)}
          onError={setError}
        />
      ) : null}
      <ErrorText error={error ?? customers.error} />
      {customers.isPending ? <Loading /> : null}
      {customers.data && customers.data.items.length === 0 ? (
        <Empty title="Aucun client">Créez la première fiche client.</Empty>
      ) : null}
      {customers.data && customers.data.items.length > 0 ? (
        <table className="table">
          <thead>
            <tr>
              <th>Code</th>
              <th>Nom</th>
              <th>Type</th>
              <th>Téléphone</th>
              <th>Statut</th>
            </tr>
          </thead>
          <tbody>
            {customers.data.items.map((customer) => (
              <tr key={customer.id}>
                <td>
                  <Link to={`/clients/${customer.id}`}>{customer.customerCode}</Link>
                </td>
                <td>{customer.name}</td>
                <td>{customerTypeLabels[customer.customerType] ?? customer.customerType}</td>
                <td>{customer.phone ?? "—"}</td>
                <td>{customer.isActive ? "Actif" : "Inactif"}</td>
              </tr>
            ))}
          </tbody>
        </table>
      ) : null}
      <Pager
        page={customers.data?.page ?? 0}
        totalPages={customers.data?.totalPages ?? 0}
        onPage={setPage}
      />
    </section>
  );
}

function CustomerCreate({
  onCreated,
  onError,
}: {
  onCreated: (id: string) => void;
  onError: (error: unknown) => void;
}) {
  const [code, setCode] = useState("");
  const [name, setName] = useState("");
  const [type, setType] = useState("SHOP");
  const [pending, setPending] = useState(false);

  return (
    <form
      className="toolbar"
      onSubmit={(event) => {
        event.preventDefault();
        setPending(true);
        apiSend<Customer>("POST", "/api/v1/customers", {
          customerCode: code,
          name,
          customerType: type,
          creditLimit: "0.00",
          paymentTermDays: 0,
        })
          .then((customer) => onCreated(customer.id))
          .catch(onError)
          .finally(() => setPending(false));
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
      <SelectField label="Type" value={type} onChange={(event) => setType(event.target.value)}>
        {Object.entries(customerTypeLabels).map(([value, label]) => (
          <option key={value} value={value}>
            {label}
          </option>
        ))}
      </SelectField>
      <Button type="submit" disabled={pending}>
        Créer
      </Button>
    </form>
  );
}
