import { useState, type FormEvent } from 'react'

import {
  ErrorApi,
  consultarTransaccion,
  crearTransaccion,
} from '../servicios/transacciones'
import type {
  RespuestaTransaccion,
  SolicitudTransaccion,
} from '../tipos/transaccion'

interface FormularioTransferenciaProps {
  onTransaccionCreada: (transaccion: RespuestaTransaccion) => void
}

const solicitudInicial: SolicitudTransaccion = {
  cuentaOrigen: 'ACC-100',
  cuentaDestino: 'ACC-200',
  monto: 100,
  moneda: 'COP',
}

export function FormularioTransferencia({
  onTransaccionCreada,
}: FormularioTransferenciaProps) {
  const [solicitud, setSolicitud] =
    useState<SolicitudTransaccion>(solicitudInicial)

  const [enviando, setEnviando] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const actualizarCampo = (
    campo: keyof SolicitudTransaccion,
    valor: string,
  ) => {
    setSolicitud((actual) => ({
      ...actual,
      [campo]: campo === 'monto' ? Number(valor) : valor,
    }))
  }

  const enviar = async (
    evento: FormEvent<HTMLFormElement>,
  ) => {
    evento.preventDefault()

    setEnviando(true)
    setError(null)

    try {
      const transaccion = await crearTransaccion(solicitud)
      onTransaccionCreada(transaccion)
    } catch (errorCapturado: unknown) {
      if (errorCapturado instanceof ErrorApi) {
        setError(errorCapturado.message)

        if (errorCapturado.idTransaccion) {
          try {
            const transaccionRechazada =
              await consultarTransaccion(
                errorCapturado.idTransaccion,
              )

            onTransaccionCreada(transaccionRechazada)
          } catch {
            // El mensaje original del POST sigue siendo el error principal.
          }
        }
      } else {
        setError('No fue posible crear la transferencia.')
      }
    } finally {
      setEnviando(false)
    }
  }

  return (
    <section className="tarjeta">
      <h2>Nueva transferencia</h2>

      <p className="descripcion-seccion">
        Ingresa los datos de la operación que deseas procesar.
      </p>

      <form className="formulario" onSubmit={enviar}>
        <div className="campo">
          <label htmlFor="cuentaOrigen">
            Cuenta origen
          </label>

          <input
            id="cuentaOrigen"
            type="text"
            value={solicitud.cuentaOrigen}
            onChange={(evento) =>
              actualizarCampo(
                'cuentaOrigen',
                evento.target.value,
              )
            }
            required
          />
        </div>

        <div className="campo">
          <label htmlFor="cuentaDestino">
            Cuenta destino
          </label>

          <input
            id="cuentaDestino"
            type="text"
            value={solicitud.cuentaDestino}
            onChange={(evento) =>
              actualizarCampo(
                'cuentaDestino',
                evento.target.value,
              )
            }
            required
          />
        </div>

        <div className="campo">
          <label htmlFor="monto">
            Monto
          </label>

          <input
            id="monto"
            type="number"
            min="0.01"
            step="0.01"
            value={solicitud.monto}
            onChange={(evento) =>
              actualizarCampo(
                'monto',
                evento.target.value,
              )
            }
            required
          />
        </div>

        <div className="campo">
          <label htmlFor="moneda">
            Moneda
          </label>

          <input
            id="moneda"
            type="text"
            maxLength={3}
            value={solicitud.moneda}
            onChange={(evento) =>
              actualizarCampo(
                'moneda',
                evento.target.value.toUpperCase(),
              )
            }
            required
          />
        </div>

        <button
          className="boton boton-primario"
          type="submit"
          disabled={enviando}
        >
          {enviando ? 'Procesando...' : 'Transferir'}
        </button>

        {error && (
          <p
            className="alerta alerta-error"
            role="alert"
          >
            {error}
          </p>
        )}
      </form>
    </section>
  )
}
