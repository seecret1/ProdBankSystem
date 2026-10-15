import { Plus, RefreshCw, X } from 'lucide-react'
import { useCallback, useEffect, useState, type FormEvent } from 'react'
import { createCard, fetchYourCards } from '../api/cards'
import { getApiErrorMessage } from '../api/client'
import BankCardView from '../components/BankCardView'
import CardStatusView from '../components/CardStatusView'
import type { AddressRequest, BankCard, CardCreateRequest } from '../types/bank'

function deliveryDateOffset(days: number) {
  const date = new Date()
  date.setDate(date.getDate() + days)
  date.setMinutes(date.getMinutes() - date.getTimezoneOffset())
  return date.toISOString().slice(0, 16)
}

interface DeliveryForm extends AddressRequest {
  plannedDeliveryTime: string
}

const initialDelivery: DeliveryForm = {
  plannedDeliveryTime: deliveryDateOffset(2),
  address: '',
  zipCode: '',
  city: '',
  countryCode: 'RUS',
}

const initialForm: CardCreateRequest = {
  type: 'DEBIT',
  paymentSystem: 'MIR',
  currency: 'RUB',
  balance: 0,
  receivingMethod: 'DIGITAL',
  comment: '',
}

export default function CardsPage() {
  const [cards, setCards] = useState<BankCard[]>([])
  const [loading, setLoading] = useState(true)
  const [hasLoaded, setHasLoaded] = useState(false)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [showForm, setShowForm] = useState(false)
  const [submitting, setSubmitting] = useState(false)
  const [form, setForm] = useState<CardCreateRequest>(initialForm)
  const [delivery, setDelivery] = useState<DeliveryForm>(initialDelivery)
  const [filter, setFilter] = useState('ALL')
  const visibleCards = cards.filter((card) => filter === 'ALL' || card.status === filter || (filter === 'ACTIVE' && card.status === 'EXTENDED'))
  const requiresDelivery = form.receivingMethod === 'DELIVERY_COURIER' || form.type === 'DEBIT_PERSONAL'

  const loadCards = useCallback(async () => {
    setLoading(true)
    setError('')
    setSuccess('')
    try {
      setCards(await fetchYourCards())
      setHasLoaded(true)
    } catch (requestError) {
      setError(getApiErrorMessage(requestError, 'Не удалось загрузить карты.'))
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    let mounted = true
    void fetchYourCards()
      .then((data) => {
        if (mounted) { setCards(data); setHasLoaded(true) }
      })
      .catch((requestError: unknown) => {
        if (mounted) setError(getApiErrorMessage(requestError, 'Не удалось загрузить карты.'))
      })
      .finally(() => {
        if (mounted) setLoading(false)
      })
    return () => {
      mounted = false
    }
  }, [])

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    setSubmitting(true)
    setError('')
    setSuccess('')
    try {
      const card = await createCard({
        ...form,
        cardDeliveryRequest: requiresDelivery
          ? {
              plannedDeliveryTime: new Date(delivery.plannedDeliveryTime).toISOString(),
              address: {
                address: delivery.address,
                zipCode: delivery.zipCode,
                city: delivery.city,
                countryCode: delivery.countryCode.toUpperCase(),
              },
            }
          : undefined,
      })
      setCards((current) => [card, ...current])
      setHasLoaded(true)
      setForm(initialForm)
      setDelivery({ ...initialDelivery, plannedDeliveryTime: deliveryDateOffset(2) })
      setFilter('ALL')
      setShowForm(false)
      setSuccess('Заявка на выпуск карты создана. Статус обновится после обработки заказа.')
    } catch (requestError) {
      setError(getApiErrorMessage(requestError, 'Не удалось выпустить карту.'))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div className="py-3 cards-workspace">
      <div className="cards-heading d-flex justify-content-between align-items-center gap-3 mb-3">
        <div>
          <h3 className="section-title mb-1">Мои карты</h3>
          <div className="muted small">Ваши карты и заявки на выпуск — в одном месте</div>
        </div>
        <div className="d-flex gap-2">
          <button className="btn btn-ghost" type="button" aria-label="Обновить список карт" title="Обновить список карт" onClick={() => void loadCards()} disabled={loading || submitting}>
            <RefreshCw size={16} />
          </button>
          <button className="btn btn-sakura d-flex align-items-center gap-2" type="button" disabled={submitting} aria-expanded={showForm} aria-controls="new-card-form" onClick={() => { setShowForm((value) => !value); setDelivery((value) => ({ ...value, plannedDeliveryTime: deliveryDateOffset(2) })) }}>
            {showForm ? <X size={17} /> : <Plus size={17} />}
            {showForm ? 'Закрыть' : 'Выпустить карту'}
          </button>
        </div>
      </div>

      <div className="cards-overview mb-4">
        <div><span className="muted small">Всего карт и заявок</span><strong>{loading || !hasLoaded ? '—' : cards.length}</strong></div>
        <div><span className="muted small">Активных карт</span><strong>{loading || !hasLoaded ? '—' : cards.filter((card) => card.status === 'ACTIVE' || card.status === 'EXTENDED').length}</strong></div>
        <div><span className="muted small">Ожидают решения</span><strong>{loading || !hasLoaded ? '—' : cards.filter((card) => card.status === 'PENDING').length}</strong></div>
      </div>
      {error && <div className="alert alert-soft" role="alert">{error}</div>}
      {success && <div className="alert alert-success-soft" role="status">{success}</div>}

      {showForm && (
        <div className="panel mb-4" id="new-card-form">
          <h4 className="h5 section-title mb-3">Новая карта</h4>
          <p className="muted small">Выберите карту и способ получения. После отправки заявка пройдёт проверку. Для доставки потребуется свободный курьер.</p>
          <form onSubmit={(event) => void submit(event)}>
            <fieldset disabled={submitting}>
            <div className="row g-3">
              <div className="col-md-3">
                <label className="form-label" htmlFor="cardType">Тип</label>
                <select id="cardType" className="form-select" value={form.type} onChange={(event) => {
                  const type = event.target.value as CardCreateRequest['type']
                  setForm({ ...form, type, receivingMethod: type === 'DEBIT_PERSONAL' && form.receivingMethod === 'DIGITAL' ? 'OFFICE' : form.receivingMethod })
                }}>
                  <option value="DEBIT">Дебетовая</option>
                  <option value="DEBIT_PERSONAL">Именная дебетовая</option>
                  <option value="CREDIT">Кредитная</option>
                </select>
              </div>
              <div className="col-md-3">
                <label className="form-label" htmlFor="paymentSystem">Платёжная система</label>
                <select id="paymentSystem" className="form-select" value={form.paymentSystem} onChange={(event) => setForm({ ...form, paymentSystem: event.target.value as CardCreateRequest['paymentSystem'] })}>
                  <option value="MIR">МИР</option>
                </select>
              </div>
              <div className="col-md-3">
                <label className="form-label" htmlFor="currency">Валюта</label>
                <select id="currency" className="form-select" value={form.currency} onChange={(event) => setForm({ ...form, currency: event.target.value })}>
                  <option value="RUB">RUB</option><option value="USD">USD</option><option value="EUR">EUR</option>
                </select>
              </div>
              <div className="col-md-3">
                <label className="form-label" htmlFor="balance">{form.type === 'CREDIT' ? 'Кредитный лимит' : 'Начальный баланс'}</label>
                <input id="balance" type="number" min={form.type === 'CREDIT' ? '0.01' : '0'} step="0.01" className="form-control" value={form.balance} onChange={(event) => setForm({ ...form, balance: Number(event.target.value) })} required />
              </div>
              <div className="col-md-3">
                <label className="form-label" htmlFor="receiving">Получение</label>
                <select id="receiving" className="form-select" value={form.receivingMethod} onChange={(event) => setForm({ ...form, receivingMethod: event.target.value as CardCreateRequest['receivingMethod'] })}>
                  <option value="DIGITAL" disabled={form.type === 'DEBIT_PERSONAL'}>Цифровая карта</option><option value="OFFICE">В офисе</option><option value="DELIVERY_COURIER">Курьером</option>
                </select>
              </div>
              {requiresDelivery && (
                <>
                  <div className="col-12"><div className="form-section-label">Данные доставки карты</div><p className="muted small mb-0">Если свободного курьера нет, заявка будет отклонена. Статус выпуска можно проверить в списке карт.</p></div>
                  <div className="col-md-6">
                    <label className="form-label" htmlFor="deliveryAddress">Адрес</label>
                    <input id="deliveryAddress" className="form-control" value={delivery.address} onChange={(event) => setDelivery({ ...delivery, address: event.target.value })} required />
                  </div>
                  <div className="col-md-3">
                    <label className="form-label" htmlFor="deliveryCity">Город</label>
                    <input id="deliveryCity" className="form-control" value={delivery.city} onChange={(event) => setDelivery({ ...delivery, city: event.target.value })} required />
                  </div>
                  <div className="col-md-3">
                    <label className="form-label" htmlFor="deliveryZip">Индекс</label>
                    <input id="deliveryZip" className="form-control" value={delivery.zipCode} onChange={(event) => setDelivery({ ...delivery, zipCode: event.target.value })} required />
                  </div>
                  <div className="col-md-4">
                    <label className="form-label" htmlFor="deliveryCountry">Код страны</label>
                    <input id="deliveryCountry" className="form-control" minLength={3} maxLength={3} value={delivery.countryCode} onChange={(event) => setDelivery({ ...delivery, countryCode: event.target.value.replace(/[^a-zA-Z]/g, '').toUpperCase() })} required />
                  </div>
                  <div className="col-md-8">
                    <label className="form-label" htmlFor="deliveryTime">Желаемое время получения</label>
                    <input id="deliveryTime" type="datetime-local" className="form-control" min={deliveryDateOffset(1)} value={delivery.plannedDeliveryTime} onChange={(event) => setDelivery({ ...delivery, plannedDeliveryTime: event.target.value })} required />
                  </div>
                </>
              )}
              <div className="col-12">
                <label className="form-label" htmlFor="cardComment">Комментарий</label>
                <input id="cardComment" className="form-control" maxLength={255} value={form.comment} onChange={(event) => setForm({ ...form, comment: event.target.value })} />
              </div>
            </div>
            <button className="btn btn-sakura mt-3" type="submit" disabled={submitting}>{submitting ? 'Отправляем…' : 'Выпустить'}</button>
            </fieldset>
          </form>
        </div>
      )}

      <div className="card-filters mb-3" role="group" aria-label="Фильтр карт">
        {[['ALL', 'Все'], ['ACTIVE', 'Активные'], ['PENDING', 'Оформляются'], ['REJECTED', 'Отклонены']].map(([value, label]) => (
          <button key={value} type="button" className={`card-filter ${filter === value ? 'is-selected' : ''}`} aria-pressed={filter === value} onClick={() => setFilter(value)}>{label}</button>
        ))}
      </div>
      {cards.some((card) => card.status === 'PENDING') && <p className="muted small">Есть заявки в обработке. Нажмите «Обновить список карт», чтобы проверить решение.</p>}
      {loading ? (
        <div className="panel muted">Загружаем карты…</div>
      ) : !hasLoaded ? (<div className="panel muted" role="status">Не удалось получить список карт. Попробуйте обновить страницу позже.</div>) : cards.length === 0 ? (
        <div className="panel empty-state"><CreditCardPlaceholder /><h4 className="h5 mt-3">Карт пока нет</h4><p className="muted mb-0">Выпустите первую цифровую или пластиковую карту.</p></div>
      ) : visibleCards.length === 0 ? (
        <div className="panel empty-state"><h4 className="h5">В этой категории пока нет карт</h4><button className="btn btn-ghost mt-2" type="button" onClick={() => setFilter('ALL')}>Показать все карты</button></div>
      ) : (
        <div className="row g-3">
          {visibleCards.map((card, index) => <div className="col-md-6 col-xl-4" key={`${card.number}-${index}`}><BankCardView card={card} /><div className="panel mt-2"><CardStatusView status={card.status} />{(card.status === 'ACTIVE' || card.status === 'EXTENDED') && card.dateActivation && <div className="d-flex justify-content-between mt-3 small"><span className="muted">Активация</span><span>{card.dateActivation}</span></div>}</div></div>)}
        </div>
      )}
    </div>
  )
}

function CreditCardPlaceholder() {
  return <div className="brand-mark mx-auto">+</div>
}
