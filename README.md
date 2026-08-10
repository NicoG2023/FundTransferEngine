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

## Preparación Cloud-Native

La solución incluye configuración orientada a un despliegue posterior en Kubernetes, como **AWS EKS**, manteniendo separados los aspectos de configuración, salud, recursos y observabilidad distribuida.

### Kubernetes

El archivo:

```text
k8s-manifests.yaml
```

contiene manifiestos de ejemplo para desplegar los dos microservicios.

Se definen:

* `Deployment` para `orquestador-transacciones`;
* `Service` para `orquestador-transacciones`;
* `Deployment` para `servicio-libro-mayor`;
* `Service` interno para `servicio-libro-mayor`;
* `ConfigMap` para configuración compartida;
* `Secret` de ejemplo para credenciales de base de datos.

El Ledger mantiene su comunicación gRPC interna mediante un `Service` de tipo `ClusterIP`, por lo que no se expone directamente fuera del clúster.

La comunicación mantiene el mismo modelo utilizado en Docker Compose:

```text
Cliente externo
      |
      | HTTP
      v
orquestador-transacciones
      |
      | gRPC :9000
      v
servicio-libro-mayor
      |
      v
PostgreSQL
```

Las imágenes especificadas en los manifiestos son referencias de ejemplo:

```text
fund-transfer-engine/orquestador-transacciones:latest
fund-transfer-engine/servicio-libro-mayor:latest
```

En un despliegue real estas imágenes podrían publicarse en un registry como Amazon ECR y ser consumidas posteriormente por EKS.

### Health Checks

Ambos microservicios utilizan **SmallRye Health** y exponen los endpoints nativos de Quarkus:

```text
/q/health/live
/q/health/ready
```

Los manifiestos Kubernetes configuran estos endpoints como `livenessProbe` y `readinessProbe`.

`livenessProbe` permite detectar si el proceso dejó de funcionar correctamente y debe ser reiniciado.

`readinessProbe` determina si la instancia está preparada para recibir tráfico.

Configuración utilizada:

```yaml
livenessProbe:
  httpGet:
    path: /q/health/live
    port: http
  initialDelaySeconds: 10
  periodSeconds: 10
  timeoutSeconds: 3
  failureThreshold: 3

readinessProbe:
  httpGet:
    path: /q/health/ready
    port: http
  initialDelaySeconds: 10
  periodSeconds: 10
  timeoutSeconds: 3
  failureThreshold: 3
```

Con Docker Compose, los endpoints del Orchestrator pueden comprobarse manualmente:

```bash
curl http://localhost:8080/q/health/ready
curl http://localhost:8080/q/health/live
```

El Ledger también dispone de estos endpoints, pero permanece accesible únicamente dentro de la red interna.

### Resources Requests & Limits

Los Deployments establecen recursos explícitos para evitar que un contenedor pueda consumir recursos del nodo de forma ilimitada y para proporcionar información al scheduler de Kubernetes.

Configuración utilizada por cada microservicio:

```yaml
resources:
  requests:
    cpu: 250m
    memory: 256Mi
  limits:
    cpu: "1"
    memory: 512Mi
```

Los `requests` representan los recursos utilizados por Kubernetes para planificar el Pod, mientras que los `limits` establecen el máximo permitido para el contenedor.

Estos valores son una configuración inicial de referencia y deberían ajustarse en un entorno productivo a partir de métricas reales de carga y consumo.

### Observabilidad distribuida

Para correlacionar una transferencia durante su recorrido entre los microservicios se implementó propagación de un identificador de traza mediante `X-Trace-Id`.

El flujo es:

```text
Cliente
  |
  | HTTP
  | X-Trace-Id
  v
transaction-orchestrator
  |
  | metadata gRPC
  | x-trace-id
  v
account-ledger-service
```

Cuando el cliente envía:

```http
X-Trace-Id: prueba-observabilidad-001
```

el Orchestrator reutiliza ese identificador durante el procesamiento de la Saga.

Si el cliente no proporciona el header, el Orchestrator genera automáticamente un UUID que se utiliza como identificador de correlación.

El `traceId` también se incluye en la respuesta HTTP:

```http
X-Trace-Id: prueba-observabilidad-001
```

Esto permite que un consumidor pueda relacionar una respuesta con los logs generados durante su procesamiento.

#### Propagación HTTP → Saga

El recurso REST obtiene el `X-Trace-Id` entrante y lo pasa al servicio encargado de ejecutar la Saga.

De esta forma, las operaciones asociadas a una misma transferencia mantienen el identificador durante estados como:

```text
PENDING
→ RESERVED
→ COMPLETED
```

o durante un flujo de compensación:

```text
PENDING
→ RESERVED
→ fallo de confirmación
→ compensación
→ CANCELLED_COMPENSATED
```

#### Propagación Saga → gRPC

Antes de realizar una llamada al Ledger, el Orchestrator almacena temporalmente el identificador utilizando el contexto gRPC.

`ContextoTraceIdGrpcCliente` mantiene el identificador correspondiente a la operación actual y `InterceptorTraceIdGrpcCliente` lo incorpora a la metadata de la llamada:

```text
x-trace-id
```

Esto mantiene la propagación como una preocupación transversal y evita acoplar el contrato Protocol Buffers a detalles de observabilidad.

No es necesario agregar `traceId` a los mensajes `.proto`.

#### Recepción en el Ledger

El `account-ledger-service` utiliza un interceptor gRPC para leer:

```text
x-trace-id
```

de la metadata recibida.

El identificador queda disponible durante la ejecución de operaciones como:

```text
ReserveFunds
ConfirmTransaction
CompensateTransaction
```

y es incluido en los logs del servicio.

Esto permite observar una misma operación distribuida, por ejemplo:

```text
transaction-orchestrator:
[traceId=prueba-observabilidad-001] Enviando ReserveFunds...
[traceId=prueba-observabilidad-001] Enviando ConfirmTransaction...

account-ledger-service:
[traceId=prueba-observabilidad-001] ReserveFunds recibido...
[traceId=prueba-observabilidad-001] ConfirmTransaction recibido...
```

El mismo identificador puede seguirse desde la petición HTTP inicial hasta las operaciones internas realizadas por el Ledger.

### Validación de trazabilidad

La propagación puede comprobarse enviando explícitamente un identificador:

```bash
curl -i \
  -X POST http://localhost:8080/api/v1/transactions \
  -H "Content-Type: application/json" \
  -H "X-Trace-Id: prueba-observabilidad-001" \
  -d '{
    "cuentaOrigen": "ACC-100",
    "cuentaDestino": "ACC-200",
    "monto": 100.00,
    "moneda": "COP"
  }'
```

Después pueden consultarse los logs de ambos servicios:

```bash
docker compose logs orquestador-transacciones
docker compose logs servicio-libro-mayor
```

En ambos debe aparecer:

```text
traceId=prueba-observabilidad-001
```

También puede omitirse `X-Trace-Id` en la petición. En ese caso el Orchestrator genera el identificador y lo devuelve en el header de respuesta.

### Alcance de observabilidad

Para el alcance actual se implementó un identificador de correlación propagado explícitamente entre HTTP y gRPC, suficiente para seguir una transferencia entre los dos microservicios.

En un entorno productivo esta estrategia podría evolucionar hacia una plataforma completa de observabilidad distribuida basada en **OpenTelemetry**, utilizando trazas estándar, un collector y una plataforma de visualización, sin modificar la lógica de negocio de la Saga.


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
