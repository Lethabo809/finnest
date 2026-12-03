import { useCallback, useEffect, useState } from 'react'
import { api, ApiError } from '../api'
import { useAuth } from '../auth'
import { money } from '../format'
import '../app.css'
import '../subs.css'
import '../setup.css'

type Kind = 'INCOME' | 'EXPENSE'

type Row = {
  key: string
  label: string
  custom: boolean
  answered: boolean
  amount: number | null
  frequency: string
  expectedDay: number | null
}

type View = {
  income: Row[]
  expenses: Row[]
  incomeComplete: boolean
  expensesComplete: boolean
}

const FREQUENCIES: [string, string][] = [
  ['WEEKLY', 'Weekly'],
  ['BIWEEKLY', 'Every 2 weeks'],
  ['MONTHLY', 'Monthly'],
  ['ANNUAL', 'Yearly'],
]

function parseAmount(text: string): number | null {
  const t = text.replace(/\s/g, '').replace(',', '.')
  if (t === '') return null
  const n = Number(t)
  return Number.isFinite(n) && n >= 0 && n <= 100000000 ? n : null
}

function parseDay(text: string): number | null {
  const n = Number(text)
  return Number.isInteger(n) && n >= 1 && n <= 31 ? n : null
}

function ItemRow({
  row,
  kind,
  onSave,
  onClear,
}: {
  row: Row
  kind: Kind
  onSave: (row: Row, amount: number, frequency: string, day: number | null) => Promise<void>
  onClear: (row: Row) => Promise<void>
}) {
  const [text, setText] = useState(row.amount === null ? '' : String(row.amount))
  const [freq, setFreq] = useState(row.frequency)
  const [dayText, setDayText] = useState(row.expectedDay === null ? '' : String(row.expectedDay))
  const [busy, setBusy] = useState(false)
  const amount = parseAmount(text)

  async function save(value: number) {
    setBusy(true)
    try {
      await onSave(row, value, freq, kind === 'INCOME' && freq === 'MONTHLY' ? parseDay(dayText) : null)
    } finally {
      setBusy(false)
    }
  }

  async function clear() {
    setBusy(true)
    try {
      await onClear(row)
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className={'card item-row' + (row.answered ? ' answered' : '')}>
      <div className="item-label">
        <b>{row.label}</b>
        <small>{row.answered ? 'Saved: ' + money(row.amount ?? 0, 'ZAR') : 'Not answered yet'}</small>
      </div>
      <div className="item-inputs">
        <input
          className="item-amount"
          inputMode="decimal"
          placeholder="R amount"
          value={text}
          onChange={(e) => setText(e.target.value)}
        />
        {kind === 'INCOME' && (
          <select value={freq} onChange={(e) => setFreq(e.target.value)}>
            {FREQUENCIES.map(([v, l]) => (
              <option key={v} value={v}>
                {l}
              </option>
            ))}
          </select>
        )}
        {kind === 'INCOME' && freq === 'MONTHLY' && (
          <input
            className="item-day"
            inputMode="numeric"
            placeholder="Pay day"
            value={dayText}
            onChange={(e) => setDayText(e.target.value)}
          />
        )}
        <button
          type="button"
          className="btn btn-blue btn-sm"
          disabled={busy || amount === null}
          onClick={() => save(amount ?? 0)}
        >
          Save
        </button>
        <button type="button" className="btn btn-sm" disabled={busy} onClick={() => save(0)}>
          None (R0.00)
        </button>
        {row.answered && (
          <button type="button" className="btn btn-danger btn-sm" disabled={busy} onClick={clear}>
            {row.custom ? 'Remove' : 'Clear'}
          </button>
        )}
      </div>
    </div>
  )
}

function AddRow({
  kind,
  onAdd,
}: {
  kind: Kind
  onAdd: (label: string, amount: number, frequency: string) => Promise<void>
}) {
  const [label, setLabel] = useState('')
  const [text, setText] = useState('')
  const [freq, setFreq] = useState('MONTHLY')
  const [busy, setBusy] = useState(false)
  const amount = parseAmount(text)

  async function add() {
    if (!label.trim() || amount === null) return
    setBusy(true)
    try {
      await onAdd(label.trim(), amount, kind === 'INCOME' ? freq : 'MONTHLY')
      setLabel('')
      setText('')
      setFreq('MONTHLY')
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="card item-row item-add">
      <div className="item-label">
        <b>Not listed? Add another row</b>
        <small>Name it and enter the amount.</small>
      </div>
      <div className="item-inputs">
        <input
          placeholder={kind === 'INCOME' ? 'e.g. Tutoring' : 'e.g. Gym'}
          value={label}
          maxLength={120}
          onChange={(e) => setLabel(e.target.value)}
        />
        <input
          className="item-amount"
          inputMode="decimal"
          placeholder="R amount"
          value={text}
          onChange={(e) => setText(e.target.value)}
        />
        {kind === 'INCOME' && (
          <select value={freq} onChange={(e) => setFreq(e.target.value)}>
            {FREQUENCIES.map(([v, l]) => (
              <option key={v} value={v}>
                {l}
              </option>
            ))}
          </select>
        )}
        <button
          type="button"
          className="btn btn-blue btn-sm"
          disabled={busy || !label.trim() || amount === null}
          onClick={add}
        >
          Add row
        </button>
      </div>
    </div>
  )
}

export default function ItemsStep({
  kind,
  onBack,
  onNext,
}: {
  kind: Kind
  onBack?: () => void
  onNext: () => void
}) {
  const { logout } = useAuth()
  const [view, setView] = useState<View | null>(null)
  const [error, setError] = useState('')
  const isIncome = kind === 'INCOME'

  const fail = useCallback(
    (err: unknown, fallback: string) => {
      if (err instanceof ApiError && err.status === 401) {
        logout()
        return
      }
      if (err instanceof ApiError && err.status === 400) {
        setError('Check the amount and try again.')
        return
      }
      setError(fallback)
    },
    [logout],
  )

  useEffect(() => {
    api<View>('/api/profile')
      .then(setView)
      .catch((err) => fail(err, 'Could not load your profile.'))
  }, [fail])

  async function save(row: Row, amount: number, frequency: string, day: number | null) {
    setError('')
    try {
      setView(
        await api<View>('/api/profile/items/' + encodeURIComponent(row.key), {
          method: 'PUT',
          body: JSON.stringify({ amount, frequency, expectedDay: day }),
        }),
      )
    } catch (err) {
      fail(err, 'Could not save that amount.')
    }
  }

  async function clear(row: Row) {
    setError('')
    try {
      setView(await api<View>('/api/profile/items/' + encodeURIComponent(row.key), { method: 'DELETE' }))
    } catch (err) {
      fail(err, 'Could not clear that row.')
    }
  }

  async function add(label: string, amount: number, frequency: string) {
    setError('')
    try {
      setView(
        await api<View>('/api/profile/items/custom', {
          method: 'POST',
          body: JSON.stringify({ kind, label, amount, frequency, expectedDay: null }),
        }),
      )
    } catch (err) {
      if (err instanceof ApiError && err.status === 409) {
        setError('You have reached the limit of custom rows.')
      } else {
        fail(err, 'Could not add that row.')
      }
    }
  }

  const rows = view ? (isIncome ? view.income : view.expenses) : []
  const complete = view ? (isIncome ? view.incomeComplete : view.expensesComplete) : false
  const answered = rows.filter((r) => r.answered).length

  return (
    <>
      <div className="page-head">
        <div>
          <h1>{isIncome ? 'Your income' : 'Your monthly expenses'}</h1>
          <p className="main-sub">
            {isIncome
              ? 'Enter what you receive from each source. If one does not apply, press None (R0.00) so we know you answered it on purpose.'
              : 'Enter what you spend each month on each item. If one does not apply, press None (R0.00) so we know you answered it on purpose.'}{' '}
            Not listed? Add your own row at the bottom.
          </p>
        </div>
      </div>
      {error && <p className="auth-error">{error}</p>}
      {!view && !error && <p className="empty">Loading...</p>}

      {view && (
        <>
          <p className="setup-progress">
            {answered} of {rows.length} answered
          </p>
          {rows.map((r) => (
            <ItemRow
              key={[r.key, r.answered, r.amount, r.frequency, r.expectedDay].join(':')}
              row={r}
              kind={kind}
              onSave={save}
              onClear={clear}
            />
          ))}
          <AddRow kind={kind} onAdd={add} />
          <div className="setup-nav">
            {onBack ? (
              <button type="button" className="btn" onClick={onBack}>
                Back
              </button>
            ) : (
              <span />
            )}
            <button type="button" className="btn btn-blue" disabled={!complete} onClick={onNext}>
              {complete ? 'Next' : 'Answer every row to continue'}
            </button>
          </div>
        </>
      )}
    </>
  )
}
