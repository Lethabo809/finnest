import { useEffect, useState } from 'react'
import { api } from '../api'
import { money } from '../format'

type Pattern = {
  merchant: string
  cycle: string
  occurrences: number
  latestAmount: number
  lastDate: string
  nextExpected: string
  priceChanged: boolean
  previousAmount: number | null
  changedOn: string | null
  possibleDuplicate: boolean
  status: string
}

export default function RecurringSection() {
  const [items, setItems] = useState<Pattern[]>([])
  const [loading, setLoading] = useState(true)
  const [failed, setFailed] = useState(false)
  const [busy, setBusy] = useState('')
  const [message, setMessage] = useState('')

  useEffect(() => {
    api<Pattern[]>('/api/bank/recurring')
      .then(setItems)
      .catch(() => setFailed(true))
      .finally(() => setLoading(false))
  }, [])

  async function decide(p: Pattern, action: 'confirm' | 'dismiss') {
    setBusy(p.merchant)
    setMessage('')
    try {
      await api('/api/bank/recurring/' + action, {
        method: 'POST',
        body: JSON.stringify({ merchant: p.merchant }),
      })
      setItems((prev) => prev.filter((x) => x.merchant !== p.merchant))
      if (action === 'confirm') {
        setMessage(p.merchant + ' was added to your subscriptions.')
      }
    } catch {
      setMessage('Could not save that. Try again.')
    } finally {
      setBusy('')
    }
  }

  return (
    <>
      <h2>Recurring payments</h2>
      <p className="main-sub">Found in your statements. Confirm the ones that are real subscriptions.</p>
      {message && <p className="empty">{message}</p>}
      {failed && <p className="auth-error">Could not load recurring payments.</p>}
      {!loading && !failed && items.length === 0 && (
        <p className="empty">No recurring payments to review.</p>
      )}
      {items.map((p) => (
        <div key={p.merchant + p.cycle} className="card bank-imp">
          <div>
            <b>{p.merchant}</b>
            <small>
              {p.cycle.toLowerCase()} · {p.occurrences} charges · last {p.lastDate} · next expected {p.nextExpected}
            </small>
            {p.priceChanged && p.previousAmount !== null && (
              <small>
                Price changed from {money(-p.previousAmount, 'ZAR')} to {money(-p.latestAmount, 'ZAR')}
              </small>
            )}
            {p.possibleDuplicate && <small>Possible duplicate charge</small>}
          </div>
          <div>
            <b className="out">{money(-p.latestAmount, 'ZAR')}</b>
            <button className="btn btn-blue btn-sm" disabled={busy === p.merchant} onClick={() => decide(p, 'confirm')}>
              Confirm
            </button>
            <button className="btn btn-sm" disabled={busy === p.merchant} onClick={() => decide(p, 'dismiss')}>
              Dismiss
            </button>
          </div>
        </div>
      ))}
    </>
  )
}
