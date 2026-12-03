import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api, ApiError } from '../api'
import { useAuth } from '../auth'
import { money, when } from '../format'
import '../app.css'
import '../debts.css'
import '../reminders.css'
import AnalyticsCharts from './AnalyticsCharts'
import HeroCard from './HeroCard'
import InsightCards from './InsightCards'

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

export default function Dashboard() {
  const { user, logout } = useAuth()
  const [totals, setTotals] = useState<Total[]>([])
  const [reminders, setReminders] = useState<Reminder[]>([])
  const [prot, setProt] = useState<Protection[]>([])
  const [debts, setDebts] = useState<DebtRem[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [tab, setTab] = useState<'overview' | 'spending' | 'review'>('overview')

  useEffect(() => {
    Promise.all([
      api<Total[]>('/api/subscriptions/summary'),
      api<Reminder[]>('/api/reminders?days=30'),
      api<Protection[]>('/api/reminders/protection?days=30'),
      api<DebtRem[]>('/api/reminders/debts?days=30'),
    ])
      .then(([t, r, p, d]) => {
        setTotals(t)
        setReminders(r)
        setProt(p)
        setDebts(d)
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
    <>
      <h1>Hi {first}</h1>
      <p className="main-sub">Here is what is coming up, so nothing slips through.</p>
      {error && <p className="auth-error">{error}</p>}
      <div className="rem-filter">
        {(
          [
            ['overview', 'Overview'],
            ['spending', 'Spending'],
            ['review', 'Review'],
          ] as const
        ).map(([k, label]) => (
          <button key={k} className={'btn' + (tab === k ? ' btn-blue' : '')} onClick={() => setTab(k)}>
            {label}
          </button>
        ))}
      </div>
      {tab === 'overview' && (
        <>
      <HeroCard />
      <InsightCards />
      <div className="stats">
        <div className="card">
          <p className="stat-label">Monthly subscriptions</p>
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
      {!loading && reminders.length === 0 && prot.length === 0 && debts.length === 0 && (
        <>
          <p className="empty">Nothing coming up. You are clear.</p>
          <Link className="btn btn-amber" to="/app/subscriptions">
            Add a free trial
          </Link>
        </>
      )}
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
      {prot.map((p) => (
        <div key={p.receiptId + p.type} className="card rem">
          <div>
            <b>{p.name}</b>
            <small>
              {p.type === 'RETURN_DEADLINE' ? 'Return window closes ' : 'Warranty ends '}
              {when(p.daysUntil)} · {p.date}
            </small>
          </div>
          {p.amount !== null && <b>{money(p.amount, p.currency)}</b>}
        </div>
      ))}
      {debts.map((d) => {
        const mine = d.direction === 'OWED_TO_ME'
        const label = d.overdue ? (mine ? 'Was due back ' : 'Was due ') : mine ? 'Due back ' : 'Pay '
        return (
          <div
            key={d.debtId}
            className={'card rem debt ' + (mine ? 'in' : 'out') + (d.overdue ? ' late' : '')}
          >
            <div>
              <b>{d.name}</b>
              <small>
                {label}
                {when(d.daysUntil)} · {d.date}
              </small>
            </div>
            <b style={{ color: mine ? '#16a34a' : '#dc2626' }}>{money(d.amount, d.currency)}</b>
          </div>
        )
      })}
        </>
      )}
      {tab === 'spending' && <AnalyticsCharts view="spending" />}
      {tab === 'review' && <AnalyticsCharts view="review" />}
    </>
  )
}