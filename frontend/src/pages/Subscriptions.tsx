import { useCallback, useEffect, useState, type FormEvent } from 'react'
import { api, ApiError } from '../api'
import { useAuth } from '../auth'
import { daysUntil, money, when } from '../format'
import '../app.css'
import '../subs.css'

type Sub = {
  id: string
  name: string
  amount: number
  currency: string
  billingCycle: 'MONTHLY' | 'ANNUAL'
  nextRenewalDate: string | null
  trial: boolean
  trialEndDate: string | null
  status: 'ACTIVE' | 'CANCELLED'
  cancelledOn: string | null
  cancellationConfirmation: string | null
}

function keyDate(s: Sub) {
  return s.trial ? s.trialEndDate : s.nextRenewalDate
}

export default function Subscriptions() {
  const { logout } = useAuth()
  const [subs, setSubs] = useState<Sub[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [open, setOpen] = useState(false)
  const [name, setName] = useState('')
  const [amount, setAmount] = useState('')
  const [cycle, setCycle] = useState('MONTHLY')
  const [trial, setTrial] = useState(false)
  const [date, setDate] = useState('')
  const [saving, setSaving] = useState(false)
  const [cancelId, setCancelId] = useState<string | null>(null)
  const [confirmation, setConfirmation] = useState('')

  const fail = useCallback(
    (err: unknown, fallback: string) => {
      if (err instanceof ApiError && err.status === 401) {
        logout()
        return
      }
      setError(fallback)
    },
    [logout],
  )

  const load = useCallback(async () => {
    try {
      setSubs(await api<Sub[]>('/api/subscriptions'))
    } catch (err) {
      fail(err, 'Could not load your subscriptions.')
    } finally {
      setLoading(false)
    }
  }, [fail])

  useEffect(() => {
    load()
  }, [load])

  async function add(e: FormEvent) {
    e.preventDefault()
    setError('')
    if (trial && !date) {
      setError('Add the date the free trial ends')
      return
    }
    setSaving(true)
    try {
      await api('/api/subscriptions', {
        method: 'POST',
        body: JSON.stringify({
          name,
          amount: Number(amount),
          billingCycle: cycle,
          trial,
          trialEndDate: trial ? date : null,
          nextRenewalDate: trial ? null : date || null,
        }),
      })
      setName('')
      setAmount('')
      setCycle('MONTHLY')
      setTrial(false)
      setDate('')
      setOpen(false)
      await load()
    } catch (err) {
      fail(err, 'Could not save. Check the details and try again.')
    } finally {
      setSaving(false)
    }
  }

  async function confirmCancel(id: string) {
    setError('')
    try {
      await api('/api/subscriptions/' + id + '/cancel', {
        method: 'POST',
        body: JSON.stringify({ confirmationNumber: confirmation.trim() }),
      })
      setCancelId(null)
      setConfirmation('')
      await load()
    } catch (err) {
      fail(err, 'Could not cancel that one.')
    }
  }

  async function remove(s: Sub) {
    if (!window.confirm('Delete ' + s.name + '? This cannot be undone.')) {
      return
    }
    setError('')
    try {
      await api('/api/subscriptions/' + s.id, { method: 'DELETE' })
      await load()
    } catch (err) {
      fail(err, 'Could not delete that one.')
    }
  }

  const active = subs
    .filter((s) => s.status === 'ACTIVE')
    .sort((a, b) => (keyDate(a) ?? '9999').localeCompare(keyDate(b) ?? '9999'))
  const cancelled = subs.filter((s) => s.status === 'CANCELLED')

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Subscriptions</h1>
          <p className="main-sub">Add every free trial the day you sign up, and we will warn you before it charges.</p>
        </div>
        <button className="btn btn-amber" onClick={() => setOpen(!open)}>
          {open ? 'Close' : 'Add subscription'}
        </button>
      </div>

      {error && <p className="auth-error">{error}</p>}

      {open && (
        <form className="card" onSubmit={add} style={{ marginBottom: 24 }}>
          <div className="form-grid">
            <label className="field">
              Name
              <input value={name} onChange={(e) => setName(e.target.value)} required maxLength={255} placeholder="Spotify" />
            </label>
            <label className="field">
              Amount (R)
              <input
                type="number"
                step="0.01"
                min="0"
                value={amount}
                onChange={(e) => setAmount(e.target.value)}
                required
                placeholder="59.99"
              />
            </label>
            <label className="field">
              Billed
              <select value={cycle} onChange={(e) => setCycle(e.target.value)}>
                <option value="MONTHLY">Monthly</option>
                <option value="ANNUAL">Yearly</option>
              </select>
            </label>
            <label className="field">
              {trial ? 'Free trial ends on' : 'Next renewal (optional)'}
              <input type="date" value={date} onChange={(e) => setDate(e.target.value)} required={trial} />
            </label>
          </div>
          <label className="check">
            <input type="checkbox" checked={trial} onChange={(e) => setTrial(e.target.checked)} />
            This is a free trial
          </label>
          <button className="btn btn-blue" type="submit" disabled={saving}>
            {saving ? 'Saving...' : 'Save'}
          </button>
        </form>
      )}

      <h2>Active</h2>
      {!loading && active.length === 0 && <p className="empty">Nothing here yet. Add your first subscription or free trial.</p>}
      {active.map((s) => {
        const d = keyDate(s)
        const days = d ? daysUntil(d) : null
        const urgent = s.trial && days !== null && days <= 3
        return (
          <div key={s.id} className={'card sub' + (s.trial ? ' trial' : '') + (urgent ? ' urgent' : '')}>
            <div className="sub-top">
              <div>
                <b>{s.name}</b>
                {s.trial && <span className="badge">Free trial</span>}
                <small>
                  {money(s.amount, s.currency)} {s.billingCycle === 'MONTHLY' ? 'a month' : 'a year'}
                  {d && days !== null
                    ? (s.trial ? ' · Ends ' : ' · Renews ') + when(days) + ' (' + d + ')'
                    : ' · No renewal date'}
                </small>
                {s.trial && (
                  <p className="warn">You will be charged {money(s.amount, s.currency)} unless you cancel before it ends.</p>
                )}
              </div>
              <div className="sub-side">
                <button
                  className="btn btn-ghost btn-sm"
                  onClick={() => {
                    setCancelId(cancelId === s.id ? null : s.id)
                    setConfirmation('')
                  }}
                >
                  Cancel it
                </button>
                <button className="btn btn-danger btn-sm" onClick={() => remove(s)}>
                  Delete
                </button>
              </div>
            </div>
            {cancelId === s.id && (
              <div className="cancel-box">
                <input
                  value={confirmation}
                  onChange={(e) => setConfirmation(e.target.value)}
                  placeholder="Cancellation confirmation number (keep it as proof)"
                  maxLength={255}
                />
                <button className="btn btn-blue btn-sm" onClick={() => confirmCancel(s.id)}>
                  Mark as cancelled
                </button>
              </div>
            )}
          </div>
        )
      })}

      {cancelled.length > 0 && (
        <>
          <h2 style={{ marginTop: 28 }}>Cancelled</h2>
          {cancelled.map((s) => (
            <div key={s.id} className="card sub done">
              <div className="sub-top">
                <div>
                  <b>{s.name}</b>
                  <small>
                    Cancelled {s.cancelledOn}
                    {s.cancellationConfirmation ? ' · Confirmation: ' + s.cancellationConfirmation : ''}
                  </small>
                </div>
                <button className="btn btn-danger btn-sm" onClick={() => remove(s)}>
                  Delete
                </button>
              </div>
            </div>
          ))}
        </>
      )}
    </>
  )
}