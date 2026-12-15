const currencyFormatter = new Intl.NumberFormat('en-IN', {
  style: 'currency',
  currency: 'INR',
  minimumFractionDigits: 2,
  maximumFractionDigits: 2,
})

export function formatCurrency(value: number | null | undefined): string {
  if (value === null || value === undefined || Number.isNaN(value)) {
    return '—'
  }
  return currencyFormatter.format(value)
}

export function formatDateTime(value: string | null | undefined): string {
  if (!value) {
    return '—'
  }
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) {
    return value
  }
  return date.toLocaleString('en-US', {
    year: 'numeric',
    month: 'short',
    day: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  })
}

/** Maps a backend risk level ("Low" | "Medium" | "High") to a badge CSS class. */
export function riskBadgeClass(riskLevel: string): string {
  const normalized = riskLevel.trim().toLowerCase()
  if (normalized === 'low') {
    return 'badge badge-low'
  }
  if (normalized === 'medium') {
    return 'badge badge-medium'
  }
  if (normalized === 'high') {
    return 'badge badge-high'
  }
  return 'badge badge-neutral'
}
