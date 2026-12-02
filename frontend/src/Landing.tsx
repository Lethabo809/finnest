import './landing.css'

const scattered = [
  'Email receipts',
  'Phone gallery',
  'Bank app',
  'Spreadsheets',
  'Paper folders',
  'Calendar reminders',
  'Forgotten free trials',
]

const familiar = [
  {
    pain: 'The slip is under the bed. Somewhere.',
    fix: 'Snap it once. FinNest keeps it, reads it and finds it in seconds.',
  },
  {
    pain: '“No slip, no refund.”',
    fix: 'Your proof of purchase is one search away, even months later.',
  },
  {
    pain: 'The free trial charged you. Again.',
    fix: 'FinNest warns you before it ends, and keeps your cancellation as proof.',
  },
  {
    pain: 'A debit order you can’t explain.',
    fix: 'Import your statement and see every payment that keeps coming back.',
  },
  {
    pain: 'Tax time, hunting for every receipt.',
    fix: 'Everything is already in one searchable place when you need it.',
  },
  {
    pain: 'Month end, and out comes the calculator.',
    fix: 'See what you’re already committed to before the month even gets tight.',
  },
]

const features = [
  {
    title: 'Free trial guard',
    replaces: 'Replaces: remembering to cancel',
    text: 'Add a free trial and FinNest warns you before it ends, so it never charges you by surprise. Your cancellation confirmation is kept as proof.',
  },
  {
    title: 'Subscriptions',
    replaces: 'Replaces: guessing what you pay for',
    text: 'See every subscription and what you commit to each month, and spot price rises like R99 becoming R129.',
  },
  {
    title: 'Receipt Vault',
    replaces: 'Replaces: the shoebox and the gallery',
    text: 'Snap or upload a receipt. FinNest reads the retailer, date and total, keeps the original, and makes it searchable.',
  },
  {
    title: 'Statements',
    replaces: 'Replaces: scrolling your bank app',
    text: 'Import a CSV statement and FinNest finds the recurring payments you may have forgotten about.',
  },
  {
    title: 'Reminders',
    replaces: 'Replaces: calendar alerts you ignore',
    text: 'Trial endings and renewals, surfaced before they cost you, built from your real records.',
  },
  {
    title: 'Warranties and returns',
    replaces: 'Replaces: hunting for the slip',
    text: 'Warranty and return deadlines sit on the purchase, with proof of purchase one tap away.',
  },
  {
    title: 'Refunds and claims',
    replaces: 'Replaces: “I’ll follow up later”',
    text: 'Track money you are owed, with deadlines, evidence and the outcome in one record.',
  },
  {
    title: 'Document centre',
    replaces: 'Replaces: paper folders',
    text: 'Payslips, tax certificates, policies and contracts, stored securely and searchable.',
  },
]

const steps = [
  { n: '1', title: 'Receipt', text: 'You photograph the TV slip. FinNest saves it and reads the details.' },
  { n: '2', title: 'Warranty', text: 'You add the warranty. It lives on the same purchase record.' },
  { n: '3', title: 'Reminder', text: 'FinNest warns you before the return window and warranty end.' },
  { n: '4', title: 'Claim', text: 'The TV breaks. Slip, warranty and claim are already together.' },
]

const trust = [
  { title: 'No bank passwords. Ever.', text: 'FinNest never asks for or stores your online banking login.' },
  { title: 'Your data is yours', text: 'Every record is private to your account and checked on every request.' },
  { title: 'Originals stay untouched', text: 'What you upload is exactly what you get back.' },
  { title: 'You stay in control', text: 'You decide what to store, connect and share.' },
]

