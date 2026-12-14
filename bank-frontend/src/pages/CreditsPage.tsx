import { ArrowRight, RefreshCw } from 'lucide-react'
import { useCallback, useEffect, useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { getApiErrorMessage } from '../api/client'
import { createCredit, fetchCredits } from '../api/credits'
import CustomSelect from '../components/CustomSelect'
import type { CreditCreateRequest, CreditResponse } from '../types/bank'
import { formatMoney } from '../utils/format'

const initialForm: CreditCreateRequest = { creditType: 'CASH', creditLimit: 100000, currency: 'RUB', comment: '' }

export default function CreditsPage() {
  const [credits, setCredits] = useState<CreditResponse[]>([])
  const [form, setForm] = useState<CreditCreateRequest>(initialForm)
  const [loading, setLoading] = useState(true)
  const [pending, setPending] = useState(false)
  const [error, setError] = useState('')

  const loadCredits = useCallback(async (showLoader = true) => {
    if (showLoader) setLoading(true)
    try {
      setCredits(await fetchCredits())
      setError('')
    } catch (requestError) {
      setError(getApiErrorMessage(requestError, 'Не удалось загрузить кредиты.'))
    } finally {
      if (showLoader) setLoading(false)
    }
  }, [])

  useEffect(() => {
    const timer = window.setTimeout(() => void loadCredits(), 0)
    return () => window.clearTimeout(timer)
  }, [loadCredits])

  useEffect(() => {
    if (!credits.some((credit) => credit.status === 'PENDING')) return
    const timer = window.setInterval(() => void loadCredits(false), 2500)
    return () => window.clearInterval(timer)
  }, [credits, loadCredits])

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    setPending(true)
    setError('')
    try {
      const credit = await createCredit(form)
      setCredits((current) => [credit, ...current.filter((item) => item.id !== credit.id)])
      setForm(initialForm)
    } catch (requestError) {
      setError(getApiErrorMessage(requestError, 'Не удалось отправить заявку на кредит.'))
    } finally {
      setPending(false)
    }
  }

  return <div className="py-3">
    <div className="d-flex justify-content-between align-items-center gap-3 mb-3">
      <div><h3 className="section-title mb-1">Кредиты</h3><p className="muted mb-0">Статусы заявок обновляются автоматически.</p></div>
      <button type="button" className="btn btn-ghost d-flex align-items-center gap-2" disabled={loading || pending} onClick={() => void loadCredits()}><RefreshCw size={16} /> Обновить</button>
    </div>
    {error && <div className="alert alert-soft" role="alert">{error}</div>}
    <div className="row g-3">
      <div className="col-lg-5"><div className="panel">
        <h4 className="h5 section-title mb-1">Новый кредит</h4>
        <p className="muted">После создания заявка проходит через order-service и invoice-service.</p>
        <form onSubmit={(event) => void submit(event)}><fieldset disabled={pending}>
          <div className="mb-3"><label className="form-label" htmlFor="creditType">Тип кредита</label><CustomSelect id="creditType" value={form.creditType} options={[{ value: 'CASH', label: 'Потребительский' }]} onChange={(creditType) => setForm({ ...form, creditType })} /></div>
          <div className="mb-3"><label className="form-label" htmlFor="creditLimit">Сумма</label><input id="creditLimit" className="form-control" type="number" min="1" step="0.01" value={form.creditLimit} onChange={(event) => setForm({ ...form, creditLimit: Number(event.target.value) })} required /></div>
          <div className="mb-3"><label className="form-label" htmlFor="creditCurrency">Валюта</label><CustomSelect id="creditCurrency" value={form.currency} options={[{ value: 'RUB', label: 'RUB' }, { value: 'USD', label: 'USD' }, { value: 'EUR', label: 'EUR' }]} onChange={(currency) => setForm({ ...form, currency })} /></div>
          <div className="mb-3"><label className="form-label" htmlFor="creditComment">Цель кредита</label><textarea id="creditComment" className="form-control" rows={3} value={form.comment} onChange={(event) => setForm({ ...form, comment: event.target.value })} /></div>
          <button className="btn btn-sakura w-100" disabled={pending}>{pending ? 'Отправляем…' : 'Оформить кредит'}</button>
        </fieldset></form>
      </div></div>
      <div className="col-lg-7"><div className="panel">
        <h4 className="h5 section-title mb-3">Мои кредиты</h4>
        {loading ? <p className="muted mb-0">Загружаем кредиты…</p> : credits.length === 0 ? <p className="muted mb-0">Кредитов пока нет.</p> : credits.map((credit) =>
          <Link className="account-row text-decoration-none" to={`/app/credits/${encodeURIComponent(credit.id)}`} key={credit.id}>
            <div><div className="fw-semibold">{credit.creditType === 'CASH' ? 'Потребительский кредит' : credit.creditType}</div><div className="muted small">{credit.id}</div></div>
            <div className="text-end"><div className="fw-bold">{formatMoney(credit.creditLimit, credit.currency)}</div><span className={`status-badge status-${credit.status.toLowerCase()}`}>{credit.status}</span><ArrowRight size={16} className="ms-2" /></div>
          </Link>)}
      </div></div>
    </div>
  </div>
}
