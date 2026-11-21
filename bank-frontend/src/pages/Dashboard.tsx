import { ArrowRight, BadgeRussianRuble, CreditCard, Landmark, Plus, Send, Sparkles } from 'lucide-react'
import { useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { fetchYourCards } from '../api/cards'
import { getApiErrorMessage } from '../api/client'
import BankCardView from '../components/BankCardView'
import type { BankCard } from '../types/bank'

export default function Dashboard() {
  const [cards, setCards] = useState<BankCard[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    void fetchYourCards()
      .then(setCards)
      .catch((requestError: unknown) => {
        setCards([])
        setError(getApiErrorMessage(requestError, 'Не удалось загрузить карты.'))
      })
      .finally(() => setLoading(false))
  }, [])

  const activeCards = useMemo(() => cards.filter((card) => card.status === 'ACTIVE' || card.status === 'EXTENDED').length, [cards])

  const actions = [
    { to: '/app/transfer', icon: Send, label: 'Перевести' },
    { to: '/app/cards', icon: CreditCard, label: 'Карты' },
    { to: '/app/credits', icon: BadgeRussianRuble, label: 'Кредит' },
    { to: '/app/accounts', icon: Landmark, label: 'Счета' },
    { to: '/app/cards', icon: Plus, label: 'Новая карта' },
  ]

  return (
    <div className="py-3 dashboard-page">
      {error && <div className="alert alert-soft">{error}</div>}

      <section className="dashboard-card-hero panel" aria-labelledby="dashboard-card-hero-title">
        <div className="dashboard-card-hero__copy">
          <div className="dashboard-card-hero__eyebrow"><Sparkles size={15} /> Aster Collection</div>
          <h1 id="dashboard-card-hero-title">Карты, которые работают на ваши планы</h1>
          <p>Управляйте расходами, доступными средствами и безопасностью каждой карты из одного кабинета.</p>
          <div className="dashboard-card-hero__meta" aria-label="Сводка по картам">
            <span><strong>{loading ? '…' : error ? '—' : cards.length}</strong> всего</span>
            <span><strong>{loading ? '…' : error ? '—' : activeCards}</strong> активных</span>
          </div>
          <Link className="btn btn-sakura dashboard-card-hero__action" to="/app/cards">
            Управлять картами <ArrowRight size={17} />
          </Link>
        </div>
        <div className="dashboard-card-hero__visual">
          <div className="dashboard-card-hero__orbit" aria-hidden="true" />
          <img src="/aster-dashboard-cards.png" alt="Коллекция карт Aster Bank с визуальной статистикой" />
          <span className="dashboard-card-hero__tag dashboard-card-hero__tag--top">Контроль расходов</span>
          <span className="dashboard-card-hero__tag dashboard-card-hero__tag--bottom">Защита 24/7</span>
        </div>
      </section>

      <div className="row g-3 mb-3">
        <div className="col-lg-8">
          <div className="panel h-100">
            <div className="d-flex justify-content-between align-items-start mb-3">
              <div>
                <div className="muted small">Продукты Aster Bank</div>
                <div className="display-6 fw-bold">{loading ? '…' : error ? '—' : cards.length}</div>
                <div className="muted">карт, из них активных — {activeCards}</div>
              </div>
              <span className="badge-soft">данные card-service</span>
            </div>
            <div className="row g-2">
              {actions.map((action) => {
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
            <div className="muted small">Статус кабинета</div>
            <h3 className="h5 fw-bold">Подключён к микросервисам</h3>
            <p className="muted mb-0">Карты, кредиты и платежи отправляются через API Gateway. Статусы заказов обновляются асинхронно через Kafka.</p>
          </div>
        </div>
      </div>

      <div className="d-flex justify-content-between align-items-center mb-2">
        <h3 className="h5 mb-0 section-title">Последние карты</h3>
        <Link to="/app/cards">Все карты</Link>
      </div>
      {cards.length === 0
        ? <div className="panel muted">{error ? 'Данные карт временно недоступны.' : 'Карт пока нет. Выпустите первую карту в разделе «Карты».'}</div>
        : <div className="row g-3">{cards.slice(0, 2).map((card) => <div className="col-md-6" key={card.number}><BankCardView card={card} /></div>)}</div>}
    </div>
  )
}
