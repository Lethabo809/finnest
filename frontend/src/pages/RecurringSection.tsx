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

  useEffect(() => {
    api<Pattern[]>('/api/bank/recurring')
      .then(setItems)
      .catch(() => setFailed(true))
      .finally(() => setLoading(false))
  }, [])

  return (
    <>
      <h2>Recurring payments</h2>
      {failed && <p className="auth-error">Could not load recurring payments.</p>}
      {!loading && !failed && items.length === 0 && (
        <p className="empty">No recurring payments detected yet.</p>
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
          <b className="out">{money(-p.latestAmount, 'ZAR')}</b>
        </div>
      ))}
    </>
  )
}
