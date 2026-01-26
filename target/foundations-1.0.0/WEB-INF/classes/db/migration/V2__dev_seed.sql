INSERT INTO foundations_control.users (
    user_id,
    org_id,
    email,
    password_hash,
    status
) VALUES (
    '00000000-0000-0000-0000-000000000001',
    '00000000-0000-0000-0000-000000000001',
    'admin@foundations.dev',
    '$argon2id$v=19$m=65536,t=3,p=4$JHk1c0Q1c2pVV2ZrT2lJcw$Q2l1RER0L3ZlWEJkM3J1WmVZV0FvN1E',
    'ACTIVE'
);
