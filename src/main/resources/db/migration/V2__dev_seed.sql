INSERT INTO roles(name) VALUES
  ('ORG_ADMIN'),
  ('MANAGER'),
  ('AUDITOR'),
  ('SUPPORT')
ON CONFLICT DO NOTHING;

-- admin@demo.com / admin123
INSERT INTO users(id, email, password_hash, display_name)
VALUES (
  '11111111-1111-1111-1111-111111111111',
  'admin@demo.com',
  '$2b$12$9cU.CYIaqXcmrWjzoySUteNr4k0wCPu1UXGjnFCIjJS6g2Zfxhpxu',
  'Demo Admin'
)
ON CONFLICT (email) DO NOTHING;

INSERT INTO user_roles(user_id, role_name)
VALUES
  ('11111111-1111-1111-1111-111111111111', 'ORG_ADMIN'),
  ('11111111-1111-1111-1111-111111111111', 'AUDITOR')
ON CONFLICT DO NOTHING;

INSERT INTO organizations(id, name)
VALUES ('00000000-0000-0000-0000-000000000001', 'Demo Org')
ON CONFLICT DO NOTHING;
