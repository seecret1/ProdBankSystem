import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { fetchInvoice, type Invoice } from '../api/cardOperations'
import type { BankCard } from '../types/bank'
import CardStatusView from './CardStatusView'

function maskNumber(number: string) {
  const digits = number.replace(/\s/g, '')
  const last4 = digits.slice(-4)
  return `••••  ••••  ••••  ${last4}`
}

function formatNumber(number: string) {
  return number.replace(/\s/g, '').replace(/(.{4})(?=.)/g, '$1 ')
}

function expiry(date: string) {
  const [year, month] = date.split('-')
  return `${month}/${year.slice(2)}`
}

function cardClass(type: BankCard['type']) {
  if (type === 'CREDIT') return 'credit'
  if (type === 'DEBIT_PERSONAL') return 'personal'
  return 'debit'
}

function typeLabel(type: BankCard['type']) {
  if (type === 'CREDIT') return 'Кредитная'
  if (type === 'DEBIT_PERSONAL') return 'Персональная'
  return 'Дебетовая'
}

function accountStatusLabel(status: Invoice['status'] | null | undefined, failed: boolean) {
  if (failed) return 'СЧЕТ НЕДОСТУПЕН'
  if (status === undefined) return 'СЧЕТ ЗАГРУЖАЕТСЯ'
  if (status === 'ACTIVE') return 'СЧЕТ АКТИВЕН'
  if (status === 'BLOCKED') return 'СЧЕТ ЗАБЛОКИРОВАН'
  if (status === 'FREEZE') return 'СЧЕТ ЗАМОРОЖЕН'
  return 'СЧЕТ НЕ СОЗДАН'
}

function formatMoney(amount: number, currency: string) {
  return new Intl.NumberFormat('ru-RU', {
    style: 'currency',
    currency,
    maximumFractionDigits: 2,
  }).format(amount)
}

export default function BankCardView({ card, showDetailsLink = true, showFullNumber = false, onNumberToggle, accountStatus, fetchAccountStatus = true }: { card: BankCard; showDetailsLink?: boolean; showFullNumber?: boolean; onNumberToggle?: () => void; accountStatus?: Invoice['status'] | null; fetchAccountStatus?: boolean }) {
  const [loadedAccountStatus, setLoadedAccountStatus] = useState<Invoice['status'] | undefined>()
  const [accountStatusFailed, setAccountStatusFailed] = useState(false)
  const displayedNumber = showFullNumber ? formatNumber(card.number) : maskNumber(card.number)
  const resolvedAccountStatus = card.invoiceId
    ? accountStatus ?? loadedAccountStatus
    : null

  useEffect(() => {
    let active = true
    if (!fetchAccountStatus || accountStatus !== undefined || !card.invoiceId) return () => { active = false }

    void fetchInvoice(card.invoiceId, card.type)
      .then(invoice => { if (active) setLoadedAccountStatus(invoice.status) })
      .catch(() => { if (active) setAccountStatusFailed(true) })

    return () => { active = false }
  }, [accountStatus, card.invoiceId, card.type, fetchAccountStatus])

  return (
    <article className={`bank-card ${cardClass(card.type)}`}>
      <div className="d-flex justify-content-between align-items-start">
        <strong>Aster Bank</strong>
        <span className="small">{typeLabel(card.type)}</span>
      </div>
      <div className="d-flex justify-content-between align-items-center gap-2 my-3">
        <div className="chip" />
        <CardStatusView status={card.status} compact />
      </div>
      <div className={`bank-card-account-status ${resolvedAccountStatus === 'BLOCKED' ? 'is-blocked' : resolvedAccountStatus === 'FREEZE' ? 'is-frozen' : ''}`} role="status">
        {accountStatusLabel(resolvedAccountStatus, accountStatusFailed)}
      </div>
      {onNumberToggle ? (
        <button type="button" className="bank-card-number-button fs-5 fw-semibold mb-3" aria-label={showFullNumber ? 'Скрыть номер карты' : 'Показать номер карты'} aria-pressed={showFullNumber} onClick={onNumberToggle}>{displayedNumber}</button>
      ) : (
        <div className="fs-5 fw-semibold mb-3">{displayedNumber}</div>
      )}
      <div className="d-flex justify-content-between align-items-end">
        <div>
          <div className="small opacity-75">Держатель</div>
          <div className="fw-semibold">{card.holder || 'Клиент Aster Bank'}</div>
        </div>
        <div className="text-end">
          <div className="small opacity-75">{expiry(card.dateExpiry)}</div>
          {card.balance !== undefined && card.currency && (
            <div className="bank-card-balance">
              <div className="small opacity-75">Баланс</div>
              <div className="fw-bold">{formatMoney(card.balance, card.currency)}</div>
            </div>
          )}
        </div>
      </div>
      {showDetailsLink && card.id && <Link className="bank-card-details-link" to={`/app/cards/${encodeURIComponent(card.id)}`} aria-label={`Подробнее о карте ${card.number.slice(-4)}`}>Подробнее о карте →</Link>}
    </article>
  )
}
