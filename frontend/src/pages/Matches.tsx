import { useEffect, useState } from 'react'
import { api, ApiError } from '../api'
import { useAuth } from '../auth'
import { money } from '../format'
import '../app.css'
import '../subs.css'
import '../match.css'

type Cand = { transactionId: string; date: string; description: string; amount: number; score: number }
type Sugg = {
  receipt: { id: string; retailer: string | null; date: string; total: number }
  candidates: Cand[]
}
type Link = {
  receiptId: string
  transactionId: string
  retailer: string | null
  receiptDate: string
  total: number
  txDate: string
  description: string
  amount: number
}

export default function Matches() {
  const { logout } = useAuth()
  const [suggs, setSuggs] = useState<Sugg[]>([])
  const [links, setLinks] = useState<Link[]>([])
  const [loaded, setLoaded] = useState(false)
  const [error, setError] = useState('')
  const [tick, setTick] = useState(0)

  useEffect(() => {
    let cancelled = false
    Promise.all([api<Sugg[]>('/api/matches/suggestions'), api<Link[]>('/api/matches/links')])
      .then(([s, l]) => {
        if (cancelled) return
        setSuggs(s)
        setLinks(l)
        setLoaded(true)
        setError('')
      })
      .catch((err) => {
        if (cancelled) return
        if (err instanceof ApiError && err.status === 401) {
          logout()
        } else {
          setError('Could not load your matches.')
        }
      })
    return () => {
      cancelled = true
    }
  }, [tick, logout])

  async function act(run: () => Promise<unknown>, fallback: string) {
    setError('')
    try {
      await run()
      setTick((t) => t + 1)
    } catch (err) {
      if (err instanceof ApiError && err.status === 401) {
        logout()
      } else {
        setError(fallback)
      }
    }
  }

  function link(receiptId: string, transactionId: string) {
    return act(
      () =>
        api('/api/matches/receipts/' + receiptId + '/link', {
          method: 'POST',
          body: JSON.stringify({ transactionId }),
        }),
      'Could not link that receipt.',
    )
  }

  function unlink(receiptId: string) {
    return act(() => api('/api/matches/receipts/' + receiptId + '/link', { method: 'DELETE' }), 'Could not unlink that receipt.')
  }

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Receipt matches</h1>
          <p className="main-sub">Link each receipt to the bank payment it belongs to, so proof of purchase is one click away.</p>
        </div>
      </div>
      {error && <p className="auth-error">{error}</p>}

      <h2>Suggested matches</h2>
      {loaded && suggs.length === 0 && (
        <p className="empty">No suggestions right now. Receipts need a date and total, and a bank statement covering that date.</p>
      )}
      {suggs.map((s) => (
        <div key={s.receipt.id} className="card">
          <div className="match-head">
            <b>{s.receipt.retailer ?? 'Receipt'}</b>
            <b>{money(s.receipt.total, 'ZAR')}</b>
          </div>
          <small>Receipt dated {s.receipt.date}</small>
          {s.candidates.map((c) => (
            <div key={c.transactionId} className="match-row">
              <div>
                {c.description}
                <small>{c.date}</small>
              </div>
              <div className="match-right">
                <b>{money(Math.abs(c.amount), 'ZAR')}</b>
                <button className="btn btn-blue btn-sm" onClick={() => link(s.receipt.id, c.transactionId)}>
                  Link
                </button>
              </div>
            </div>
          ))}
        </div>
      ))}

      {links.length > 0 && <h2>Linked</h2>}
      {links.map((l) => (
        <div key={l.receiptId} className="card match-head">
          <div>
            <b>{l.retailer ?? 'Receipt'}</b> · {money(l.total, 'ZAR')}
            <small>
              Paid {l.txDate} · {l.description}
            </small>
          </div>
          <button className="btn btn-sm" onClick={() => unlink(l.receiptId)}>
            Unlink
          </button>
        </div>
      ))}
    </>
  )
}
