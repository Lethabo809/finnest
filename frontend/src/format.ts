export function money(value: number, currency: string) {
  return new Intl.NumberFormat('en-ZA', { style: 'currency', currency }).format(value)
}

export function daysUntil(date: string): number {
  const [y, m, d] = date.split('-').map(Number)
  const target = new Date(y, m - 1, d)
  const now = new Date()
  const today = new Date(now.getFullYear(), now.getMonth(), now.getDate())
  return Math.round((target.getTime() - today.getTime()) / 86400000)
}

export function when(days: number) {
  if (days < 0) return Math.abs(days) + (days === -1 ? ' day ago' : ' days ago')
  if (days === 0) return 'today'
  if (days === 1) return 'tomorrow'
  return 'in ' + days + ' days'
}