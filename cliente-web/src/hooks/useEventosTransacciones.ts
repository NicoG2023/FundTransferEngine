import { useEffect, useState } from 'react'

import { crearStreamEventosTransacciones } from '../servicios/transacciones'
import type {
  EstadoTransaccion,
  EventoTransaccion,
} from '../tipos/transaccion'

export type EstadoConexionSse =
  | 'conectando'
  | 'conectado'
  | 'reconectando'

const estadosValidos: EstadoTransaccion[] = [
  'PENDING',
  'RESERVED',
  'COMPLETED',
  'REJECTED',
  'CANCELLED_COMPENSATED',
]

function esEstadoTransaccion(valor: unknown): valor is EstadoTransaccion {
  if (typeof valor !== 'string') {
    return false
  }

  return estadosValidos.includes(valor as EstadoTransaccion)
}

function esEventoTransaccion(valor: unknown): valor is EventoTransaccion {
  if (typeof valor !== 'object' || valor === null) {
    return false
  }

  const evento = valor as Record<string, unknown>

  const tieneId = typeof evento.idTransaccion === 'string'
  const tieneFecha = typeof evento.fecha === 'string'
  const estadoValido = esEstadoTransaccion(evento.estado)

  return tieneId && tieneFecha && estadoValido
}

export function useEventosTransacciones() {
  const [eventos, setEventos] = useState<EventoTransaccion[]>([])
  const [estadoConexion, setEstadoConexion] =
    useState<EstadoConexionSse>('conectando')

  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    const streamEventos = crearStreamEventosTransacciones()

    streamEventos.onopen = () => {
      setEstadoConexion('conectado')
      setError(null)
    }

    streamEventos.onmessage = (mensaje) => {
      try {
        const eventoRecibido: unknown = JSON.parse(mensaje.data)

        if (!esEventoTransaccion(eventoRecibido)) {
          setError('Se recibió un evento con un formato inesperado.')
          return
        }

        setEventos((eventosActuales) => [
          ...eventosActuales,
          eventoRecibido,
        ])
      } catch {
        setError('No fue posible interpretar un evento del servidor.')
      }
    }

    streamEventos.onerror = () => {
      setEstadoConexion('reconectando')
      setError('Se perdió temporalmente la conexión con el stream.')
    }

    return () => {
      streamEventos.close()
    }
  }, [])

  return {
    eventos,
    estadoConexion,
    error,
  }
}
