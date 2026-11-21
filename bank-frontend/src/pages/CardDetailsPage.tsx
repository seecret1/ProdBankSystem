import { useCallback, useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { Eye, EyeOff } from 'lucide-react'
import { fetchCard } from '../api/cards'
import { getApiErrorMessage } from '../api/client'
import BankCardView from '../components/BankCardView'
import CardStatusView from '../components/CardStatusView'
import CardOperations from '../components/CardOperations'
import type { Invoice } from '../api/cardOperations'
import type { BankCard } from '../types/bank'
import { formatMoney } from '../utils/format'

function formatDate(value: string | null) {
  if (!value) return '—'
  const [year, month, day] = value.split('-')
  return `${day}.${month}.${year}`
}

export default function CardDetailsPage() {
  const { id } = useParams<{ id: string }>()
  return id ? <CardDetails key={id} id={id} /> : <div className="alert alert-soft" role="alert">Не указан ID карты.</div>
}

function CardDetails({ id }: { id: string }) {
  const [card, setCard] = useState<BankCard | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [showNumber, setShowNumber] = useState(false)
  const [revision, setRevision] = useState(0)
  const [invoiceSummary, setInvoiceSummary] = useState<Pick<Invoice, 'balance' | 'currency' | 'status' | 'availableAmount' | 'creditLimit' | 'availableCredit' | 'usedAmount'> | null>(null)
  const updateInvoiceSummary = useCallback((invoice: Invoice) => {
    setInvoiceSummary({
      balance: invoice.balance,
      currency: invoice.currency,
      status: invoice.status,
      availableAmount: invoice.availableAmount,
      creditLimit: invoice.creditLimit,
      availableCredit: invoice.availableCredit,
      usedAmount: invoice.usedAmount,
    })
  }, [])

  useEffect(() => {
    let active = true
    void fetchCard(id)
      .then((data) => { if (active) setCard(data) })
      .catch((reason: unknown) => {
        if (active) setError(getApiErrorMessage(reason, 'Не удалось загрузить карту.'))
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [id, revision])

  return <div className="py-3">
    <Link to="/app/cards" className="d-inline-block mb-3">← Все карты</Link>
    <div className="d-flex justify-content-between align-items-center gap-3 mb-4">
      <h3 className="section-title mb-0">Просмотр карты</h3>
      <button type="button" className="btn btn-ghost" disabled={loading} onClick={() => {
        setLoading(true)
        setError('')
        setCard(null)
        setInvoiceSummary(null)
        setShowNumber(false)
        setRevision((value) => value + 1)
      }}>Обновить</button>
    </div>
    {error && <div className="alert alert-soft" role="alert">{error}</div>}
    {loading ? <div className="panel muted" role="status">Загружаем карту…</div> : card && <div className="row g-4">
      <div className="col-lg-6"><div className="card-opening-animation"><BankCardView card={invoiceSummary ? { ...card, ...invoiceSummary } : card} showDetailsLink={false} showFullNumber={showNumber} onNumberToggle={() => setShowNumber(value => !value)} accountStatus={card.invoiceId ? invoiceSummary?.status : null} fetchAccountStatus={false} /></div>
        <CardOperations card={card} onCardChanged={() => setRevision(value => value + 1)} onInvoiceChanged={updateInvoiceSummary} />
      </div>
      <div className="col-lg-6">
        <section className="panel">
          <h4 className="h5 mb-3">Сведения о карте</h4>
          <CardStatusView status={card.status} />
          <dl className="card-details-list mb-0">
            <div><dt>Номер карты</dt><dd>
              <span className="d-inline-flex align-items-center gap-2">
                <span className="card-number">{showNumber ? card.number.replace(/\s/g, '').replace(/(.{4})(?=.)/g, '$1 ') : `•••• •••• •••• ${card.number.slice(-4)}`}</span>
                <button type="button" className="btn btn-ghost sensitive-value-toggle" aria-label={showNumber ? 'Скрыть номер карты' : 'Показать номер карты'} aria-pressed={showNumber} onClick={() => setShowNumber((value) => !value)}>
                  {showNumber ? <EyeOff size={18} aria-hidden="true" /> : <Eye size={18} aria-hidden="true" />}
                </button>
              </span>
            </dd></div>
            <div><dt>Тип карты</dt><dd>{card.type === 'CREDIT' ? 'Кредитная' : card.type === 'DEBIT_PERSONAL' ? 'Именная дебетовая' : 'Дебетовая'}</dd></div>
            {card.type === 'CREDIT' && invoiceSummary && <>
              <div><dt>Доступно</dt><dd>{formatMoney(invoiceSummary.availableAmount ?? invoiceSummary.balance, invoiceSummary.currency)}</dd></div>
              <div><dt>Использовано</dt><dd>{formatMoney(invoiceSummary.usedAmount ?? 0, invoiceSummary.currency)}</dd></div>
              {invoiceSummary.creditLimit !== undefined && <div><dt>Кредитный лимит</dt><dd>{formatMoney(invoiceSummary.creditLimit, invoiceSummary.currency)}</dd></div>}
              {invoiceSummary.balance > 0 && <div><dt>Собственные средства</dt><dd>{formatMoney(invoiceSummary.balance, invoiceSummary.currency)}</dd></div>}
            </>}
            <div><dt>Платёжная система</dt><dd>{card.paymentSystem === 'MIR' ? 'МИР' : card.paymentSystem}</dd></div>
            {(card.status === 'ACTIVE' || card.status === 'EXTENDED') && <div><dt>Дата активации</dt><dd>{formatDate(card.dateActivation)}</dd></div>}
            <div><dt>Действует до</dt><dd>{formatDate(card.dateExpiry)}</dd></div>
          </dl>
        </section>
      </div>
    </div>}
  </div>
}
