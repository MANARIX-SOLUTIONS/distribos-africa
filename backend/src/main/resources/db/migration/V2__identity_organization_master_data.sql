-- Sprint 1: identity, organization, customers and catalog.
-- company_id is part of every business uniqueness rule.

CREATE TABLE companies (
  id uuid PRIMARY KEY,
  trade_name varchar(160) NOT NULL,
  legal_name varchar(160) NOT NULL,
  address varchar(240),
  phone varchar(40),
  email varchar(160),
  country_code varchar(2) NOT NULL,
  currency_code varchar(3) NOT NULL,
  time_zone varchar(64) NOT NULL,
  created_at timestamptz NOT NULL,
  updated_at timestamptz NOT NULL
);

CREATE TABLE users (
  id uuid PRIMARY KEY,
  oidc_subject varchar(128),
  email varchar(160) NOT NULL,
  display_name varchar(160) NOT NULL,
  active_company_id uuid REFERENCES companies (id),
  created_at timestamptz NOT NULL,
  updated_at timestamptz NOT NULL,
  CONSTRAINT users_oidc_subject_unique UNIQUE (oidc_subject),
  CONSTRAINT users_email_unique UNIQUE (email)
);

CREATE TABLE memberships (
  id uuid PRIMARY KEY,
  company_id uuid NOT NULL REFERENCES companies (id),
  user_id uuid REFERENCES users (id),
  email varchar(160) NOT NULL,
  role varchar(32) NOT NULL,
  is_active boolean NOT NULL,
  created_at timestamptz NOT NULL,
  updated_at timestamptz NOT NULL,
  CONSTRAINT memberships_company_email_unique UNIQUE (company_id, email)
);

CREATE INDEX memberships_user_idx ON memberships (user_id);
CREATE INDEX memberships_company_idx ON memberships (company_id);

CREATE TABLE warehouses (
  id uuid PRIMARY KEY,
  company_id uuid NOT NULL REFERENCES companies (id),
  code varchar(40) NOT NULL,
  name varchar(160) NOT NULL,
  address varchar(240),
  manager_name varchar(160),
  is_active boolean NOT NULL,
  created_at timestamptz NOT NULL,
  updated_at timestamptz NOT NULL,
  CONSTRAINT warehouses_company_code_unique UNIQUE (company_id, code)
);

CREATE INDEX warehouses_company_idx ON warehouses (company_id);

CREATE TABLE customers (
  id uuid PRIMARY KEY,
  company_id uuid NOT NULL REFERENCES companies (id),
  customer_code varchar(40) NOT NULL,
  name varchar(160) NOT NULL,
  phone varchar(40),
  email varchar(160),
  address varchar(240),
  customer_type varchar(32) NOT NULL,
  credit_limit numeric(19, 4) NOT NULL,
  payment_term_days integer NOT NULL,
  is_active boolean NOT NULL,
  created_at timestamptz NOT NULL,
  updated_at timestamptz NOT NULL,
  CONSTRAINT customers_company_code_unique UNIQUE (company_id, customer_code),
  CONSTRAINT customers_credit_limit_non_negative CHECK (credit_limit >= 0),
  CONSTRAINT customers_payment_term_non_negative CHECK (payment_term_days >= 0)
);

CREATE INDEX customers_company_idx ON customers (company_id);

CREATE TABLE products (
  id uuid PRIMARY KEY,
  company_id uuid NOT NULL REFERENCES companies (id),
  sku varchar(40) NOT NULL,
  name varchar(160) NOT NULL,
  description varchar(500),
  category varchar(80),
  base_unit varchar(40) NOT NULL,
  sale_price numeric(19, 4) NOT NULL,
  currency_code varchar(3) NOT NULL,
  stock_alert_threshold numeric(19, 4) NOT NULL,
  is_active boolean NOT NULL,
  created_at timestamptz NOT NULL,
  updated_at timestamptz NOT NULL,
  CONSTRAINT products_company_sku_unique UNIQUE (company_id, sku),
  CONSTRAINT products_sale_price_non_negative CHECK (sale_price >= 0),
  CONSTRAINT products_alert_non_negative CHECK (stock_alert_threshold >= 0)
);

CREATE INDEX products_company_idx ON products (company_id);

CREATE TABLE product_units (
  id uuid PRIMARY KEY,
  company_id uuid NOT NULL REFERENCES companies (id),
  product_id uuid NOT NULL REFERENCES products (id),
  code varchar(40) NOT NULL,
  name varchar(80) NOT NULL,
  conversion_factor numeric(19, 4) NOT NULL,
  is_base boolean NOT NULL,
  sale_price numeric(19, 4),
  is_active boolean NOT NULL,
  created_at timestamptz NOT NULL,
  updated_at timestamptz NOT NULL,
  CONSTRAINT product_units_code_unique UNIQUE (product_id, code),
  CONSTRAINT product_units_factor_positive CHECK (conversion_factor > 0),
  CONSTRAINT product_units_price_non_negative CHECK (
    sale_price IS NULL OR sale_price >= 0
  )
);

CREATE INDEX product_units_company_idx ON product_units (company_id);
CREATE INDEX product_units_product_idx ON product_units (product_id);
