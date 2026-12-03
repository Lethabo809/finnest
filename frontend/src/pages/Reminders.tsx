import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api, ApiError } from '../api'
import { useAuth } from '../auth'
import { money, when } from '../format'
import '../app.css'
import '../subs.css'
import '../reminders.css'
import '../debts.css'

type Reminder = {
  subscriptionId: string
  name: string
  type: string
  date: string
  daysUntil: number
  amount: number
  currency: string
}

type Protection = {
  receiptId: string
  name: string
  type: string
  date: string
  daysUntil: number
  amount: number | null
  currency: string
}

type DebtRem = {
  debtId: string
  name: string
  direction: 'OWED_TO_ME' | 'I_OWE'
  date: string
  daysUntil: number
  amount: number
  currency: string
  overdue: boolean
}

const WINDOWS = [7, 30, 90, 365]

function windowLabel(d: number) {
  return d === 365 ? 'Next year' : 'Next ' + d + ' days'
}

export default function Reminders() {
  const { logout } = useAuth()
  const [days, setDays] = useState(30)
  const [data, setData] = useState<{ days: number; items: Reminder[]; prot: Protection[]; debts: DebtRem[] } | null>(null)
  const [error, setError] = useState('')

  useEffect(() => {
    let cancelled = false
    Promise.all([
      api<Reminder[]>('/api/reminders?days=' + days),
      api<Protection[]>('/api/reminders/protection?days=' + days),
      api<DebtRem[]>('/api/reminders/debts?days=' + days),
    ])
      .then(([items, prot, debts]) => {
        if (cancelled) return
        setData({ days, items, prot, debts })
        setError('')
      })
      .catch((err) => {
        if (cancelled) return
        if (err instanceof ApiError && err.status === 401) {
          logout()
        } else {
          setError('Could not load your reminders.')
        }
      })
    return () => {
      cancelled = true
    }
  }, [days, logout])

  const loading = data === null || data.days !== days
  const items = data && data.days === days ? data.items : []
  const prot = data && data.days === days ? data.prot : []
  const debts = data && data.days === days ? data.debts : []
  const trials = items.filter((r) => r.type === 'TRIAL_ENDING')
  const renewals = items.filter((r) => r.type === 'RENEWAL')

  const due = new Map<string, number>()
  for (const r of renewals) {
    due.set(r.currency, (due.get(r.currency) ?? 0) + r.amount)
  }
  const dueText =
    due.size === 0
      ? money(0, 'ZAR')
      : Array.from(due, ([currency, value]) => money(value, currency)).join(' + ')

  function row(r: Reminder) {
    const urgent = r.type === 'TRIAL_ENDING' && r.daysUntil <= 1
    return (
      <div key={r.subscriptionId + r.type} className={'card rem rem-row' + (urgent ? ' urgent' : '')}>
        <div>
          <b>{r.name}</b>
          <small>
            {r.type === 'TRIAL_ENDING' ? 'Free trial ends ' : 'Renews '}
            {when(r.daysUntil)} · {r.date}
          </small>
        </div>
        <div className="rem-right">
          <b>{money(r.amount, r.currency)}</b>
          <Link className="btn btn-sm" to="/app/subscriptions">
            Manage
          </Link>
        </div>
      </div>
    )
  }

  function protRow(p: Protection) {
    const urgent = p.type === 'RETURN_DEADLINE' && p.daysUntil <= 3
    return (
      <div key={p.receiptId + p.type} className={'card rem rem-row' + (urgent ? ' urgent' : '')}>
        <div>
          <b>{p.name}</b>
          <small>
            {p.type === 'RETURN_DEADLINE' ? 'Return window closes ' : 'Warranty ends '}
            {when(p.daysUntil)} · {p.date}
          </small>
        </div>
        <div className="rem-right">
          {p.amount !== null && <b>{money(p.amount, p.currency)}</b>}
          <Link className="btn btn-sm" to="/app/receipts">
            View receipt
          </Link>
        </div>
      </div>
    )
  }

  function debtRow(d: DebtRem) {
    const mine = d.direction === 'OWED_TO_ME'
    const cls = mine ? 'in' : 'out'
    const label = d.overdue
      ? mine
        ? 'Was due back '
        : 'Was due '
      : mine
        ? 'Due back '
        : 'Pay '
    return (
      <div key={d.debtId} className={'card rem rem-row debt ' + cls + (d.overdue ? ' late' : '')}>
        <div>
          <b>{d.name}</b>
          <small>
            {label}
            {when(d.daysUntil)} · {d.date}
          </small>
        </div>
        <div className="rem-right">
          <b style={{ color: mine ? '#16a34a' : '#dc2626' }}>{money(d.amount, d.currency)}</b>
          <Link className="btn btn-sm" to="/app/debts">
            View debt
          </Link>
        </div>
      </div>
    )
  }

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Reminders</h1>
          <p className="main-sub">Renewals, free trials, return windows and warranties, so nothing catches you out.</p>
        </div>
      </div>
      {error && <p className="auth-error">{error}</p>}

      <div className="rem-filter">
        {WINDOWS.map((d) => (
          <button key={d} className={'btn' + (d === days ? ' btn-blue' : '')} onClick={() => setDays(d)}>
            {windowLabel(d)}
          </button>
        ))}
      </div>

      <div className="stats">
        <div className="card">
          <p className="stat-label">Renewals due</p>
          <p className="stat-value">{loading ? '...' : dueText}</p>
        </div>
        <div className="card">
          <p className="stat-label">Renewals</p>
          <p className="stat-value">{loading ? '...' : renewals.length}</p>
        </div>
        <div className="card">
          <p className="stat-label">Free trials ending</p>
          <p className="stat-value">{loading ? '...' : trials.length}</p>
        </div>
      </div>

      {!loading && items.length === 0 && prot.length === 0 && debts.length === 0 && (
        <p className="empty">Nothing coming up in this period. You are clear.</p>
      )}

      {trials.length > 0 && <h2>Free trials ending</h2>}
      {trials.map(row)}

      {renewals.length > 0 && <h2>Renewals</h2>}
      {renewals.map(row)}

      {prot.length > 0 && <h2>Returns and warranties</h2>}
      {prot.map(protRow)}

      {debts.length > 0 && <h2>Money owed</h2>}
      {debts.map(debtRow)}
    </>
  )
}