export default function Landing() {
  return (
    <div className="lp">
      <header className="lp-nav">
        <a className="lp-logo" href="#top">FinNest</a>
        <nav>
          <a href="#familiar">Sound familiar?</a>
          <a href="#trials">Free trials</a>
          <a href="#features">Features</a>
          <a href="#trust">Security</a>
          <a href="/login">Log in</a>
          <a className="btn btn-amber" href="/register">Get started</a>
        </nav>
      </header>

      <section className="lp-hero" id="top">
        <div className="lp-wrap">
          <h1>Your money is everywhere. That’s costing you.</h1>
          <p className="lp-lead">
            Slips under the bed. Trials in your head. Month end at the calculator. We’ve all been there, and FinNest is
            how you stop.
          </p>
          <div className="lp-chips">
            {scattered.map((c, i) => (
              <span key={c} className={'lp-chip c' + (i % 4)}>{c}</span>
            ))}
          </div>
          <div className="lp-btns">
            <a className="btn btn-amber" href="/register">Get started</a>
            <a className="btn lp-ghost-light" href="#familiar">See why</a>
          </div>
        </div>
      </section>

      <section className="lp-section" id="familiar">
        <div className="lp-wrap">
          <p className="lp-eyebrow">Sound familiar?</p>
          <h2>It’s not you. Your money is just scattered.</h2>
          <p className="lp-body lp-intro">
            Nobody was ever taught to keep a financial life in six different places. So here’s what happens, and here’s
            how we fix each one.
          </p>
          <div className="lp-grid3">
            {familiar.map((f) => (
              <div className="card" key={f.pain}>
                <p className="lp-pain">{f.pain}</p>
                <p className="lp-fix">{f.fix}</p>
              </div>
            ))}
          </div>
        </div>
      </section>

      <section className="lp-section lp-alt" id="solution">
        <div className="lp-wrap lp-split">
          <div>
            <p className="lp-eyebrow">The fix</p>
            <h2>FinNest puts it in one place.</h2>
            <p className="lp-tag">Your entire financial life. One home.</p>
            <p className="lp-body">
              Receipts, subscriptions, warranties, refunds and documents, all connected, so you’re not the one holding
              it all in your head. We hold it. You get on with your life.
            </p>
          </div>
          <div className="card lp-mock">
            <div className="lp-alert">Spotify trial ends tomorrow. Cancel or keep it?</div>
            <div className="lp-row teal">
              <div>
                Takealot
                <small>20 Nov 2026 · Electronics</small>
              </div>
              <b>R1 249.00</b>
            </div>
            <div className="lp-row blue">
              <div>
                Netflix
                <small>Price rose from R99.00 to R129.00</small>
              </div>
              <b>R129.00</b>
            </div>
            <div className="lp-row blue">
              <div>
                Antivirus
                <small>Renews 30 Jan 2027</small>
              </div>
              <b>R600.00</b>
            </div>
          </div>
        </div>
      </section>

      <section className="lp-section" id="trials">
        <div className="lp-wrap lp-split">
          <div className="card lp-mock">
            <div className="lp-alert">Spotify trial ends tomorrow. R59.99 will be charged unless you cancel.</div>
            <div className="lp-row teal">
              <div>
                Trial started
                <small>You added it the day you signed up</small>
              </div>
              <b>Day 1</b>
            </div>
            <div className="lp-row blue">
              <div>
                FinNest reminds you
                <small>Before the end date, so there’s time to act</small>
              </div>
              <b>Day 27</b>
            </div>
            <div className="lp-row teal">
              <div>
                Cancelled in time
                <small>Confirmation CNX-48213 saved as proof</small>
              </div>
              <b>R0.00</b>
            </div>
          </div>
          <div>
            <p className="lp-eyebrow">Free trials</p>
            <h2>Never pay for a trial you forgot to cancel.</h2>
            <p className="lp-body">
              Free trials are built to be forgotten. The date passes, your card is charged, and money you never meant
              to spend is gone, right when you can least spare it.
            </p>
            <p className="lp-body">
              FinNest watches the end date so you don’t have to, warns you in time, and keeps your cancellation
              confirmation as proof. Cancel before it charges, and keep every cent.
            </p>
          </div>
        </div>
      </section>

      <section className="lp-section lp-alt" id="monthend">
        <div className="lp-wrap lp-split">
          <div>
            <p className="lp-eyebrow">Month end</p>
            <h2>Put the calculator away.</h2>
            <p className="lp-body">
              The salary lands, the debit orders hit, and by the 20th you’re counting again. FinNest shows what you’re
              already committed to each month, so month end holds no surprises.
            </p>
            <p className="lp-body">
              No spreadsheet to build. Add your subscriptions or import your statement, and the picture is there.
            </p>
          </div>
          <div className="card lp-mock">
            <div className="lp-row blue">
              <div>
                Committed this month
                <small>Subscriptions and recurring payments</small>
              </div>
              <b>R249.00</b>
            </div>
            <div className="lp-row teal">
              <div>
                Next renewal
                <small>Netflix, in 3 days</small>
              </div>
              <b>R129.00</b>
            </div>
            <div className="lp-alert">Netflix went up from R99.00 to R129.00 on 3 Nov.</div>
          </div>
        </div>
      </section>

      <section className="lp-section" id="features">
        <div className="lp-wrap">
          <p className="lp-eyebrow">Features</p>
          <h2>Every scattered place, now inside FinNest.</h2>
          <div className="lp-grid4">
            {features.map((f) => (
              <div className="card" key={f.title}>
                <h3>{f.title}</h3>
                <p className="lp-replaces">{f.replaces}</p>
                <p className="lp-body">{f.text}</p>
              </div>
            ))}
          </div>
        </div>
      </section>

      <section className="lp-section lp-alt">
        <div className="lp-wrap">
          <p className="lp-eyebrow">How it connects</p>
          <h2>One purchase. One record. Everything attached.</h2>
          <div className="lp-grid4">
            {steps.map((s) => (
              <div className="lp-step" key={s.n}>
                <span className="lp-num">{s.n}</span>
                <h3>{s.title}</h3>
                <p className="lp-body">{s.text}</p>
              </div>
            ))}
          </div>
        </div>
      </section>

      <section className="lp-section lp-dark" id="trust">
        <div className="lp-wrap">
          <p className="lp-eyebrow light">Security and privacy</p>
          <h2>Your money is personal. We treat it that way.</h2>
          <div className="lp-grid4">
            {trust.map((t) => (
              <div className="lp-trust" key={t.title}>
                <h3>{t.title}</h3>
                <p>{t.text}</p>
              </div>
            ))}
          </div>
        </div>
      </section>

      <section className="lp-cta">
        <div className="lp-wrap">
          <h2>Nothing slips through.</h2>
          <p className="lp-lead">Start with one receipt or one free trial. We’ll take it from there.</p>
          <a className="btn btn-amber" href="/register">Get started</a>
        </div>
      </section>

      <footer className="lp-footer">
        <div className="lp-wrap">
          <b>FinNest</b>
          <span>Your entire financial life. One home.</span>
        </div>
      </footer>
    </div>
  )
}