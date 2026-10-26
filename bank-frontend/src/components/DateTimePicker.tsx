import { CalendarDays, Check, ChevronLeft, ChevronRight, Clock } from 'lucide-react'
import { useEffect, useMemo, useRef, useState } from 'react'

interface DateTimePickerProps {
  id: string
  value: string
  min?: string
  onChange: (value: string) => void
  required?: boolean
}

const pad = (value: number) => String(value).padStart(2, '0')
const dateKey = (date: Date) => `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`

function parseLocal(value: string) {
  const match = value.match(/^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2})/)
  if (!match) return null
  return new Date(Number(match[1]), Number(match[2]) - 1, Number(match[3]), Number(match[4]), Number(match[5]))
}

function formatValue(value: string) {
  const date = parseLocal(value)
  if (!date) return 'Выберите дату и время'
  return new Intl.DateTimeFormat('ru-RU', {
    day: '2-digit', month: '2-digit', year: 'numeric', hour: '2-digit', minute: '2-digit',
  }).format(date)
}

export default function DateTimePicker({ id, value, min, onChange, required }: DateTimePickerProps) {
  const selected = parseLocal(value)
  const minimum = min ? parseLocal(min) : null
  const initial = selected ?? minimum ?? new Date()
  const [open, setOpen] = useState(false)
  const [visibleMonth, setVisibleMonth] = useState(() => new Date(initial.getFullYear(), initial.getMonth(), 1))
  const rootRef = useRef<HTMLDivElement | null>(null)

  useEffect(() => {
    if (!open) return
    const close = (event: PointerEvent) => {
      if (!rootRef.current?.contains(event.target as Node)) setOpen(false)
    }
    const escape = (event: KeyboardEvent) => {
      if (event.key === 'Escape') setOpen(false)
    }
    document.addEventListener('pointerdown', close)
    document.addEventListener('keydown', escape)
    return () => {
      document.removeEventListener('pointerdown', close)
      document.removeEventListener('keydown', escape)
    }
  }, [open])

  const days = useMemo(() => {
    const first = new Date(visibleMonth.getFullYear(), visibleMonth.getMonth(), 1)
    const mondayOffset = (first.getDay() + 6) % 7
    const start = new Date(first)
    start.setDate(first.getDate() - mondayOffset)
    return Array.from({ length: 42 }, (_, index) => {
      const date = new Date(start)
      date.setDate(start.getDate() + index)
      return date
    })
  }, [visibleMonth])

  const update = (date: Date, hour = selected?.getHours() ?? 12, minute = selected?.getMinutes() ?? 0) => {
    const next = `${dateKey(date)}T${pad(hour)}:${pad(minute)}`
    onChange(min && next < min ? min.slice(0, 16) : next)
  }

  const setTime = (part: 'hour' | 'minute', raw: string) => {
    if (!selected || raw === '') return
    const parsed = Number(raw)
    const hour = part === 'hour' ? Math.min(23, Math.max(0, parsed)) : selected.getHours()
    const minute = part === 'minute' ? Math.min(59, Math.max(0, parsed)) : selected.getMinutes()
    update(selected, hour, minute)
  }

  const today = new Date()
  const selectedKey = selected ? dateKey(selected) : ''
  const minimumKey = minimum ? dateKey(minimum) : ''
  const monthLabel = new Intl.DateTimeFormat('ru-RU', { month: 'long', year: 'numeric' }).format(visibleMonth)

  return <div ref={rootRef} className={`date-time-picker ${open ? 'is-open' : ''}`}>
    <button id={id} type="button" className="form-control date-time-trigger" aria-haspopup="dialog" aria-expanded={open} aria-controls={`${id}-calendar`} aria-required={required} onClick={() => setOpen(current => !current)}>
      <span>{formatValue(value)}</span><CalendarDays size={18} aria-hidden="true" />
    </button>
    {open && <div id={`${id}-calendar`} className="date-time-popover" role="dialog" aria-modal="false" aria-label="Выбор даты и времени">
      <div className="date-time-header">
        <strong>{monthLabel}</strong>
        <div>
          <button type="button" aria-label="Предыдущий месяц" onClick={() => setVisibleMonth(current => new Date(current.getFullYear(), current.getMonth() - 1, 1))}><ChevronLeft size={18} /></button>
          <button type="button" aria-label="Следующий месяц" onClick={() => setVisibleMonth(current => new Date(current.getFullYear(), current.getMonth() + 1, 1))}><ChevronRight size={18} /></button>
        </div>
      </div>
      <div className="date-time-weekdays" aria-hidden="true">{['Пн', 'Вт', 'Ср', 'Чт', 'Пт', 'Сб', 'Вс'].map(day => <span key={day}>{day}</span>)}</div>
      <div className="date-time-days">
        {days.map(day => {
          const key = dateKey(day)
          const disabled = Boolean(minimumKey && key < minimumKey)
          const outside = day.getMonth() !== visibleMonth.getMonth()
          return <button key={key} type="button" className={`${outside ? 'is-outside' : ''} ${key === selectedKey ? 'is-selected' : ''} ${key === dateKey(today) ? 'is-today' : ''}`} disabled={disabled} aria-label={new Intl.DateTimeFormat('ru-RU', { dateStyle: 'long' }).format(day)} aria-pressed={key === selectedKey} onClick={() => update(day)}>{day.getDate()}</button>
        })}
      </div>
      <div className="date-time-footer">
        <div className="date-time-clock">
          <Clock size={16} aria-hidden="true" />
          <input aria-label="Часы" type="number" min="0" max="23" value={selected ? pad(selected.getHours()) : '12'} onFocus={event => event.currentTarget.select()} onChange={event => setTime('hour', event.target.value)} />
          <span>:</span>
          <input aria-label="Минуты" type="number" min="0" max="59" value={selected ? pad(selected.getMinutes()) : '00'} onFocus={event => event.currentTarget.select()} onChange={event => setTime('minute', event.target.value)} />
        </div>
        <button type="button" className="date-time-done" onClick={() => setOpen(false)}><Check size={16} /> Готово</button>
      </div>
    </div>}
  </div>
}
