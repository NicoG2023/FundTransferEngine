#!/usr/bin/env bash

set -euo pipefail

RAIZ_PROYECTO="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$RAIZ_PROYECTO"

echo "=== COMPENSACION E2E ==="
echo

echo "1. Forzando fallo de ConfirmTransaction..."

FALLO_CONFIRMACION=1 docker compose --env-file .env \
    up -d --force-recreate servicio-libro-mayor


echo "Esperando gRPC del Ledger..."

for intento in {1..30}; do
    if docker compose logs --no-color servicio-libro-mayor 2>&1 \
        | grep -q "Started gRPC server"; then
        break
    fi

    if [ "$intento" -eq 30 ]; then
        echo "ERROR: el Ledger no inicio correctamente."
        exit 1
    fi

    sleep 1
done


echo "2. Reiniciando Orchestrator para limpiar Circuit Breaker..."

docker compose restart orquestador-transacciones >/dev/null

echo "Esperando Orchestrator..."

for intento in {1..30}; do
    if curl -fsS http://localhost:8080/q/health/ready >/dev/null 2>&1; then
        break
    fi

    if [ "$intento" -eq 30 ]; then
        echo "ERROR: el Orchestrator no esta listo."
        exit 1
    fi

    sleep 1
done


echo
echo "3. Ejecutando transferencia que sera compensada..."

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

if [ "$ESTADO" != "CANCELLED_COMPENSATED" ]; then
    echo "ERROR: se esperaba CANCELLED_COMPENSATED pero se obtuvo $ESTADO"
    exit 1
fi


echo
echo "4. Intentos reales de ConfirmTransaction recibidos por Ledger..."

docker compose logs --no-color servicio-libro-mayor \
    | grep "ConfirmTransaction recibido para la transaccion $ID_TRANSACCION" \
    || true

INTENTOS_CONFIRMACION=$(docker compose logs --no-color servicio-libro-mayor \
    | grep -c "ConfirmTransaction recibido para la transaccion $ID_TRANSACCION" \
    || true)

echo
echo "Total ConfirmTransaction recibidos: $INTENTOS_CONFIRMACION"

if [ "$INTENTOS_CONFIRMACION" -ne 3 ]; then
    echo "ERROR: se esperaban 3 intentos de ConfirmTransaction."
    exit 1
fi


echo
echo "5. Evidencia de Fallback..."

docker compose logs --no-color orquestador-transacciones \
    | grep "Se agotaron los mecanismos de resiliencia para la transaccion $ID_TRANSACCION" \
    || true


echo
echo "6. Estado final en Orchestrator..."

docker exec bd-transacciones \
    psql -U orquestador -d bd_orquestador \
    -c "SELECT id, monto, estado
        FROM transaccion
        WHERE id = '$ID_TRANSACCION';"


echo
echo "7. Reserva compensada..."

docker exec bd-transacciones \
    psql -U libro_mayor -d bd_libro_mayor \
    -c "SELECT id_transaccion, cuenta_origen, cuenta_destino, monto, estado
        FROM reserva
        WHERE id_transaccion = '$ID_TRANSACCION';"


echo
echo "8. Verificando restauracion de saldos..."

docker exec bd-transacciones \
    psql -U libro_mayor -d bd_libro_mayor \
    -c "SELECT id, saldo_disponible, saldo_reservado, saldo_total
        FROM cuenta
        ORDER BY id;"


echo
echo "COMPENSACION OK"

echo "SSE:"
echo "./requests/sse.sh $ID_TRANSACCION"

echo
echo "Para volver al modo normal:"
echo "FALLO_CONFIRMACION=0 docker compose --env-file .env up -d --force-recreate servicio-libro-mayor"
