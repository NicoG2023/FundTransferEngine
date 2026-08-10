#!/usr/bin/env bash

set -euo pipefail

if [ "$#" -ne 1 ]; then
  echo "Uso:"
  echo "  ./requests/sse.sh <transactionId>"
  exit 1
fi

ID_TRANSACCION="$1"

echo "=== SSE TRANSACCION ==="
echo "Transaction ID: $ID_TRANSACCION"
echo

curl -N \
  "http://localhost:8080/api/v1/transactions/$ID_TRANSACCION/events"
