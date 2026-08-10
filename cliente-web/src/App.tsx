import { useState } from 'react'

import { ConsultaTransaccion } from './componentes/ConsultaTransaccion'
import { DetalleTransaccion } from './componentes/DetalleTransaccion'
import { FormularioTransferencia } from './componentes/FormularioTransferencia'
import { useEventosTransacciones } from './hooks/useEventosTransacciones'
import type { RespuestaTransaccion } from './tipos/transaccion'

function App() {
  const [transaccionActual, setTransaccionActual] =
    useState<RespuestaTransaccion | null>(null)

  const {
    eventos,
    estadoConexion,
    error: errorSse,
  } = useEventosTransacciones()

  const eventosTransaccionActual = transaccionActual
    ? eventos.filter(
        (evento) =>
          evento.idTransaccion === transaccionActual.id,
      )
    : []

  return (
    <div className="app">
      <header className="cabecera">
        <div className="contenedor">
          <div>
            <span className="producto">Fund Transfer Engine</span>
            <h1>Motor de transferencias</h1>
            <p>
              Cliente web para ejecución y seguimiento de
              transacciones distribuidas.
            </p>
          </div>

          <div
            className={`conexion conexion-${estadoConexion}`}
          >
            <span className="conexion-indicador" />
            SSE {estadoConexion}
          </div>
        </div>
      </header>

      <main className="contenedor contenido">
        {errorSse && (
          <div className="alerta alerta-advertencia">
            {errorSse}
          </div>
        )}

        <div className="acciones-grid">
          <FormularioTransferencia
            onTransaccionCreada={setTransaccionActual}
          />

          <ConsultaTransaccion
            onTransaccionConsultada={setTransaccionActual}
          />
        </div>

        {transaccionActual ? (
          <DetalleTransaccion
            transaccion={transaccionActual}
            eventos={eventosTransaccionActual}
          />
        ) : (
          <section className="tarjeta estado-vacio">
            <h2>Sin transacción seleccionada</h2>
            <p>
              Crea una nueva transferencia o consulta una existente
              para visualizar su información.
            </p>
          </section>
        )}
      </main>
    </div>
  )
}

export default App
