#!/usr/bin/env bash

set -euo pipefail

echo "=== STREAM SSE GLOBAL ==="
echo
echo "Escuchando cambios de estado de las transacciones..."
echo "Presiona Ctrl+C para cerrar el stream."
echo

curl -N \
  -H "Accept: text/event-stream" \
  "http://localhost:8080/api/v1/transactions/stream"
