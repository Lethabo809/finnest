import { useState } from 'react'
import '../app.css'
import '../subs.css'
import '../setup.css'
import AccountsStep from './AccountsStep'
import ItemsStep from './ItemsStep'
import ReviewStep from './ReviewStep'

type Step = 'income' | 'expenses' | 'accounts' | 'review'

const STEPS: { key: Step; label: string }[] = [
  { key: 'income', label: 'Income' },
  { key: 'expenses', label: 'Expenses' },
  { key: 'accounts', label: 'Bank accounts' },
  { key: 'review', label: 'Review' },
]

export default function Setup() {
  const [step, setStep] = useState<Step>('income')
  const index = STEPS.findIndex((s) => s.key === step)

  return (
    <>
      <ol className="setup-steps">
        {STEPS.map((s, i) => (
          <li key={s.key} className={'setup-step' + (s.key === step ? ' on' : i < index ? ' past' : '')}>
            <button type="button" onClick={() => setStep(s.key)}>
              {i + 1}. {s.label}
            </button>
          </li>
        ))}
      </ol>

      {step === 'income' && <ItemsStep key="income" kind="INCOME" onNext={() => setStep('expenses')} />}
      {step === 'expenses' && (
        <ItemsStep
          key="expenses"
          kind="EXPENSE"
          onBack={() => setStep('income')}
          onNext={() => setStep('accounts')}
        />
      )}
      {step === 'accounts' && (
        <>
          <AccountsStep />
          <div className="setup-nav">
            <button type="button" className="btn" onClick={() => setStep('expenses')}>
              Back
            </button>
            <button type="button" className="btn btn-blue" onClick={() => setStep('review')}>
              Next
            </button>
          </div>
        </>
      )}
      {step === 'review' && <ReviewStep key="review" onBack={() => setStep('accounts')} goTo={setStep} />}
    </>
  )
}
