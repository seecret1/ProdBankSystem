import { Plus, RefreshCw, X } from 'lucide-react'
import { useCallback, useEffect, useState, type FormEvent } from 'react'
import { createCard, fetchYourCards } from '../api/cards'
import { getApiErrorMessage } from '../api/client'
import BankCardView from '../components/BankCardView'
import type { AddressRequest, BankCard, CardCreateRequest } from '../types/bank'

function dateOffset(years: number) {
  const date = new Date()
  date.setFullYear(date.getFullYear() + years)
  return date.toISOString().slice(0, 10)
}

function deliveryDateOffset(days: number) {
  const date = new Date()
  date.setDate(date.getDate() + days)
  date.setMinutes(date.getMinutes() - date.getTimezoneOffset())
  return date.toISOString().slice(0, 16)
}

function formatCardNumber(value: string) {
  return value.replace(/\D/g, '').slice(0, 16).replace(/(.{4})(?=.)/g, '$1 ')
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
  number: '',
  type: 'DEBIT',
  dateActivation: dateOffset(0),
  dateExpiry: dateOffset(4),
  currency: 'RUB',
  balance: 0,
  receivingMethod: 'DIGITAL',
  comment: '',
}

export default function CardsPage() {
  const [cards, setCards] = useState<BankCard[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [showForm, setShowForm] = useState(false)
  const [submitting, setSubmitting] = useState(false)
  const [form, setForm] = useState<CardCreateRequest>(initialForm)
  const [delivery, setDelivery] = useState<DeliveryForm>(initialDelivery)
  const requiresDelivery = form.receivingMethod === 'DELIVERY_COURIER' || form.type === 'DEBIT_PERSONAL'

  const loadCards = useCallback(async () => {
    setLoading(true)
    setError('')
    setSuccess('')
    try {
      setCards(await fetchYourCards())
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
        if (mounted) setCards(data)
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
        number: form.number.replace(/\s/g, ''),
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
      setCards((current) => [card, ...current.filter((item) => item.number !== card.number)])
      setForm(initialForm)
      setDelivery(initialDelivery)
      setShowForm(false)
      setSuccess('Заявка на выпуск карты создана. Статус обновится после обработки заказа.')
    } catch (requestError) {
      setError(getApiErrorMessage(requestError, 'Не удалось выпустить карту.'))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div className="py-3">
      <div className="d-flex justify-content-between align-items-center gap-3 mb-3">
        <div>
          <h3 className="section-title mb-1">Мои карты</h3>
          <div className="muted small">Карты загружаются из card-service</div>
        </div>
        <div className="d-flex gap-2">
          <button className="btn btn-ghost" type="button" onClick={() => void loadCards()} disabled={loading}>
            <RefreshCw size={16} />
          </button>
          <button className="btn btn-sakura d-flex align-items-center gap-2" type="button" onClick={() => setShowForm((value) => !value)}>
            {showForm ? <X size={17} /> : <Plus size={17} />}
            {showForm ? 'Закрыть' : 'Выпустить карту'}
          </button>
        </div>
      </div>

      {error && <div className="alert alert-soft">{error}</div>}
      {success && <div className="alert alert-success-soft">{success}</div>}

      {showForm && (
        <div className="panel mb-3">
          <h4 className="h5 section-title mb-3">Новая карта</h4>
          <form onSubmit={(event) => void submit(event)}>
            <div className="row g-3">
              <div className="col-md-6">
                <label className="form-label" htmlFor="cardNumber">Номер карты</label>
                <input id="cardNumber" className="form-control" inputMode="numeric" pattern="[0-9 ]{19}" minLength={19} maxLength={19} placeholder="4276 1234 5678 9012" value={form.number} onChange={(event) => setForm({ ...form, number: formatCardNumber(event.target.value) })} required />
              </div>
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
                <label className="form-label" htmlFor="currency">Валюта</label>
                <select id="currency" className="form-select" value={form.currency} onChange={(event) => setForm({ ...form, currency: event.target.value })}>
                  <option value="RUB">RUB</option><option value="USD">USD</option><option value="EUR">EUR</option>
                </select>
              </div>
              <div className="col-md-3">
                <label className="form-label" htmlFor="activation">Активация</label>
                <input id="activation" type="date" className="form-control" value={form.dateActivation} onChange={(event) => setForm({ ...form, dateActivation: event.target.value })} required />
              </div>
              <div className="col-md-3">
                <label className="form-label" htmlFor="expiry">Срок действия</label>
                <input id="expiry" type="date" className="form-control" min={form.dateActivation} value={form.dateExpiry} onChange={(event) => setForm({ ...form, dateExpiry: event.target.value })} required />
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
                  <div className="col-12"><div className="form-section-label">Данные доставки персональной карты</div></div>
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
          </form>
        </div>
      )}

      {loading ? (
        <div className="panel muted">Загружаем карты…</div>
      ) : cards.length === 0 ? (
        <div className="panel empty-state"><CreditCardPlaceholder /><h4 className="h5 mt-3">Карт пока нет</h4><p className="muted mb-0">Выпустите первую цифровую или пластиковую карту.</p></div>
      ) : (
        <div className="row g-3">
          {cards.map((card) => <div className="col-md-6 col-xl-4" key={card.number}><BankCardView card={card} /><div className="panel mt-2"><div className="d-flex justify-content-between"><span className="muted">Статус</span><span className="badge-soft">{card.status}</span></div><div className="d-flex justify-content-between mt-2"><span className="muted">Активация</span><span>{card.dateActivation}</span></div></div></div>)}
        </div>
      )}
    </div>
  )
}

function CreditCardPlaceholder() {
  return <div className="brand-mark mx-auto">+</div>
}
