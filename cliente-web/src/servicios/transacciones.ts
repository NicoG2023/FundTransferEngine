import type {
  RespuestaError,
  RespuestaTransaccion,
  SolicitudTransaccion,
} from '../tipos/transaccion'

const API_URL = import.meta.env.VITE_API_URL

export class ErrorApi extends Error {
  readonly codigo?: string
  readonly estadoHttp: number
  readonly idTransaccion?: string

  constructor(
    mensaje: string,
    estadoHttp: number,
    codigo?: string,
    idTransaccion?: string,
  ) {
    super(mensaje)
    this.name = 'ErrorApi'
    this.estadoHttp = estadoHttp
    this.codigo = codigo
    this.idTransaccion = idTransaccion
  }
}

async function procesarRespuesta<T>(respuesta: Response): Promise<T> {
  if (respuesta.ok) {
    return respuesta.json() as Promise<T>
  }

  let error: RespuestaError | undefined

  try {
    error = (await respuesta.json()) as RespuestaError
  } catch {
    // Puede ocurrir si el backend responde sin cuerpo JSON.
  }

  throw new ErrorApi(
    error?.mensaje ?? 'Ocurrió un error al comunicarse con el servidor.',
    respuesta.status,
    error?.codigo,
    error?.idTransaccion,
  )
}

export async function crearTransaccion(
  solicitud: SolicitudTransaccion,
): Promise<RespuestaTransaccion> {
  const respuesta = await fetch(`${API_URL}/api/v1/transactions`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    body: JSON.stringify(solicitud),
  })

  return procesarRespuesta<RespuestaTransaccion>(respuesta)
}

export async function consultarTransaccion(
  id: string,
): Promise<RespuestaTransaccion> {
  const respuesta = await fetch(
    `${API_URL}/api/v1/transactions/${encodeURIComponent(id)}`,
    {
      method: 'GET',
      headers: {
        Accept: 'application/json',
      },
    },
  )

  return procesarRespuesta<RespuestaTransaccion>(respuesta)
}

export function crearStreamEventosTransacciones(): EventSource {
  return new EventSource(`${API_URL}/api/v1/transactions/stream`)
}
