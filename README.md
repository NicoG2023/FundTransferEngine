# FundTransferEngine

Motor transaccional distribuido para transferencias de fondos construido con **Java 21**, **Quarkus 3.x**, **gRPC**, **PostgreSQL**, **Virtual Threads**, **Programación Reactiva** y el patrón **Saga Orchestrator**.

La solución está compuesta por dos microservicios con responsabilidades y modelos de concurrencia diferentes:

* **transaction-orchestrator**: punto de entrada HTTP, coordinación de la Saga, resiliencia y publicación de eventos.
* **account-ledger-service**: libro mayor contable responsable de saldos, reservas, confirmaciones y compensaciones.

## Arquitectura

```text
                         CLIENTE
                            |
                            | HTTP / SSE
                            v
                +-------------------------+
                | transaction-orchestrator|
                |-------------------------|
                | REST API                |
                | Virtual Threads         |
                | Saga Orchestrator       |
                | Fault Tolerance         |
                | SSE                     |
                +-----------+-------------+
                            |
                            | gRPC
                            v
                +-------------------------+
                | account-ledger-service  |
                |-------------------------|
                | Hibernate Reactive      |
                | Mutiny                  |
                | Gestión contable        |
                | Reservas / Compensación |
                +-----------+-------------+
                            |
                            v
                       PostgreSQL
```

El `transaction-orchestrator` es el único microservicio expuesto al cliente. El `account-ledger-service` se comunica únicamente a través de la red interna de Docker mediante gRPC.

## Estructura del proyecto

```text
FundTransferEngine/
├── contratos-transaccion/
├── transaction-orchestrator/
├── account-ledger-service/
├── docker/
│   └── postgres/
├── requests/
├── docker-compose.yml
├── .env.example
├── pom.xml
├── mvnw
└── mvnw.cmd
```

### contratos-transaccion

Módulo compartido que contiene el contrato Protocol Buffers utilizado por ambos microservicios.

Define las operaciones gRPC:

* `ReserveFunds`
* `ConfirmTransaction`
* `CompensateTransaction`

### transaction-orchestrator

Responsable de:

* exponer la API REST;
* generar y persistir las transacciones;
* coordinar la Saga;
* invocar al Ledger mediante gRPC;
* aplicar políticas de resiliencia;
* publicar cambios de estado mediante SSE.

Utiliza un modelo imperativo apoyado en **Virtual Threads**, adecuado para las operaciones de I/O del orquestador manteniendo un flujo secuencial y legible.

### account-ledger-service

Responsable de:

* administrar cuentas y saldos;
* reservar temporalmente fondos;
* confirmar transferencias;
* liberar fondos mediante compensación;
* simular fallos transitorios durante `ConfirmTransaction`.

Utiliza **Hibernate Reactive**, **Reactive PostgreSQL** y **Mutiny**, evitando operaciones bloqueantes en el núcleo contable.

## Estados de una transacción

La máquina de estados del Orchestrator contempla los siguientes estados:

```text
                    +----------+
                    | PENDING  |
                    +----+-----+
                         |
             +-----------+-----------+
             |                       |
             v                       v
        +----------+             +----------+
        | RESERVED |             | REJECTED |
        +----+-----+             +----------+
             |
       +-----+-----+
       |           |
       v           v
+-----------+  +----------------------+
| COMPLETED |  | CANCELLED_COMPENSATED|
+-----------+  +----------------------+
```

### Happy Path

```text
PENDING
→ ReserveFunds
→ RESERVED
→ ConfirmTransaction
→ COMPLETED
```

### Fondos insuficientes

```text
PENDING
→ ReserveFunds
→ STATUS_INSUFFICIENT_FUNDS
→ REJECTED
```

En este caso no se crea una reserva ni se modifica ningún saldo.

### Compensación

```text
PENDING
→ ReserveFunds
→ RESERVED
→ ConfirmTransaction
→ fallo transitorio
→ Retry
→ Retry
→ Fallback
→ CompensateTransaction
→ CANCELLED_COMPENSATED
```

La compensación libera el dinero previamente reservado y restaura el saldo disponible de la cuenta origen.

## Resiliencia

La llamada `ConfirmTransaction` está protegida utilizando **SmallRye Fault Tolerance**:

* `@Retry(maxRetries = 2)`
* `@Timeout(1500)`
* `@CircuitBreaker`
* `@Bulkhead(10)`
* `@Fallback`

