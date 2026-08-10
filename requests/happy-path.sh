#!/usr/bin/env bash

set -euo pipefail

RAIZ="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$RAIZ"

echo "=== HAPPY PATH E2E ==="
echo

echo "1. Preparando Ledger sin fallos..."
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

echo "2. Reiniciando Orchestrator..."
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
echo "3. Ejecutando transferencia ACC-100 -> ACC-200 por 100 COP..."

RESPUESTA=$(curl -sS -X POST \
  http://localhost:8080/api/v1/transactions \
  -H "Content-Type: application/json" \
  -d '{
    "cuentaOrigen": "ACC-100",
    "cuentaDestino": "ACC-200",
    "monto": 100.00,
    "moneda": "COP"
  }')

echo "$RESPUESTA" | python3 -m json.tool

ID_TRANSACCION=$(printf '%s' "$RESPUESTA" \
  | python3 -c 'import json,sys; print(json.load(sys.stdin)["id"])')

ESTADO=$(printf '%s' "$RESPUESTA" \
  | python3 -c 'import json,sys; print(json.load(sys.stdin)["estado"])')

echo
echo "Transaction ID: $ID_TRANSACCION"

if [ "$ESTADO" != "COMPLETED" ]; then
  echo "ERROR: se esperaba COMPLETED pero se obtuvo $ESTADO"
  exit 1
fi

echo
echo "4. Consultando transaccion por GET..."

curl -sS \
  "http://localhost:8080/api/v1/transactions/$ID_TRANSACCION" \
  | python3 -m json.tool

echo
echo "5. Saldos reales en Ledger..."

docker exec bd-transacciones \
  psql -U libro_mayor -d bd_libro_mayor \
  -c "SELECT id, saldo_disponible, saldo_reservado, saldo_total
      FROM cuenta
      ORDER BY id;"

echo
echo "6. Reserva contable..."

docker exec bd-transacciones \
  psql -U libro_mayor -d bd_libro_mayor \
  -c "SELECT id_transaccion, cuenta_origen, cuenta_destino, monto, estado
      FROM reserva
      WHERE id_transaccion = '$ID_TRANSACCION';"

echo
echo "HAPPY PATH OK"
echo "SSE:"
echo "./requests/sse.sh $ID_TRANSACCION"
