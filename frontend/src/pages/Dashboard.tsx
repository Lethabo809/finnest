import { useEffect, useState } from 'react'
import { api, ApiError } from '../api'
import { useAuth } from '../auth'
import '../app.css'

type Total = { currency: string; monthly: number; annual: number; count: number }

type Reminder = {
  subscriptionId: string
  name: string
  type: string
  date: string
  daysUntil: number
  amount: number
  currency: string
}

function money(value: number, currency: string) {
  return new Intl.NumberFormat('en-ZA', { style: 'currency', currency }).format(value)
}

function when(days: number) {
  if (days === 0) return 'today'
  if (days === 1) return 'tomorrow'
  return 'in ' + days + ' days'
}

export default function Dashboard() {
  const { user, logout } = useAuth()
  const [totals, setTotals] = useState<Total[]>([])
  const [reminders, setReminders] = useState<Reminder[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    Promise.all([
      api<Total[]>('/api/subscriptions/summary'),
      api<Reminder[]>('/api/reminders?days=30'),
    ])
      .then(([t, r]) => {
        setTotals(t)
        setReminders(r)
      })
      .catch((err) => {
        if (err instanceof ApiError && err.status === 401) {
          logout()
        } else {
          setError('Could not load your dashboard.')
        }
      })
      .finally(() => setLoading(false))
  }, [logout])

  const first = user?.fullName.split(' ')[0] ?? ''
  const main = totals[0]
  const trials = reminders.filter((r) => r.type === 'TRIAL_ENDING').length

  return (
    <div className="shell">
      <aside className="side">
        <div className="side-logo">FinNest</div>
        <div className="side-link on">Dashboard</div>
        <div className="side-foot">
          {user?.email}
          <div>
            <button onClick={logout}>Log out</button>
          </div>
        </div>
      </aside>
      <main className="main">
        <h1>Hi {first}</h1>
        <p className="main-sub">Here is what is coming up, so nothing slips through.</p>
        {error && <p className="auth-error">{error}</p>}
        <div className="stats">
          <div className="card">
            <p className="stat-label">Committed this month</p>
            <p className="stat-value">{loading ? '...' : money(main ? main.monthly : 0, main ? main.currency : 'ZAR')}</p>
          </div>
          <div className="card">
            <p className="stat-label">Active subscriptions</p>
            <p className="stat-value">{loading ? '...' : main ? main.count : 0}</p>
          </div>
          <div className="card">
            <p className="stat-label">Trials ending soon</p>
            <p className="stat-value">{loading ? '...' : trials}</p>
          </div>
        </div>
        <h2>Coming up in the next 30 days</h2>
        {!loading && reminders.length === 0 && <p className="empty">Nothing coming up. You are clear.</p>}
        {reminders.map((r) => (
          <div
            key={r.subscriptionId + r.type}
            className={'card rem' + (r.type === 'TRIAL_ENDING' && r.daysUntil <= 1 ? ' urgent' : '')}
          >
            <div>
              <b>{r.name}</b>
              <small>
                {r.type === 'TRIAL_ENDING' ? 'Free trial ends ' : 'Renews '}
                {when(r.daysUntil)} · {r.date}
              </small>
            </div>
            <b>{money(r.amount, r.currency)}</b>
          </div>
        ))}
      </main>
    </div>
  )
}