Los reintentos se aplican únicamente a errores considerados transitorios, principalmente:

* `UNAVAILABLE`
* `DEADLINE_EXCEEDED`

Los rechazos de negocio, como fondos insuficientes, no son reintentados.

Con `maxRetries = 2`, una confirmación puede ejecutarse como máximo tres veces:

```text
Intento inicial
→ Retry #1
→ Retry #2
→ Fallback
```

Si los mecanismos de resiliencia se agotan después de haber reservado fondos, el Orchestrator ejecuta automáticamente `CompensateTransaction`.

## API REST

### Crear transferencia

```http
POST /api/v1/transactions
```

Ejemplo:

```json
{
  "cuentaOrigen": "ACC-100",
  "cuentaDestino": "ACC-200",
  "monto": 100.00,
  "moneda": "COP"
}
```

Respuesta exitosa:

```json
{
  "id": "<uuid>",
  "cuentaOrigen": "ACC-100",
  "cuentaDestino": "ACC-200",
  "monto": 100.00,
  "moneda": "COP",
  "estado": "COMPLETED"
}
```

### Consultar transferencia

```http
GET /api/v1/transactions/{id}
```

### Eventos SSE

El Orchestrator expone un stream global de eventos transaccionales:

```http
GET /api/v1/transactions/stream
```

Ejemplo de Happy Path:

```text
PENDING
RESERVED
COMPLETED
```

Ejemplo de rechazo:

```text
PENDING
REJECTED
```

Ejemplo de compensación:

```text
PENDING
RESERVED
CANCELLED_COMPENSATED
```

Los eventos son publicados internamente mediante **SmallRye Reactive Messaging**.

## Persistencia

Se utiliza una única instancia física de PostgreSQL con dos bases lógicas independientes:

```text
bd_orquestador
└── usuario: orquestador

bd_libro_mayor
└── usuario: libro_mayor
```

Cada microservicio accede exclusivamente a su propia base de datos.

### Cuentas iniciales

Para los escenarios E2E se inicializan:

```text
ACC-100 = 1000.00 COP
ACC-200 =  500.00 COP
```

El perfil `e2e` del Ledger recrea su esquema y carga estos datos conocidos, permitiendo ejecutar escenarios de integración de forma reproducible.

## Ejecución con Docker Compose

### 1. Crear configuración local

```bash
cp .env.example .env
```

### 2. Compilar los módulos

Los Dockerfiles JVM utilizan los artefactos de `target/quarkus-app`, por lo que primero debe compilarse el proyecto:

```bash
./mvnw clean package -DskipTests
```

### 3. Construir y levantar el entorno

```bash
docker compose --env-file .env up -d --build
```

### 4. Verificar contenedores

```bash
docker compose ps
```

El Orchestrator queda disponible en:

```text
http://localhost:8080
```

El Ledger no publica su interfaz gRPC al host. La comunicación se realiza internamente mediante:

```text
servicio-libro-mayor:9000
```

## Health Checks

### Orchestrator

Readiness:

```bash
curl http://localhost:8080/q/health/ready
```

Liveness:

```bash
curl http://localhost:8080/q/health/live
```

El Ledger también utiliza SmallRye Health, pero sus endpoints permanecen disponibles únicamente dentro de la red interna de contenedores.

## Pruebas automatizadas

Ejecutar toda la suite:

```bash
./mvnw clean verify
```

La suite actual valida lógica de dominio y componentes de integración de ambos microservicios.

Los tests de Quarkus utilizan un puerto HTTP dinámico para evitar conflictos con el entorno Docker:

```properties
%test.quarkus.http.test-port=0
```

## Pruebas E2E reales

Además de la suite automatizada, se validaron flujos completos sin mocks:

```text
Cliente
→ HTTP
→ transaction-orchestrator
→ Saga
→ gRPC
→ account-ledger-service
→ PostgreSQL
```

### Escenario 1 — Happy Path

Resultado validado:

```text
PENDING
→ RESERVED
→ COMPLETED
```

Comportamiento contable:

```text
ACC-100: 1000.00 → 900.00
ACC-200:  500.00 → 600.00
```

La reserva queda `CONFIRMADA`.

### Escenario 2 — Fondos insuficientes

Se intenta transferir un monto superior al saldo disponible.

