import type {
  EstadoTransaccion,
  EventoTransaccion,
} from '../tipos/transaccion'
import { formatearFecha } from '../utilidades/formato'
interface TimelineTransaccionProps {
  eventos: EventoTransaccion[]
}

const etiquetasEstado: Record<EstadoTransaccion, string> = {
  PENDING: 'Pendiente',
  RESERVED: 'Fondos reservados',
  COMPLETED: 'Completada',
  REJECTED: 'Rechazada',
  CANCELLED_COMPENSATED: 'Cancelada y compensada',
}

function claseEstado(estado: EstadoTransaccion) {
  return `timeline-estado timeline-estado-${estado.toLowerCase()}`
}

export function TimelineTransaccion({
  eventos,
}: TimelineTransaccionProps) {
  if (eventos.length === 0) {
    return (
      <section className="timeline">
        <div className="timeline-encabezado">
          <h3>Evolución de la transacción</h3>
        </div>

        <p className="timeline-vacio">
          No hay eventos disponibles para esta transacción
          en la sesión actual.
        </p>
      </section>
    )
  }

  return (
    <section className="timeline">
      <div className="timeline-encabezado">
        <h3>Evolución de la transacción</h3>

        <span className="timeline-contador">
          {eventos.length} {eventos.length === 1 ? 'evento' : 'eventos'}
        </span>
      </div>

      <ol className="timeline-lista">
        {eventos.map((evento, indice) => {
          const esUltimo = indice === eventos.length - 1

          return (
            <li
              className="timeline-item"
              key={`${evento.idTransaccion}-${evento.estado}-${indice}`}
            >
              <div className="timeline-indicador">
                <span className={claseEstado(evento.estado)} />

                {!esUltimo && (
                  <span className="timeline-linea" />
                )}
              </div>

              <div className="timeline-contenido">
                <div className="timeline-evento-encabezado">
                  <strong>
                    {etiquetasEstado[evento.estado]}
                  </strong>

                  <span className="timeline-codigo">
                    {evento.estado}
                  </span>
                </div>

                <time
                  className="timeline-fecha"
                  dateTime={evento.fecha}
                >
                  {formatearFecha(evento.fecha)}
                </time>
              </div>
            </li>
          )
        })}
      </ol>
    </section>
  )
}
