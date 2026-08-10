import { useState, type FormEvent } from 'react'

import {
  ErrorApi,
  consultarTransaccion,
} from '../servicios/transacciones'
import type { RespuestaTransaccion } from '../tipos/transaccion'

interface ConsultaTransaccionProps {
  onTransaccionConsultada: (
    transaccion: RespuestaTransaccion,
  ) => void
}

export function ConsultaTransaccion({
  onTransaccionConsultada,
}: ConsultaTransaccionProps) {
  const [id, setId] = useState('')
  const [consultando, setConsultando] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const consultar = async (
    evento: FormEvent<HTMLFormElement>,
  ) => {
    evento.preventDefault()

    const idLimpio = id.trim()

    if (!idLimpio) {
      return
    }

    setConsultando(true)
    setError(null)

    try {
      const transaccion =
        await consultarTransaccion(idLimpio)

      onTransaccionConsultada(transaccion)
    } catch (errorCapturado: unknown) {
      if (errorCapturado instanceof ErrorApi) {
        setError(errorCapturado.message)
      } else {
        setError(
          'No fue posible consultar la transacción.',
        )
      }
    } finally {
      setConsultando(false)
    }
  }

  return (
    <section className="tarjeta">
      <h2>Consultar transacción</h2>

      <p className="descripcion-seccion">
        Recupera el estado actual de una transferencia mediante su ID.
      </p>

      <form
        className="formulario"
        onSubmit={consultar}
      >
        <div className="campo">
          <label htmlFor="idTransaccion">
            ID de transacción
          </label>

          <input
            id="idTransaccion"
            type="text"
            value={id}
            onChange={(evento) =>
              setId(evento.target.value)
            }
            placeholder="UUID de la transacción"
            required
          />
        </div>

        <button
          className="boton boton-secundario"
          type="submit"
          disabled={consultando}
        >
          {consultando
            ? 'Consultando...'
            : 'Consultar'}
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
