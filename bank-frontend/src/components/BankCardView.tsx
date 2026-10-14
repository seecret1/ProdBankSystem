import type { BankCard } from '../types/bank'

function maskNumber(number: string) {
  const digits = number.replace(/\s/g, '')
  const last4 = digits.slice(-4)
  return `••••  ••••  ••••  ${last4}`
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

function formatMoney(amount: number, currency: string) {
  return new Intl.NumberFormat('ru-RU', {
    style: 'currency',
    currency,
    maximumFractionDigits: 2,
  }).format(amount)
}

export default function BankCardView({ card }: { card: BankCard }) {
  return (
    <article className={`bank-card ${cardClass(card.type)}`}>
      <div className="d-flex justify-content-between align-items-start">
        <strong>Aster Bank</strong>
        <span className="small">{typeLabel(card.type)}</span>
      </div>
      <div className="chip my-3" />
      <div className="fs-5 fw-semibold mb-3">{maskNumber(card.number)}</div>
      <div className="d-flex justify-content-between align-items-end">
        <div>
          <div className="small opacity-75">Держатель</div>
          <div className="fw-semibold">{card.holder || 'Клиент Aster Bank'}</div>
        </div>
        <div className="text-end">
          <div className="small opacity-75">{expiry(card.dateExpiry)}</div>
          {card.balance !== undefined && card.currency && (
            <div className="fw-bold">{formatMoney(card.balance, card.currency)}</div>
          )}
        </div>
      </div>
    </article>
  )
}
