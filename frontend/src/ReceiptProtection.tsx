import { useState, type FormEvent } from 'react'
import { api, ApiError } from './api'
import { daysUntil, when } from './format'

function iso(d: Date) {
  return d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0') + '-' + String(d.getDate()).padStart(2, '0')
}

function parse(s: string) {
  const [y, m, d] = s.split('-').map(Number)
  return new Date(y, m - 1, d)
}

function addDays(s: string, n: number) {
  const d = parse(s)
  d.setDate(d.getDate() + n)
  return iso(d)
}

function addMonths(s: string, n: number) {
  const d = parse(s)
  const target = new Date(d.getFullYear(), d.getMonth() + n, 1)
  const last = new Date(target.getFullYear(), target.getMonth() + 1, 0).getDate()
  target.setDate(Math.min(d.getDate(), last))
  return iso(target)
}

function chip(open: string, closed: string, date: string, urgentDays: number) {
  const days = daysUntil(date)
  const over = days < 0
  return (
    <span key={open} className={'badge ' + (over || days <= urgentDays ? 'bad' : 'wait')}>
      {(over ? closed : open) + ' ' + when(days)}
    </span>
  )
}

export function ProtectionSummary({
  returnDeadline,
  warrantyExpiry,
}: {
  returnDeadline: string | null
  warrantyExpiry: string | null
}) {
  if (!returnDeadline && !warrantyExpiry) return null
  return (
    <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', marginTop: 10 }}>
      {returnDeadline && chip('Return window closes', 'Return window closed', returnDeadline, 3)}
      {warrantyExpiry && chip('Warranty ends', 'Warranty ended', warrantyExpiry, 30)}
    </div>
  )
}

type Props = {
  receiptId: string
  purchaseDate: string | null
  returnDeadline: string | null
  warrantyExpiry: string | null
  onSaved: () => void
}

export default function ReceiptProtection({ receiptId, purchaseDate, returnDeadline, warrantyExpiry, onSaved }: Props) {
  const [ret, setRet] = useState(returnDeadline ?? '')
  const [war, setWar] = useState(warrantyExpiry ?? '')
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)

  function quickReturn(v: string) {
    if (!v) return
    if (!purchaseDate) {
      setError('Add the purchase date first, then set the return window.')
      return
    }
    setError('')
    setRet(addDays(purchaseDate, Number(v)))
  }

  function quickWarranty(v: string) {
    if (!v) return
    if (!purchaseDate) {
      setError('Add the purchase date first, then set the warranty.')
      return
    }
    setError('')
    setWar(addMonths(purchaseDate, Number(v)))
  }

  async function save(e: FormEvent) {
    e.preventDefault()
    setError('')
    setSaving(true)
    try {
      await api('/api/receipts/' + receiptId + '/protection', {
        method: 'PUT',
        body: JSON.stringify({ returnDeadline: ret || null, warrantyExpiry: war || null }),
      })
      onSaved()
    } catch (err) {
      setError(err instanceof ApiError && err.status === 401 ? 'Your session expired. Log in again.' : 'Could not save those dates.')
    } finally {
      setSaving(false)
    }
  }

  return (
    <form className="edit-form" onSubmit={save}>
      {error && <p className="auth-error">{error}</p>}
      <div className="form-grid">
        <label className="field">
          Return by
          <input type="date" value={ret} onChange={(e) => setRet(e.target.value)} />
        </label>
        <label className="field">
          Quick set from purchase date
          <select value="" onChange={(e) => quickReturn(e.target.value)}>
            <option value="">Return window...</option>
            <option value="7">7 days</option>
            <option value="14">14 days</option>
            <option value="30">30 days</option>
          </select>
        </label>
        <label className="field">
          Warranty ends
          <input type="date" value={war} onChange={(e) => setWar(e.target.value)} />
        </label>
        <label className="field">
          Quick set from purchase date
          <select value="" onChange={(e) => quickWarranty(e.target.value)}>
            <option value="">Warranty length...</option>
            <option value="6">6 months</option>
            <option value="12">12 months</option>
            <option value="24">24 months</option>
            <option value="36">36 months</option>
          </select>
        </label>
      </div>
      <button className="btn btn-blue btn-sm" type="submit" disabled={saving}>
        {saving ? 'Saving...' : 'Save protection dates'}
      </button>
    </form>
  )
}