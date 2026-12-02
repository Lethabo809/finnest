import { useCallback, useEffect, useState, type FormEvent } from 'react'
import { api, ApiError } from '../api'
import { useAuth } from '../auth'
import { daysUntil, money, when } from '../format'
import '../app.css'
import '../subs.css'
import '../debts.css'

type Direction = 'OWED_TO_ME' | 'I_OWE'

type Payment = { id: string; amount: number; paidOn: string; note: string | null }

type Debt = {
  id: string
  direction: Direction
  counterparty: string
  note: string | null
  amount: number
  currency: string
  dueDate: string | null
  status: 'OPEN' | 'SETTLED'
  settledOn: string | null
  paid: number
  remaining: number
  overdue: boolean
  payments: Payment[]
}

const WORDS = {
  OWED_TO_ME: {
    title: 'Owed to you',
    total: 'Lent',
    paid: 'Paid back to you',
    left: 'Still owed to you',
    date: 'Expected back by',
    who: 'Who owes you?',
  },
  I_OWE: {
    title: 'You owe',
    total: 'Borrowed',
    paid: 'Paid back',
    left: 'Still to pay',
    date: 'Pay by',
    who: 'Who do you owe?',
  },
}

export default function Debts() {
  const { logout } = useAuth()
  const [debts, setDebts] = useState<Debt[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [open, setOpen] = useState(false)
  const [direction, setDirection] = useState<Direction>('OWED_TO_ME')
  const [who, setWho] = useState('')
  const [amount, setAmount] = useState('')
  const [due, setDue] = useState('')
  const [note, setNote] = useState('')
  const [saving, setSaving] = useState(false)
  const [payId, setPayId] = useState<string | null>(null)
  const [payAmount, setPayAmount] = useState('')
  const [payDate, setPayDate] = useState('')
  const [payNote, setPayNote] = useState('')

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
      setDebts(await api<Debt[]>('/api/debts'))
    } catch (err) {
      fail(err, 'Could not load your debts.')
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
    setSaving(true)
    try {
      await api('/api/debts', {
        method: 'POST',
        body: JSON.stringify({
          direction,
          counterparty: who,
          amount: Number(amount),
          dueDate: due || null,
          note: note || null,
        }),
      })
      setWho('')
      setAmount('')
      setDue('')
      setNote('')
      setOpen(false)
      await load()
    } catch (err) {
      fail(err, 'Could not save. Check the details and try again.')
    } finally {
      setSaving(false)
    }
  }

  async function addPayment(d: Debt) {
    setError('')
    try {
      await api('/api/debts/' + d.id + '/payments', {
        method: 'POST',
        body: JSON.stringify({
          amount: Number(payAmount),
          paidOn: payDate || null,
          note: payNote || null,
        }),
      })
      setPayId(null)
      setPayAmount('')
      setPayDate('')
      setPayNote('')
      await load()
    } catch (err) {
      fail(err, 'Could not save that payment. It may be more than what is still outstanding.')
    }
  }

  async function act(path: string, method: string, fallback: string) {
    setError('')
    try {
      await api(path, { method })
      await load()
    } catch (err) {
      fail(err, fallback)
    }
  }

  function removeDebt(d: Debt) {
    if (!window.confirm('Delete the debt with ' + d.counterparty + '? This cannot be undone.')) return
    act('/api/debts/' + d.id, 'DELETE', 'Could not delete that debt.')
  }

  const openDebts = debts.filter((d) => d.status === 'OPEN')
  const settled = debts.filter((d) => d.status === 'SETTLED')
  const owedToMe = openDebts.filter((d) => d.direction === 'OWED_TO_ME')
  const iOwe = openDebts.filter((d) => d.direction === 'I_OWE')
  const sumLeft = (list: Debt[]) => list.reduce((t, d) => t + d.remaining, 0)
  const totalIn = sumLeft(owedToMe)
  const totalOut = sumLeft(iOwe)

  function card(d: Debt) {
    const w = WORDS[d.direction]
    const days = d.dueDate ? daysUntil(d.dueDate) : null
    const done = d.status === 'SETTLED'
    const cls = d.direction === 'OWED_TO_ME' ? 'in' : 'out'
    return (
      <div key={d.id} className={'card debt ' + cls + (d.overdue ? ' late' : '') + (done ? ' done' : '')}>
        <div className="sub-top">
          <div>
            <b className="d-name">{d.counterparty}</b>
            {d.overdue && <span className="badge late-badge">Overdue</span>}
            {done && <span className="badge">Settled {d.settledOn}</span>}
            {d.note && <div className="d-note">{d.note}</div>}
            <div className="d-line">
              {money(d.paid, d.currency)} of {money(d.amount, d.currency)}{' '}
              {d.direction === 'OWED_TO_ME' ? 'paid back to you' : 'paid back'}
            </div>
            {!done && (
              <div className="d-line">
                {d.dueDate && days !== null
                  ? (d.overdue ? 'Was due ' : d.direction === 'OWED_TO_ME' ? 'Due back ' : 'Pay ') +
                    when(days) +
                    ' · ' +
                    d.dueDate
                  : 'No due date'}
              </div>
            )}
          </div>
          <div className="sub-side">
            {!done && (
              <div className={'left ' + cls}>
                <small>{w.left}</small>
                <b>{money(d.remaining, d.currency)}</b>
              </div>
            )}
          </div>
        </div>

        {d.payments.length > 0 && (
          <div className="pay-list">
            {d.payments.map((p) => (
              <div key={p.id} className="pay-row">
                <span>
                  {p.paidOn}
                  {p.note ? ' · ' + p.note : ''}
                </span>
                <span>
                  {money(p.amount, d.currency)}{' '}
                  <button
                    className="link-btn"
                    onClick={() => act('/api/debts/' + d.id + '/payments/' + p.id, 'DELETE', 'Could not remove that payment.')}
                  >
                    remove
                  </button>
                </span>
              </div>
            ))}
          </div>
        )}

        <div className="debt-actions">
          {!done && (
            <button
              className="btn btn-blue btn-sm"
              onClick={() => {
                setPayId(payId === d.id ? null : d.id)
                setPayAmount('')
                setPayDate('')
                setPayNote('')
              }}
            >
              Record a payment
            </button>
          )}
          {!done && (
            <button
              className="btn btn-ghost btn-sm"
              onClick={() => act('/api/debts/' + d.id + '/settle', 'POST', 'Could not settle that debt.')}
            >
              Mark as settled
            </button>
          )}
          {done && (
            <button
              className="btn btn-ghost btn-sm"
              onClick={() => act('/api/debts/' + d.id + '/reopen', 'POST', 'Could not reopen that debt.')}
            >
              Reopen
            </button>
          )}
          <button className="btn btn-danger btn-sm" onClick={() => removeDebt(d)}>
            Delete
          </button>
        </div>

        {payId === d.id && (
          <div className="cancel-box">
            <input
              type="number"
              step="0.01"
              min="0"
              value={payAmount}
              onChange={(e) => setPayAmount(e.target.value)}
              placeholder={'Amount (up to ' + d.remaining + ')'}
            />
            <input type="date" value={payDate} onChange={(e) => setPayDate(e.target.value)} />
            <input value={payNote} onChange={(e) => setPayNote(e.target.value)} placeholder="Note (optional)" maxLength={255} />
            <button className="btn btn-blue btn-sm" onClick={() => addPayment(d)}>
              Save payment
            </button>
          </div>
        )}
      </div>
    )
  }

  const form = WORDS[direction]

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Debts</h1>
          <p className="main-sub">Money people owe you, and money you owe, with part-payments and dates.</p>
        </div>
        <button className="btn btn-amber" onClick={() => setOpen(!open)}>
          {open ? 'Close' : 'Add a debt'}
        </button>
      </div>

      {error && <p className="auth-error">{error}</p>}

      {open && (
        <form className="card" onSubmit={add} style={{ marginBottom: 24 }}>
          <div className="form-grid">
            <label className="field">
              Type
              <select value={direction} onChange={(e) => setDirection(e.target.value as Direction)}>
                <option value="OWED_TO_ME">Someone owes me</option>
                <option value="I_OWE">I owe someone</option>
              </select>
            </label>
            <label className="field">
              {form.who}
              <input value={who} onChange={(e) => setWho(e.target.value)} required maxLength={255} />
            </label>
            <label className="field">
              {form.total} (R)
              <input type="number" step="0.01" min="0.01" value={amount} onChange={(e) => setAmount(e.target.value)} required />
            </label>
            <label className="field">
              {form.date}
              <input type="date" value={due} onChange={(e) => setDue(e.target.value)} />
            </label>
          </div>
          <label className="field">
            Note (optional)
            <input value={note} onChange={(e) => setNote(e.target.value)} maxLength={500} placeholder="What it was for" />
          </label>
          <button className="btn btn-blue" type="submit" disabled={saving}>
            {saving ? 'Saving...' : 'Save'}
          </button>
        </form>
      )}

      <div className="stats">
        <div className="card">
          <p className="stat-label">Owed to you</p>
          <p className="stat-value in">{loading ? '...' : money(totalIn, 'ZAR')}</p>
        </div>
        <div className="card">
          <p className="stat-label">You owe</p>
          <p className="stat-value out">{loading ? '...' : money(totalOut, 'ZAR')}</p>
        </div>
        <div className="card">
          <p className="stat-label">Net</p>
          <p className={'stat-value ' + (totalIn - totalOut >= 0 ? 'in' : 'out')}>
            {loading ? '...' : money(totalIn - totalOut, 'ZAR')}
          </p>
        </div>
      </div>

      <h2>{WORDS.OWED_TO_ME.title}</h2>
      {!loading && owedToMe.length === 0 && <p className="empty">Nobody owes you anything right now.</p>}
      {owedToMe.map(card)}

      <h2>{WORDS.I_OWE.title}</h2>
      {!loading && iOwe.length === 0 && <p className="empty">You do not owe anyone right now.</p>}
      {iOwe.map(card)}

      {settled.length > 0 && (
        <>
          <h2 style={{ marginTop: 28 }}>Settled</h2>
          {settled.map(card)}
        </>
      )}
    </>
  )
}
