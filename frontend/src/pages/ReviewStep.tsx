import { useCallback, useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { api, ApiError } from '../api'
import { useAuth } from '../auth'
import { money } from '../format'
import '../app.css'
import '../subs.css'
import '../setup.css'

type Review = {
  completed: boolean
  incomeComplete: boolean
  expensesComplete: boolean
  declaredAccountCount: number | null
  accountsAdded: number
  accountsReady: number
  accountsComplete: boolean
  monthlyIncome: number
  monthlyExpenses: number
  canFinish: boolean
}

type Target = 'income' | 'expenses' | 'accounts'

function Check({
  ok,
  title,
  detail,
  onFix,
}: {
  ok: boolean
  title: string
  detail: string
  onFix: () => void
}) {
  return (
    <div className={'card item-row' + (ok ? ' answered' : '')}>
      <div className="item-label">
        <b>{title}</b>
        <small>{detail}</small>
      </div>
      <div className="item-inputs">
        <span className={'setup-pill ' + (ok ? 'ok' : 'warn')}>{ok ? 'Done' : 'To do'}</span>
        {!ok && (
          <button type="button" className="btn btn-sm" onClick={onFix}>
            Go there
          </button>
        )}
      </div>
    </div>
  )
}

export default function ReviewStep({
  onBack,
  goTo,
}: {
  onBack: () => void
  goTo: (step: Target) => void
}) {
  const { logout } = useAuth()
  const navigate = useNavigate()
  const [review, setReview] = useState<Review | null>(null)
  const [error, setError] = useState('')
  const [confirmed, setConfirmed] = useState(false)
  const [busy, setBusy] = useState(false)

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
      setReview(await api<Review>('/api/onboarding/review'))
    } catch (err) {
      fail(err, 'Could not load your review.')
    }
  }, [fail])

  useEffect(() => {
    load()
  }, [load])

  async function finish() {
    setError('')
    setBusy(true)
    try {
      await api<Review>('/api/onboarding/finish', { method: 'POST' })
      navigate('/app')
    } catch (err) {
      if (err instanceof ApiError && err.status === 409) {
        setError('Something is still missing. Check the list above.')
        await load()
      } else {
        fail(err, 'Could not finish your setup.')
      }
      setBusy(false)
    }
  }

  const accountsDetail = !review
    ? ''
    : review.declaredAccountCount === null
      ? 'Tell us how many accounts you use.'
      : review.accountsAdded + ' of ' + review.declaredAccountCount + ' accounts added, ' + review.accountsReady +
        ' with statements covering the last three full months.'

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Review and finish</h1>
          <p className="main-sub">
            Check everything below. When it is all done, confirm and press Done to build your dashboard. You can
            update your information any time after.
          </p>
        </div>
      </div>
      {error && <p className="auth-error">{error}</p>}
      {!review && !error && <p className="empty">Loading...</p>}

      {review && (
        <>
          {review.completed && (
            <p className="setup-done">
              You have already finished setup. <Link to="/app">Go to your dashboard</Link>
            </p>
          )}

          <Check
            ok={review.incomeComplete}
            title="Income"
            detail={review.incomeComplete ? 'Every income row is answered.' : 'Some income rows are still unanswered.'}
            onFix={() => goTo('income')}
          />
          <Check
            ok={review.expensesComplete}
            title="Expenses"
            detail={
              review.expensesComplete ? 'Every expense row is answered.' : 'Some expense rows are still unanswered.'
            }
            onFix={() => goTo('expenses')}
          />
          <Check ok={review.accountsComplete} title="Bank accounts and statements" detail={accountsDetail} onFix={() => goTo('accounts')} />

          <div className="card setup-block">
            <b>What you told us</b>
            <small style={{ display: 'block', color: 'var(--muted)', marginBottom: 8 }}>
              Everything converted to a monthly amount.
            </small>
            <div className="bank-imp">
              <span>Monthly income</span>
              <b>{money(review.monthlyIncome, 'ZAR')}</b>
            </div>
            <div className="bank-imp">
              <span>Monthly expenses</span>
              <b>{money(review.monthlyExpenses, 'ZAR')}</b>
            </div>
          </div>

          {!review.completed && (
            <label className="card item-row">
              <span>I confirm that the information above is correct.</span>
              <input type="checkbox" checked={confirmed} onChange={(e) => setConfirmed(e.target.checked)} />
            </label>
          )}

          <div className="setup-nav">
            <button type="button" className="btn" onClick={onBack}>
              Back
            </button>
            {!review.completed && (
              <button
                type="button"
                className="btn btn-blue"
                disabled={!review.canFinish || !confirmed || busy}
                onClick={finish}
              >
                {busy ? 'Finishing...' : 'Done'}
              </button>
            )}
          </div>
        </>
      )}
    </>
  )
}
