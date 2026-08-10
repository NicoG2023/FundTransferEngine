INSERT INTO cuenta (
    id,
    saldo_disponible,
    saldo_reservado,
    saldo_total,
    moneda
)
VALUES (
    'ACC-100',
    1000.00,
    0.00,
    1000.00,
    'COP'
)
ON CONFLICT (id) DO NOTHING;

INSERT INTO cuenta (
    id,
    saldo_disponible,
    saldo_reservado,
    saldo_total,
    moneda
)
VALUES (
    'ACC-200',
    500.00,
    0.00,
    500.00,
    'COP'
)
ON CONFLICT (id) DO NOTHING;
