import { useState, type FormEvent } from 'react'
import { createCredit } from '../api/credits'
import { getApiErrorMessage } from '../api/client'
import type { CreditCreateRequest, CreditResponse } from '../types/bank'
import { formatMoney } from '../utils/format'

const STORAGE_KEY = 'prodbank.recent-credits'

function readRecentCredits(): CreditResponse[] {
  try {
    return JSON.parse(localStorage.getItem(STORAGE_KEY) ?? '[]') as CreditResponse[]
  } catch {
    return []
  }
}

export default function CreditsPage() {
  const [credits, setCredits] = useState<CreditResponse[]>(readRecentCredits)
  const [form, setForm] = useState<CreditCreateRequest>({ creditType: 'CASH', creditLimit: 100000, currency: 'RUB', comment: '' })
  const [pending, setPending] = useState(false)
  const [error, setError] = useState('')

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    setPending(true)
    setError('')
    try {
      const credit = await createCredit(form)
      const next = [credit, ...credits.filter((item) => item.id !== credit.id)]
      setCredits(next)
      localStorage.setItem(STORAGE_KEY, JSON.stringify(next))
    } catch (requestError) {
      setError(getApiErrorMessage(requestError, 'Не удалось отправить заявку на кредит.'))
    } finally {
      setPending(false)
    }
  }

  return <div className="py-3"><div className="row g-3"><div className="col-lg-5"><div className="panel"><h3 className="section-title mb-1">Новый кредит</h3><p className="muted">После создания заявка проходит через order-service и invoice-service.</p>{error && <div className="alert alert-soft">{error}</div>}<form onSubmit={(event) => void submit(event)}><div className="mb-3"><label className="form-label" htmlFor="creditType">Тип кредита</label><select id="creditType" className="form-select" value={form.creditType} onChange={(event) => setForm({ ...form, creditType: event.target.value as CreditCreateRequest['creditType'] })}><option value="CASH">Потребительский</option></select></div><div className="mb-3"><label className="form-label" htmlFor="creditLimit">Сумма</label><input id="creditLimit" className="form-control" type="number" min="1" step="0.01" value={form.creditLimit} onChange={(event) => setForm({ ...form, creditLimit: Number(event.target.value) })} required /></div><div className="mb-3"><label className="form-label" htmlFor="creditCurrency">Валюта</label><select id="creditCurrency" className="form-select" value={form.currency} onChange={(event) => setForm({ ...form, currency: event.target.value })}><option value="RUB">RUB</option><option value="USD">USD</option><option value="EUR">EUR</option></select></div><div className="mb-3"><label className="form-label" htmlFor="creditComment">Цель кредита</label><textarea id="creditComment" className="form-control" rows={3} value={form.comment} onChange={(event) => setForm({ ...form, comment: event.target.value })} /></div><button className="btn btn-sakura w-100" disabled={pending}>{pending ? 'Отправляем…' : 'Оформить кредит'}</button></form></div></div><div className="col-lg-7"><div className="panel"><h3 className="h5 section-title mb-3">Последние заявки</h3>{credits.length === 0 ? <p className="muted mb-0">Созданные в этой сессии заявки появятся здесь.</p> : credits.map((credit) => <div className="account-row" key={credit.id}><div><div className="fw-semibold">{credit.creditType === 'CASH' ? 'Потребительский кредит' : credit.creditType}</div><div className="muted small">{credit.id}</div></div><div className="text-end"><div className="fw-bold">{formatMoney(credit.creditLimit, credit.currency)}</div><span className={`status-badge status-${credit.status.toLowerCase()}`}>{credit.status}</span></div></div>)}</div></div></div></div>
}
