#!/usr/bin/env bash

set -euo pipefail

RAIZ="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$RAIZ"

echo "=== FONDOS INSUFICIENTES E2E ==="
echo

echo "1. Preparando Ledger..."
FALLO_CONFIRMACION=0 docker compose --env-file .env \
  up -d --force-recreate servicio-libro-mayor

echo "Esperando gRPC del Ledger..."
for i in {1..30}; do
  if docker compose logs --no-color servicio-libro-mayor 2>&1 \
      | grep -q "Started gRPC server"; then
    break
  fi

  if [ "$i" -eq 30 ]; then
    echo "ERROR: el Ledger no inicio correctamente."
    exit 1
  fi

  sleep 1
done

docker compose restart orquestador-transacciones >/dev/null

echo "Esperando Orchestrator..."
for i in {1..30}; do
  if curl -fsS http://localhost:8080/q/health/ready >/dev/null 2>&1; then
    break
  fi

  if [ "$i" -eq 30 ]; then
    echo "ERROR: el Orchestrator no esta listo."
    exit 1
  fi

  sleep 1
done

echo
echo "2. Intentando transferir 1100 COP desde ACC-100..."

ARCHIVO_RESPUESTA=$(mktemp)
trap 'rm -f "$ARCHIVO_RESPUESTA"' EXIT

CODIGO_HTTP=$(curl -sS \
  -o "$ARCHIVO_RESPUESTA" \
  -w "%{http_code}" \
  -X POST \
  http://localhost:8080/api/v1/transactions \
  -H "Content-Type: application/json" \
  -d '{
    "cuentaOrigen": "ACC-100",
    "cuentaDestino": "ACC-200",
    "monto": 1100.00,
    "moneda": "COP"
  }')

cat "$ARCHIVO_RESPUESTA" | python3 -m json.tool

echo
echo "HTTP Status: $CODIGO_HTTP"

if [ "$CODIGO_HTTP" != "422" ]; then
  echo "ERROR: se esperaba HTTP 422."
  exit 1
fi

ID_TRANSACCION=$(docker exec bd-transacciones \
  psql -U orquestador -d bd_orquestador -At \
  -c "SELECT id
      FROM transaccion
      WHERE monto = 1100.00
      ORDER BY fecha_creacion DESC
      LIMIT 1;")

echo "Transaction ID: $ID_TRANSACCION"

echo
echo "3. Estado persistido en Orchestrator..."

docker exec bd-transacciones \
  psql -U orquestador -d bd_orquestador \
  -c "SELECT id, monto, estado
      FROM transaccion
      WHERE id = '$ID_TRANSACCION';"

ESTADO=$(docker exec bd-transacciones \
  psql -U orquestador -d bd_orquestador -At \
  -c "SELECT estado
      FROM transaccion
      WHERE id = '$ID_TRANSACCION';")

if [ "$ESTADO" != "REJECTED" ]; then
  echo "ERROR: se esperaba REJECTED pero se obtuvo $ESTADO"
  exit 1
fi

echo
echo "4. Verificando que los saldos no cambiaron..."

docker exec bd-transacciones \
  psql -U libro_mayor -d bd_libro_mayor \
  -c "SELECT id, saldo_disponible, saldo_reservado, saldo_total
      FROM cuenta
      ORDER BY id;"

echo
echo "5. Verificando que NO existe reserva..."

docker exec bd-transacciones \
  psql -U libro_mayor -d bd_libro_mayor \
  -c "SELECT id_transaccion, monto, estado
      FROM reserva
      WHERE id_transaccion = '$ID_TRANSACCION';"

echo
echo "FONDOS INSUFICIENTES OK"
echo "SSE:"
echo "./requests/sse.sh $ID_TRANSACCION"
