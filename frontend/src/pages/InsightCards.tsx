import { useEffect, useState } from 'react'
import { api } from '../api'
import '../app.css'
import '../insights.css'

type Line = { label: string; value: string }
type Insight = { id: string; tone: 'good' | 'warn' | 'info'; title: string; body: string; lines: Line[] }

export default function InsightCards() {
  const [items, setItems] = useState<Insight[]>([])

  useEffect(() => {
    api<Insight[]>('/api/insights')
      .then(setItems)
      .catch(() => setItems([]))
  }, [])

  if (items.length === 0) return null

  return (
    <>
      <h2>Your story</h2>
      {items.map((i) => (
        <div key={i.id} className={'card insight ' + i.tone}>
          <h3>{i.title}</h3>
          <p>{i.body}</p>
          {i.lines.length > 0 && (
            <div className="insight-lines">
              {i.lines.map((l) => (
                <div key={l.label} className="insight-line">
                  <span>{l.label}</span>
                  <b>{l.value}</b>
                </div>
              ))}
            </div>
          )}
        </div>
      ))}
    </>
  )
}
