import { ArrowDownLeft, ArrowUpRight, CreditCard, Landmark, Plus, Send, Smartphone } from 'lucide-react'
import { useMemo } from 'react'
import { Link } from 'react-router-dom'
import BankCardView from '../components/BankCardView'
import { demoAccounts, demoCards, demoOperations } from '../data/demo'
import { formatDateTime, formatMoney, maskAccount } from '../utils/format'

export default function Dashboard() {
  const totalRub = useMemo(
    () => demoAccounts.filter((a) => a.currency === 'RUB').reduce((sum, a) => sum + a.balance, 0),
    [],
  )

  return (
    <div className="py-3">
      <div className="row g-3 mb-3">
        <div className="col-lg-8">
          <div className="panel h-100">
            <div className="d-flex justify-content-between align-items-start mb-3">
              <div>
                <div className="muted small">Всего на рублёвых счетах</div>
                <div className="display-6 fw-bold">{formatMoney(totalRub, 'RUB')}</div>
              </div>
              <span className="badge-soft">обновлено сейчас</span>
            </div>
            <div className="row g-2">
              {[
                { to: '/app/transfer', icon: Send, label: 'Перевести' },
                { to: '/app/cards', icon: CreditCard, label: 'Карты' },
                { to: '/app/accounts', icon: Landmark, label: 'Счета' },
                { to: '/app/transfer', icon: Smartphone, label: 'Оплатить' },
                { to: '/app/accounts', icon: Plus, label: 'Пополнить' },
              ].map((action) => {
                const Icon = action.icon
                return (
                  <div className="col" key={action.label}>
                    <Link to={action.to} className="quick-action d-block">
                      <Icon size={18} className="mb-1" />
                      <div>{action.label}</div>
                    </Link>
                  </div>
                )
              })}
            </div>
          </div>
        </div>
        <div className="col-lg-4">
          <div className="panel h-100">
            <div className="muted small">Сегодня</div>
            <h3 className="h5 fw-bold">Светлая сакура над кабинетом</h3>
            <p className="muted mb-0">
              Карты, счета и операции в тёмной палитре: чёрный, графит, серый и белый, с фиолетовым акцентом.
            </p>
          </div>
        </div>
      </div>

      <div className="row g-3">
        <div className="col-xl-7">
          <div className="d-flex justify-content-between align-items-center mb-2">
            <h3 className="h5 mb-0 section-title">Карты</h3>
            <Link to="/app/cards">Все карты</Link>
          </div>
          <div className="row g-3">
            {demoCards.slice(0, 2).map((card) => (
              <div className="col-md-6" key={card.number}>
                <BankCardView card={card} />
              </div>
            ))}
          </div>
          <div className="panel mt-3">
            <h3 className="h5 section-title mb-3">Счета</h3>
            {demoAccounts.map((account) => (
              <div className="account-row" key={account.id}>
                <div>
                  <div className="fw-semibold">{account.name}</div>
                  <div className="muted small">{maskAccount(account.invoiceNumber)}</div>
                </div>
                <div className="text-end">
                  <div className="fw-bold">{formatMoney(account.balance, account.currency)}</div>
                  <span className="badge-soft">{account.status}</span>
                </div>
              </div>
            ))}
          </div>
        </div>
        <div className="col-xl-5">
          <div className="panel">
            <h3 className="h5 section-title mb-3">Операции</h3>
            {demoOperations.map((op) => (
              <div className="account-row" key={op.id}>
                <div className="d-flex gap-2 align-items-center">
                  {op.direction === 'in' ? (
                    <ArrowDownLeft size={18} />
                  ) : (
                    <ArrowUpRight size={18} />
                  )}
                  <div>
                    <div className="fw-semibold">{op.title}</div>
                    <div className="muted small">
                      {op.category} · {formatDateTime(op.date)}
                    </div>
                  </div>
                </div>
                <div className={op.direction === 'in' ? 'amount-in fw-bold' : 'amount-out fw-bold'}>
                  {op.direction === 'in' ? '+' : '−'}
                  {formatMoney(op.amount, op.currency)}
                </div>
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  )
}
