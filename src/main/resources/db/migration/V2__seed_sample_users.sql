INSERT INTO users (username, email, first_name, last_name, active, extra_data)
VALUES
    (
        'alice',
        'alice@example.com',
        'Alice',
        'Johnson',
        TRUE,
        '{"department": "Engineering", "bonus": 5000, "metrics": {"score": 85}}'::jsonb
    ),
    (
        'bob',
        'bob@example.com',
        'Bob',
        'Smith',
        TRUE,
        '{"department": "Sales", "bonus": 3000, "commission": 1200}'::jsonb
    ),
    (
        'carol',
        'carol@example.com',
        'Carol',
        'Williams',
        TRUE,
        '{"department": "Engineering", "bonus": "4500", "tags": ["remote"]}'::jsonb
    ),
    (
        'dave',
        'dave@example.com',
        'Dave',
        'Brown',
        FALSE,
        '{"department": "Support", "bonus": 2000}'::jsonb
    );