Resultado:

```text
HTTP 422
STATUS_INSUFFICIENT_FUNDS
PENDING → REJECTED
```

Se verificó que:

* no se crea una reserva;
* no se modifica el saldo origen;
* no se modifica el saldo destino.

### Escenario 3 — Compensación

La variable:

```text
CONTABILIDAD_FALLO_CONFIRMACION=1
```

permite forzar el fallo de `ConfirmTransaction`.

Se verificó la secuencia:

```text
ReserveFunds
→ RESERVED
→ ConfirmTransaction #1 → UNAVAILABLE
→ ConfirmTransaction #2 → UNAVAILABLE
→ ConfirmTransaction #3 → UNAVAILABLE
→ Fallback
→ CompensateTransaction
→ CANCELLED_COMPENSATED
```

El Ledger recibe las tres llamadas reales a `ConfirmTransaction`.

Después de la compensación:

```text
ACC-100 = 1000.00
ACC-200 =  500.00
saldo reservado = 0.00
reserva = COMPENSADA
```

Esto demuestra que una falla después de reservar fondos no deja dinero bloqueado.

## Simulación de fallos

La probabilidad de fallo temporal de `ConfirmTransaction` se controla mediante:

```properties
contabilidad.fallo-confirmacion
```

En Docker:

```text
CONTABILIDAD_FALLO_CONFIRMACION
```

Valores útiles:

```text
0   → nunca falla
1   → siempre falla
0.25 → 25 % de probabilidad
```

Para una prueba E2E determinista:

```text
FALLO_CONFIRMACION=0
```

Para forzar compensación:

```text
FALLO_CONFIRMACION=1
```

## ADR — Decisiones arquitectónicas

### ADR-001 — gRPC para comunicación interna

Se eligió **gRPC** entre el Orchestrator y el Ledger debido a que la comunicación es interna, fuertemente tipada y de baja latencia.

Protocol Buffers permite mantener un contrato explícito entre servicios y evita acoplar el Ledger a la API HTTP externa.

### ADR-002 — Virtual Threads en el Orchestrator

El Orchestrator utiliza `@RunOnVirtualThread` porque su trabajo está dominado por operaciones de I/O:

* llamadas gRPC;
* acceso JDBC;
* coordinación de la Saga.

Los Virtual Threads permiten conservar un modelo imperativo fácil de leer sin dedicar un hilo de plataforma a cada solicitud concurrente.

Esto reduce la complejidad frente a implementar el Orchestrator completamente de forma reactiva.

### ADR-003 — Programación reactiva en el Ledger

El Ledger utiliza Hibernate Reactive, Reactive PostgreSQL y Mutiny.

El servicio contable concentra operaciones frecuentes de persistencia y puede manejar concurrencia sin bloquear los event loops de Vert.x.

Esta separación también permite demostrar de forma explícita los dos modelos de concurrencia solicitados por el ejercicio.

### ADR-004 — Saga Orchestrator

No se utiliza una transacción distribuida entre las dos bases.

El Orchestrator mantiene explícitamente el estado de la transferencia y coordina las acciones sobre el Ledger.

Si una confirmación falla después de reservar dinero, se ejecuta una operación compensatoria:

```text
CompensateTransaction
```

Esto permite mantener consistencia eventual sin depender de transacciones XA entre microservicios.

### ADR-005 — Bases lógicas separadas

Cada microservicio es propietario de sus datos.

Aunque ambos utilizan una misma instancia física de PostgreSQL para simplificar la ejecución local, trabajan sobre bases y usuarios independientes.

Esto evita que un servicio acceda directamente a las tablas del otro.

## Consideraciones

Esta implementación prioriza una solución clara y reproducible para el ejercicio técnico.

El perfil `e2e` utiliza recreación del esquema del Ledger para disponer de saldos iniciales deterministas. En un entorno productivo, la evolución del esquema debería gestionarse mediante migraciones versionadas y no mediante `drop-and-create`.

El stream SSE actual es un flujo en memoria asociado al proceso del Orchestrator y publica únicamente eventos ocurridos mientras el consumidor está conectado. En un entorno distribuido con múltiples réplicas podría evolucionarse hacia un broker externo o un mecanismo persistente con capacidad de replay, pero esto se mantiene fuera del alcance actual para evitar complejidad innecesaria.
