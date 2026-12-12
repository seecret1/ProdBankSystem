import { CheckCircle2, Plus, RefreshCw, X } from 'lucide-react'
import { useCallback, useEffect, useState, type FormEvent } from 'react'
import { createCard, fetchYourCards } from '../api/cards'
import { getApiErrorMessage } from '../api/client'
import { fetchOfficesByCity } from '../api/offices'
import BankCardView from '../components/BankCardView'
import CustomSelect from '../components/CustomSelect'
import DateTimePicker from '../components/DateTimePicker'

import type { AddressRequest, BankCard, CardCreateRequest, OfficeOption } from '../types/bank'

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
  const [cityQuery, setCityQuery] = useState('')
  const [addressQuery, setAddressQuery] = useState('')
  const [offices, setOffices] = useState<OfficeOption[]>([])
  const [selectedOffice, setSelectedOffice] = useState<OfficeOption | null>(null)
  const [officePage, setOfficePage] = useState(0)
  const [officeTotalPages, setOfficeTotalPages] = useState(0)
  const [officesLoading, setOfficesLoading] = useState(false)
  const [officeError, setOfficeError] = useState('')
  const [filter, setFilter] = useState('ALL')
  const visibleCards = cards.filter((card) => filter === 'ALL' || card.status === filter || (filter === 'ACTIVE' && card.status === 'EXTENDED'))
  const requiresReceivingDetails = form.receivingMethod === 'DELIVERY_COURIER'
    || form.receivingMethod === 'OFFICE'
  const normalizedAddressQuery = addressQuery.trim().toLocaleLowerCase('ru-RU')
  const displayedOffices = normalizedAddressQuery
    ? [...offices].sort((left, right) => {
        const leftMatches = left.address.address.toLocaleLowerCase('ru-RU').includes(normalizedAddressQuery)
        const rightMatches = right.address.address.toLocaleLowerCase('ru-RU').includes(normalizedAddressQuery)
        return Number(rightMatches) - Number(leftMatches)
      })
    : offices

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

  useEffect(() => {
    if (form.receivingMethod !== 'OFFICE' || cityQuery.trim().length < 2 || selectedOffice) {
      return
    }

    const controller = new AbortController()
    const timer = window.setTimeout(() => {
      setOfficesLoading(true)
      setOfficeError('')
      void fetchOfficesByCity(cityQuery.trim(), officePage, controller.signal)
        .then((page) => {
          setOffices(page.data ?? [])
          setOfficeTotalPages(page.totalPages)
        })
        .catch((requestError: unknown) => {
          if (!controller.signal.aborted) {
            setOfficeError(getApiErrorMessage(requestError, 'Не удалось загрузить офисы.'))
          }
        })
        .finally(() => {
          if (!controller.signal.aborted) setOfficesLoading(false)
        })
    }, 350)

    return () => {
      window.clearTimeout(timer)
      controller.abort()
    }
  }, [cityQuery, form.receivingMethod, officePage, selectedOffice])

  const selectOffice = (office: OfficeOption) => {
    const countryCode = office.address.countryCode?.trim().toUpperCase() || 'RUS'
    setSelectedOffice(office)
    setOfficesLoading(false)
    setOfficeError('')
    setCityQuery(office.address.city)
    setAddressQuery(office.address.address)
    setDelivery((current) => ({
      ...current,
      address: office.address.address,
      zipCode: office.address.zipCode,
      city: office.address.city,
      countryCode,
    }))
    setError('')
  }

  const changeSelectedOffice = () => {
    setSelectedOffice(null)
    setDelivery((current) => ({
      ...current,
      address: '',
      zipCode: '',
      city: '',
      countryCode: 'RUS',
    }))
  }

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    if (form.receivingMethod === 'OFFICE' && !selectedOffice) {
      setError('Выберите офис для получения карты.')
      return
    }
    setSubmitting(true)
    setError('')
    setSuccess('')
    try {
      const card = await createCard({
        ...form,
        cardDeliveryRequest: requiresReceivingDetails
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
      setCityQuery('')
      setAddressQuery('')
      setSelectedOffice(null)
      setOffices([])
      setOfficePage(0)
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
                <CustomSelect id="cardType" value={form.type} options={[
                  { value: 'DEBIT', label: 'Дебетовая' },
                  { value: 'DEBIT_PERSONAL', label: 'Именная дебетовая' },
                  { value: 'CREDIT', label: 'Кредитная' },
                ]} onChange={(type) => {
                  setForm({
                    ...form,
                    type,
                    balance: type === 'CREDIT' ? 0 : form.balance,
                    receivingMethod: type === 'DEBIT_PERSONAL' && form.receivingMethod === 'DIGITAL' ? 'OFFICE' : form.receivingMethod,
                  })
                }} />
              </div>
              <div className="col-md-3">
                <label className="form-label" htmlFor="paymentSystem">Платёжная система</label>
                <CustomSelect id="paymentSystem" value={form.paymentSystem} options={[{ value: 'MIR', label: 'МИР' }]} onChange={(paymentSystem) => setForm({ ...form, paymentSystem })} />
              </div>
              <div className="col-md-3">
                <label className="form-label" htmlFor="currency">Валюта</label>
                <CustomSelect id="currency" value={form.currency} options={[{ value: 'RUB', label: 'RUB' }, { value: 'USD', label: 'USD' }, { value: 'EUR', label: 'EUR' }]} onChange={(currency) => setForm({ ...form, currency })} />
              </div>
              {form.type !== 'CREDIT' && <div className="col-md-3">
                <label className="form-label" htmlFor="balance">Начальный баланс</label>
                <input id="balance" type="number" min="0" step="0.01" className="form-control" value={form.balance} onFocus={(event) => { if (form.balance === 0) event.currentTarget.select() }} onChange={(event) => {
                  const normalized = event.target.value.replace(/^0+(?=\d)/, '')
                  setForm({ ...form, balance: normalized === '' ? 0 : Number(normalized) })
                }} required />
              </div>}
              <div className="col-md-3">
                <label className="form-label" htmlFor="receiving">Получение</label>
                <CustomSelect id="receiving" value={form.receivingMethod} options={[
                  { value: 'DIGITAL', label: 'Цифровая карта', disabled: form.type === 'DEBIT_PERSONAL' },
                  { value: 'OFFICE', label: 'В офисе' },
                  { value: 'DELIVERY_COURIER', label: 'Курьером' },
                ]} onChange={(receivingMethod) => {
                  setForm({ ...form, receivingMethod })
                  setCityQuery('')
                  setAddressQuery('')
                  setSelectedOffice(null)
                  setOffices([])
                  setOfficePage(0)
                  setOfficeTotalPages(0)
                  setOfficesLoading(false)
                  setOfficeError('')
                }} />
              </div>
              {requiresReceivingDetails && (
                <>
                  <div className="col-12">
                    <div className="form-section-label">
                      {form.receivingMethod === 'OFFICE' ? 'Данные офиса' : 'Данные доставки карты'}
                    </div>
                    <p className="muted small mb-0">
                      {form.receivingMethod === 'OFFICE'
                        ? 'Сначала найдите город, затем выберите доступный офис.'
                        : 'Если свободного курьера нет, заявка будет отклонена. Статус выпуска можно проверить в списке карт.'}
                    </p>
                  </div>
                  {form.receivingMethod === 'OFFICE' ? (
                    <>
                      <div className="col-md-6">
                        <label className="form-label" htmlFor="officeCity">Город</label>
                        <input id="officeCity" className="form-control" autoComplete="off" value={cityQuery} placeholder="Начните вводить название города" onChange={(event) => {
                          setCityQuery(event.target.value)
                          setAddressQuery('')
                          if (selectedOffice) changeSelectedOffice()
                          setOfficePage(0)
                          setOffices([])
                          setOfficeTotalPages(0)
                          setOfficesLoading(event.target.value.trim().length >= 2)
                          setOfficeError('')
                        }} required />
                      </div>
                      <div className="col-md-6">
                        <label className="form-label" htmlFor="officeAddressSearch">Адрес на текущей странице</label>
                        <input id="officeAddressSearch" className="form-control" value={addressQuery} placeholder="Например, Тверская" onChange={(event) => {
                          setAddressQuery(event.target.value)
                          if (selectedOffice) changeSelectedOffice()
                        }} disabled={offices.length === 0} />
                      </div>
                      <div className="col-12">
                        {officeError && <div className="alert alert-danger py-2 mb-2">{officeError}</div>}
                        {officesLoading ? (
                          <div className="muted small">Загружаем доступные офисы…</div>
                        ) : cityQuery.trim().length >= 2 && offices.length === 0 && !officeError ? (
                          <div className="muted small">В указанном городе активных офисов не найдено.</div>
                        ) : (
                          <div className="office-options" role="radiogroup" aria-label="Доступные офисы">
                            {displayedOffices.map((office) => (
                              <button key={office.id} type="button" role="radio" aria-checked={selectedOffice?.id === office.id} className={`office-option ${selectedOffice?.id === office.id ? 'is-selected' : ''}`} onClick={() => selectOffice(office)}>
                                <span className="office-option-heading"><strong>{office.name}</strong>{selectedOffice?.id === office.id && <CheckCircle2 size={19} aria-label="Офис выбран" />}</span>
                                <span><HighlightedText text={office.address.address} query={addressQuery} /></span>
                                <small>{office.contactPhone}</small>
                              </button>
                            ))}
                          </div>
                        )}
                        {officeTotalPages > 1 && (
                          <div className="office-pagination mt-2">
                            <button type="button" className="btn btn-ghost btn-sm" disabled={officePage === 0 || officesLoading} onClick={() => { setOfficesLoading(true); setOfficeError(''); setOfficePage((page) => page - 1) }}>Назад</button>
                            <span className="muted small">Страница {officePage + 1} из {officeTotalPages}</span>
                            <button type="button" className="btn btn-ghost btn-sm" disabled={officePage + 1 >= officeTotalPages || officesLoading} onClick={() => { setOfficesLoading(true); setOfficeError(''); setOfficePage((page) => page + 1) }}>Далее</button>
                          </div>
                        )}
                        {selectedOffice && (
                          <div className="selected-office-details mt-3" role="status" aria-live="polite">
                            <div className="selected-office-heading">
                              <span><CheckCircle2 size={20} aria-hidden="true" /><strong>Офис выбран</strong></span>
                              <button type="button" className="btn btn-ghost btn-sm" onClick={() => { changeSelectedOffice(); setAddressQuery('') }}>Выбрать другой</button>
                            </div>
                            <div className="row g-2 mt-1">
                              <div className="col-md-6"><span>Название</span><strong>{selectedOffice.name}</strong></div>
                              <div className="col-md-6"><span>Адрес</span><strong>{delivery.address}</strong></div>
                              <div className="col-md-4"><span>Город</span><strong>{delivery.city}</strong></div>
                              <div className="col-md-4"><span>Индекс</span><strong>{delivery.zipCode}</strong></div>
                              <div className="col-md-4"><span>Код страны</span><strong>{delivery.countryCode}</strong></div>
                            </div>
                          </div>
                        )}
                      </div>
                    </>
                  ) : (
                    <>
                      <div className="col-md-6">
                        <label className="form-label" htmlFor="deliveryAddress">Адрес доставки</label>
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
                    </>
                  )}
                  <div className="col-md-8">
                    <label className="form-label" htmlFor="deliveryTime">Желаемое время получения</label>
                    <DateTimePicker id="deliveryTime" min={deliveryDateOffset(1)} value={delivery.plannedDeliveryTime} onChange={(plannedDeliveryTime) => setDelivery({ ...delivery, plannedDeliveryTime })} required />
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
          {visibleCards.map((card) => <div className="col-md-6 col-xl-4" key={card.number}><BankCardView card={card} /></div>)}
        </div>
      )}
    </div>
  )
}

function CreditCardPlaceholder() {
  return <div className="brand-mark mx-auto">+</div>
}

function HighlightedText({ text, query }: { text: string; query: string }) {
  const normalizedQuery = query.trim().toLocaleLowerCase('ru-RU')
  if (!normalizedQuery) return text

  const matchIndex = text.toLocaleLowerCase('ru-RU').indexOf(normalizedQuery)
  if (matchIndex < 0) return text

  const matchEnd = matchIndex + normalizedQuery.length
  return (
    <>
      {text.slice(0, matchIndex)}
      <mark className="office-address-match">{text.slice(matchIndex, matchEnd)}</mark>
      {text.slice(matchEnd)}
    </>
  )
}
