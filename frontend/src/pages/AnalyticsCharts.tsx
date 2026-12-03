import { useEffect, useState } from 'react'
import {
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Legend,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts'
import { api } from '../api'
import { money } from '../format'

type Month = { month: string; income: number; spending: number }
type Merchant = { name: string; total: number }
type Category = { name: string; total: number }
type Analytics = {
  totalIncome: number
  totalSpending: number
  months: Month[]
  topMerchants: Merchant[]
  categories: Category[]
  otherMerchants: Merchant[]
}

type View = 'all' | 'spending' | 'review'

const COLORS = [
  '#0f2a5c',
  '#2563eb',
  '#f59e0b',
  '#16a34a',
  '#dc2626',
  '#7c3aed',
  '#0891b2',
  '#db2777',
  '#6b7280',
]

export default function AnalyticsCharts({ view = 'all' }: { view?: View }) {
  const [data, setData] = useState<Analytics | null>(null)
  const [failed, setFailed] = useState(false)

  useEffect(() => {
    api<Analytics>('/api/bank/analytics')
      .then(setData)
      .catch(() => setFailed(true))
  }, [])

  if (failed) return <p className="auth-error">Could not load your spending analytics.</p>
  if (!data) return null
  if (data.months.length === 0) {
    return view === 'all' ? null : <p className="empty">Import a bank statement to see this.</p>
  }
  if (!data.categories || !data.otherMerchants) return null

  const net = data.totalIncome - data.totalSpending
  const showSpending = view === 'all' || view === 'spending'
  const showReview = view === 'all' || view === 'review'

  return (
    <>
      {showSpending && (
        <>
          {view === 'all' && <h2>Where your money goes</h2>}
          <div className="stats">
            <div className="card">
              <p className="stat-label">Money in</p>
              <p className="stat-value">{money(data.totalIncome, 'ZAR')}</p>
            </div>
            <div className="card">
              <p className="stat-label">Money out</p>
              <p className="stat-value">{money(data.totalSpending, 'ZAR')}</p>
            </div>
            <div className="card">
              <p className="stat-label">Net</p>
              <p className="stat-value">{money(net, 'ZAR')}</p>
            </div>
          </div>

          <div className="card">
            <p className="stat-label">Money in vs money out, by month</p>
            <div style={{ height: 280 }}>
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={data.months}>
                  <CartesianGrid strokeDasharray="3 3" />
                  <XAxis dataKey="month" />
                  <YAxis />
                  <Tooltip formatter={(v) => money(Number(v), 'ZAR')} />
                  <Legend />
                  <Bar dataKey="income" name="In" fill="#16a34a" />
                  <Bar dataKey="spending" name="Out" fill="#dc2626" />
                </BarChart>
              </ResponsiveContainer>
            </div>
          </div>

          <div className="card">
            <p className="stat-label">Spending by category</p>
            <div style={{ height: 340 }}>
              <ResponsiveContainer width="100%" height="100%">
                <PieChart>
                  <Pie data={data.categories} dataKey="total" nameKey="name" innerRadius={60} outerRadius={115}>
                    {data.categories.map((_, i) => (
                      <Cell key={i} fill={COLORS[i % COLORS.length]} />
                    ))}
                  </Pie>
                  <Tooltip formatter={(v) => money(Number(v), 'ZAR')} />
                  <Legend />
                </PieChart>
              </ResponsiveContainer>
            </div>
          </div>
        </>
      )}

      {showReview && data.otherMerchants.length > 0 && (
        <div className="card">
          <p className="stat-label">Uncategorised spending (biggest first)</p>
          {data.otherMerchants.map((m) => (
            <div key={m.name} className="bank-tx">
              <span>{m.name}</span>
              <b className="out">{money(-m.total, 'ZAR')}</b>
            </div>
          ))}
        </div>
      )}
    </>
  )
}
