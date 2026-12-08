import { ArrowLeft, RefreshCw } from 'lucide-react'
import { useCallback, useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { getApiErrorMessage } from '../api/client'
import { fetchCredit } from '../api/credits'
import type { CreditResponse } from '../types/bank'
import { formatMoney } from '../utils/format'

export default function CreditDetailsPage() {
  const { id = '' } = useParams()
  const [credit, setCredit] = useState<CreditResponse | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const loadCredit = useCallback(async () => {
    if (!id) return
    setLoading(true)
    try {
      setCredit(await fetchCredit(id))
      setError('')
    } catch (requestError) {
      setError(getApiErrorMessage(requestError, 'Не удалось загрузить информацию о кредите.'))
    } finally {
      setLoading(false)
    }
  }, [id])

  useEffect(() => {
    const timer = window.setTimeout(() => void loadCredit(), 0)
    return () => window.clearTimeout(timer)
  }, [loadCredit])

  return <div className="py-3">
    <div className="d-flex justify-content-between align-items-center gap-3 mb-3">
      <Link className="btn btn-ghost d-flex align-items-center gap-2" to="/app/credits"><ArrowLeft size={16} /> К кредитам</Link>
      <button type="button" className="btn btn-ghost d-flex align-items-center gap-2" disabled={loading} onClick={() => void loadCredit()}><RefreshCw size={16} /> Обновить</button>
    </div>
    {error && <div className="alert alert-soft" role="alert">{error}</div>}
    {loading ? <div className="panel muted">Загружаем кредит…</div> : credit && <div className="panel">
      <div className="d-flex justify-content-between align-items-start gap-3 mb-4"><div><div className="muted small">Кредит</div><h3 className="section-title mb-1">{credit.creditType === 'CASH' ? 'Потребительский' : credit.creditType}</h3><div className="muted small">{credit.id}</div></div><span className={`status-badge status-${credit.status.toLowerCase()}`}>{credit.status}</span></div>
      <dl className="row mb-0">
        <div className="col-md-4 mb-3"><dt className="muted small">Сумма</dt><dd className="fw-bold mb-0">{formatMoney(credit.creditLimit, credit.currency)}</dd></div>
        <div className="col-md-4 mb-3"><dt className="muted small">Доступно</dt><dd className="fw-bold mb-0">{formatMoney(credit.availableCredit, credit.currency)}</dd></div>
        <div className="col-md-4 mb-3"><dt className="muted small">Использовано</dt><dd className="fw-bold mb-0">{formatMoney(credit.usedAmount, credit.currency)}</dd></div>
      </dl>
    </div>}
  </div>
}
