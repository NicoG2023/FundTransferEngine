export type EstadoTransaccion =
  | 'PENDING'
  | 'RESERVED'
  | 'COMPLETED'
  | 'REJECTED'
  | 'CANCELLED_COMPENSATED'

export interface SolicitudTransaccion {
  cuentaOrigen: string
  cuentaDestino: string
  monto: number
  moneda: string
}

export interface RespuestaTransaccion {
  id: string
  cuentaOrigen: string
  cuentaDestino: string
  monto: number
  moneda: string
  estado: EstadoTransaccion
  fechaCreacion: string
  fechaActualizacion: string
}

export interface EventoTransaccion {
  idTransaccion: string
  estado: EstadoTransaccion
  fecha: string
}

export interface RespuestaError {
  codigo: string
  mensaje: string
  idTransaccion?: string
}
