-- Local demo only. Not applied by the test or production profiles.
-- Emails match the Keycloak realm users. The subject is bound at first login.

INSERT INTO companies (
  id, trade_name, legal_name, address, phone, email,
  country_code, currency_code, time_zone, created_at, updated_at
) VALUES
  (
    '11111111-1111-4111-8111-111111111111',
    'Sahel Distribution',
    'Sahel Distribution SARL',
    'Dakar, Sénégal',
    '+221338000001',
    'contact@sahel.demo',
    'SN',
    'XOF',
    'Africa/Dakar',
    now(),
    now()
  ),
  (
    '22222222-2222-4222-8222-222222222222',
    'Teranga Grossiste',
    'Teranga Grossiste SUARL',
    'Thiès, Sénégal',
    '+221338000002',
    'contact@teranga.demo',
    'SN',
    'XOF',
    'Africa/Dakar',
    now(),
    now()
  );

INSERT INTO memberships (
  id, company_id, user_id, email, role, is_active, created_at, updated_at
) VALUES
  (
    'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa1',
    '11111111-1111-4111-8111-111111111111',
    NULL,
    'aicha@demo.sn',
    'ADMIN',
    true,
    now(),
    now()
  ),
  (
    'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa2',
    '11111111-1111-4111-8111-111111111111',
    NULL,
    'moussa@demo.sn',
    'SALES',
    true,
    now(),
    now()
  ),
  (
    'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa3',
    '22222222-2222-4222-8222-222222222222',
    NULL,
    'fatou@demo.sn',
    'ADMIN',
    true,
    now(),
    now()
  );
