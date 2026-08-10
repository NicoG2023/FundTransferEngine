import { useState } from 'react'

import type {
  EventoTransaccion,
  RespuestaTransaccion,
} from '../tipos/transaccion'
import {
  formatearFecha,
  formatearMonto,
} from '../utilidades/formato'
import { TimelineTransaccion } from './TimelineTransaccion'

interface DetalleTransaccionProps {
  transaccion: RespuestaTransaccion
  eventos: EventoTransaccion[]
}

export function DetalleTransaccion({
  transaccion,
  eventos,
}: DetalleTransaccionProps) {
  const [idCopiado, setIdCopiado] = useState(false)

  const copiarId = async () => {
    try {
      await navigator.clipboard.writeText(transaccion.id)

      setIdCopiado(true)

      window.setTimeout(() => {
        setIdCopiado(false)
      }, 1500)
    } catch {
      setIdCopiado(false)
    }
  }

  return (
    <section className="tarjeta detalle-transaccion">
      <div className="encabezado-seccion">
        <div>
          <span className="etiqueta-seccion">
            Transacción actual
          </span>

          <h2>Detalle de la transferencia</h2>
        </div>

        <span
          className={`estado estado-${transaccion.estado.toLowerCase()}`}
        >
          {transaccion.estado}
        </span>
      </div>

      <div className="detalle-grid">
        <div className="dato">
          <span className="dato-etiqueta">
            Cuenta origen
          </span>

          <strong>{transaccion.cuentaOrigen}</strong>
        </div>

        <div className="dato">
          <span className="dato-etiqueta">
            Cuenta destino
          </span>

          <strong>{transaccion.cuentaDestino}</strong>
        </div>

        <div className="dato">
          <span className="dato-etiqueta">
            Monto
          </span>

          <strong>
            {formatearMonto(
              transaccion.monto,
              transaccion.moneda,
            )}
          </strong>
        </div>

        <div className="dato">
          <span className="dato-etiqueta">
            Estado
          </span>

          <strong>{transaccion.estado}</strong>
        </div>

        <div className="dato">
          <span className="dato-etiqueta">
            Creada
          </span>

          <strong>
            {formatearFecha(transaccion.fechaCreacion)}
          </strong>
        </div>

        <div className="dato">
          <span className="dato-etiqueta">
            Última actualización
          </span>

          <strong>
            {formatearFecha(
              transaccion.fechaActualizacion,
            )}
          </strong>
        </div>
      </div>

      <div className="identificador-transaccion">
        <div className="identificador-encabezado">
          <span className="dato-etiqueta">
            ID de transacción
          </span>

          <button
            className="boton-copiar"
            type="button"
            onClick={copiarId}
          >
            {idCopiado ? 'Copiado' : 'Copiar ID'}
          </button>
        </div>

        <code>{transaccion.id}</code>
      </div>

      <TimelineTransaccion eventos={eventos} />
    </section>
  )
}
