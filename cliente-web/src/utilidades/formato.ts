export function formatearMonto(
  monto: number,
  moneda: string,
): string {
  try {
    return new Intl.NumberFormat('es-CO', {
      style: 'currency',
      currency: moneda,
      minimumFractionDigits: 2,
    }).format(monto)
  } catch {
    return `${monto.toLocaleString('es-CO')} ${moneda}`
  }
}

export function formatearFecha(fecha: string): string {
  const tieneZonaHoraria =
    fecha.endsWith('Z') ||
    /[+-]\d{2}:\d{2}$/.test(fecha)

  const fechaConZona = tieneZonaHoraria
    ? fecha
    : `${fecha}Z`

  const valor = new Date(fechaConZona)

  if (Number.isNaN(valor.getTime())) {
    return fecha
  }

  return valor.toLocaleString('es-CO', {
    timeZone: 'America/Bogota',
    dateStyle: 'medium',
    timeStyle: 'medium',
  })
}
