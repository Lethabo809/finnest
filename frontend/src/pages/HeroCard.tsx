import { useEffect, useState } from 'react'
import { api } from '../api'
import { useAuth } from '../auth'
import '../hero.css'

type Month = { month: string; income: number; spending: number }
type Analytics = { months: Month[] }
type Rem = { type: string; amount: number }
type DebtRem = { direction: 'OWED_TO_ME' | 'I_OWE'; amount: number }

function Rand({ value, className }: { value: number; className?: string }) {
  const [whole, cents] = Math.abs(value).toFixed(2).split('.')
  const grouped = whole.replace(/\B(?=(\d{3})+(?!\d))/g, '\u00a0')
  return (
    <span className={'rand ' + (className ?? '')}>
      {value < 0 && <span className="rand-sign">-</span>}
      <span className="rand-r">R</span>
      <span className="rand-whole">{grouped}</span>
      <span className="rand-cents">,{cents}</span>
    </span>
  )
}

export default function HeroCard() {
  const { user } = useAuth()
  const [data, setData] = useState<{ income: number; spending: number; renewals: number; owe: number; previous: boolean } | null>(null)

  useEffect(() => {
    Promise.all([
      api<Analytics>('/api/bank/analytics'),
      api<Rem[]>('/api/reminders?days=30'),
      api<DebtRem[]>('/api/reminders/debts?days=30'),
    ])
      .then(([a, r, d]) => {
        const now = new Date()
        const ym = (d: Date) => d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0')
        const current = a.months.find((x) => x.month === ym(now))
        const last = a.months.find((x) => x.month === ym(new Date(now.getFullYear(), now.getMonth() - 1, 1)))
        const usePrevious = !(current && current.income > 0) && !!last
        const m = usePrevious ? last : current
        setData({
          previous: usePrevious,
          income: m ? m.income : 0,
          spending: m ? m.spending : 0,
          renewals: r.filter((x) => x.type === 'RENEWAL').reduce((t, x) => t + x.amount, 0),
          owe: d.filter((x) => x.direction === 'I_OWE').reduce((t, x) => t + x.amount, 0),
        })
      })
      .catch(() => setData(null))
  }, [])

  if (!data) return null

  const free = data.previous
    ? data.income - data.spending
    : data.income - data.spending - data.renewals - data.owe

  return (
    <div className="hero">
      <div className="hero-top">
        <span className="hero-chip" />
        <span className="hero-brand">FinNest</span>
      </div>
      <p className="hero-label">{data.previous ? 'Left over last month' : 'Free to spend this month'}</p>
      <p className="hero-amount">
        <Rand value={free} className={free < 0 ? 'neg' : ''} />
      </p>
      <div className="hero-parts">
        <div>
          <small>Money in</small>
          <Rand value={data.income} className="in" />
        </div>
        <div>
          <small>Money out</small>
          <Rand value={data.spending} className="out" />
        </div>
        <div>
          <small>Still to pay (30 days)</small>
          <Rand value={data.renewals + data.owe} />
        </div>
      </div>
      <p className="hero-name">{user?.fullName}</p>
    </div>
  )
}
