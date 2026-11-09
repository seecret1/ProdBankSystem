import { CreditCard, Eye, EyeOff, KeyRound, LockKeyhole, ShieldCheck } from 'lucide-react'
import { useEffect, useMemo, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { fetchCardSecurity, fetchYourCards, removeCardPin, setCardPin, updateCardSecurity } from '../api/cards'
import { getApiErrorMessage } from '../api/client'
import { fetchPaymentSecuritySettings, updatePaymentSecuritySettings } from '../api/payments'
import CustomSelect from '../components/CustomSelect'
import type { BankCard, CardSecuritySettings, PaymentSecuritySettings } from '../types/bank'

const initialPaymentSettings: PaymentSecuritySettings = {
  transferConfirmationEnabled: false,
  confirmationThreshold: null,
}

const cardLabel = (card: BankCard) => {
  const type = card.type === 'CREDIT' ? 'Кредитная' : card.type === 'DEBIT_PERSONAL' ? 'Именная' : 'Дебетовая'
  return `${type} •••• ${card.number.replace(/\s/g, '').slice(-4)}`
}

const formatLockedUntil = (value?: string | null) => value
  ? new Date(value).toLocaleString('ru-RU')
  : null

export default function SecurityPage() {
  const [searchParams, setSearchParams] = useSearchParams()
  const [cards, setCards] = useState<BankCard[]>([])
  const [selectedCardId, setSelectedCardId] = useState('')
  const [cardSecurity, setCardSecurity] = useState<CardSecuritySettings | null>(null)
  const [paymentSettings, setPaymentSettings] = useState<PaymentSecuritySettings>(initialPaymentSettings)
  const [pin, setPin] = useState('')
  const [showPin, setShowPin] = useState(false)
  const [loading, setLoading] = useState(true)
  const [cardLoading, setCardLoading] = useState(false)
  const [cardBusy, setCardBusy] = useState(false)
  const [paymentBusy, setPaymentBusy] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [initialCardId] = useState(() => searchParams.get('card'))

  const selectableCards = useMemo(
    () => cards.filter(card => card.id && (card.status === 'ACTIVE' || card.status === 'EXTENDED')),
    [cards],
  )
  const selectedCard = selectableCards.find(card => card.id === selectedCardId) ?? null

  useEffect(() => {
    let active = true
    void Promise.allSettled([fetchYourCards(), fetchPaymentSecuritySettings()])
      .then(([cardsResult, paymentResult]) => {
        if (!active) return
        if (cardsResult.status === 'fulfilled') {
          const availableCards = cardsResult.value.filter(card => card.id && (card.status === 'ACTIVE' || card.status === 'EXTENDED'))
          setCards(cardsResult.value)
          const nextCardId = availableCards.some(card => card.id === initialCardId)
            ? initialCardId ?? ''
            : availableCards[0]?.id ?? ''
          setSelectedCardId(nextCardId)
        } else {
          setError(getApiErrorMessage(cardsResult.reason, 'Не удалось загрузить карты.'))
        }
        if (paymentResult.status === 'fulfilled') {
          setPaymentSettings(paymentResult.value)
        } else {
          setError(current => current || getApiErrorMessage(paymentResult.reason, 'Не удалось загрузить настройки переводов.'))
        }
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [initialCardId])

  useEffect(() => {
    if (!selectedCardId) return
    let active = true
    // Loading a different card intentionally resets the previous card's security form.
    // oxlint-disable-next-line react/set-state-in-effect
    setCardLoading(true)
    setCardSecurity(null)
    setPin('')
    void fetchCardSecurity(selectedCardId)
      .then(settings => { if (active) setCardSecurity(settings) })
      .catch(reason => { if (active) setError(getApiErrorMessage(reason, 'Не удалось загрузить настройки карты.')) })
      .finally(() => { if (active) setCardLoading(false) })
    return () => { active = false }
  }, [selectedCardId])

  const selectCard = (cardId: string) => {
    setSelectedCardId(cardId)
    setError('')
    setNotice('')
    setSearchParams(cardId ? { card: cardId } : {}, { replace: true })
  }

  const savePin = async () => {
    if (!selectedCardId || !/^\d{4}$/.test(pin)) {
      setError('PIN должен состоять ровно из четырёх цифр.')
      return
    }
    setCardBusy(true); setError(''); setNotice('')
    try {
      setCardSecurity(await setCardPin(selectedCardId, pin))
      setPin('')
      setNotice('PIN карты сохранён.')
    } catch (reason) {
      setError(getApiErrorMessage(reason, 'Не удалось сохранить PIN.'))
    } finally {
      setCardBusy(false)
    }
  }

  const deletePin = async () => {
    if (!selectedCardId) return
    setCardBusy(true); setError(''); setNotice('')
    try {
      setCardSecurity(await removeCardPin(selectedCardId))
      setPin('')
      setNotice('PIN карты отключён.')
    } catch (reason) {
      setError(getApiErrorMessage(reason, 'Не удалось отключить PIN.'))
    } finally {
      setCardBusy(false)
    }
  }

  const saveCardSettings = async () => {
    if (!selectedCardId || !cardSecurity) return
    setCardBusy(true); setError(''); setNotice('')
    try {
      setCardSecurity(await updateCardSecurity(selectedCardId, {
        requirePinForPayment: cardSecurity.requirePinForPayment,
      }))
      setNotice('Настройки карты сохранены.')
    } catch (reason) {
      setError(getApiErrorMessage(reason, 'Не удалось сохранить настройки карты.'))
    } finally {
      setCardBusy(false)
    }
  }

  const savePaymentSettings = async () => {
    const threshold = paymentSettings.confirmationThreshold
    if (threshold !== null && threshold !== undefined && threshold <= 0) {
      setError('Порог подтверждения должен быть больше нуля.')
      return
    }
    setPaymentBusy(true); setError(''); setNotice('')
    try {
      setPaymentSettings(await updatePaymentSecuritySettings(paymentSettings))
      setNotice('Настройки подтверждения переводов сохранены.')
    } catch (reason) {
      setError(getApiErrorMessage(reason, 'Не удалось сохранить настройки переводов.'))
    } finally {
      setPaymentBusy(false)
    }
  }

  return <div className="py-3 security-page">
    <div className="security-heading mb-4">
      <div className="security-heading-icon"><ShieldCheck size={26} aria-hidden="true" /></div>
      <div><h3 className="section-title mb-1">Безопасность</h3><p className="muted mb-0">Управляйте подтверждением переводов и защитой операций по картам.</p></div>
    </div>

    {error && <div className="alert alert-soft" role="alert">{error}</div>}
    {notice && <div className="alert alert-success-soft" role="status">{notice}</div>}

    {loading ? <div className="panel" role="status">Загружаем настройки безопасности…</div> : <div className="security-grid">
      <section className="panel security-panel" aria-labelledby="transfer-security-title">
        <div className="security-panel-heading">
          <span className="security-panel-icon"><LockKeyhole size={21} aria-hidden="true" /></span>
          <div><h4 id="transfer-security-title" className="h5 mb-1">Подтверждение переводов</h4><p className="muted small mb-0">Дополнительная проверка перед отправкой денег.</p></div>
        </div>
        <label className="security-option">
          <span><strong>Запрашивать подтверждение</strong><small>Перевод будет создан в статусе ожидания подтверждения.</small></span>
          <input type="checkbox" checked={paymentSettings.transferConfirmationEnabled} disabled={paymentBusy} onChange={event => setPaymentSettings(current => ({ ...current, transferConfirmationEnabled: event.target.checked, confirmationThreshold: event.target.checked ? current.confirmationThreshold : null }))} />
        </label>
        <div className="security-field">
          <label className="form-label" htmlFor="security-transfer-threshold">Сумма, начиная с которой нужно подтверждение</label>
          <div className="input-group"><input id="security-transfer-threshold" className="form-control" type="number" min="0.01" step="0.01" disabled={!paymentSettings.transferConfirmationEnabled || paymentBusy} value={paymentSettings.confirmationThreshold ?? ''} onChange={event => setPaymentSettings(current => ({ ...current, confirmationThreshold: event.target.value ? Number(event.target.value) : null }))} placeholder="Для любого перевода" /><span className="input-group-text">RUB</span></div>
          <small className="muted">Оставьте поле пустым, чтобы подтверждать каждый перевод.</small>
        </div>
        <button type="button" className="btn btn-sakura" disabled={paymentBusy} onClick={() => void savePaymentSettings()}>{paymentBusy ? 'Сохраняем…' : 'Сохранить настройки переводов'}</button>
      </section>

      <section className="panel security-panel" aria-labelledby="card-security-title">
        <div className="security-panel-heading">
          <span className="security-panel-icon"><CreditCard size={21} aria-hidden="true" /></span>
          <div><h4 id="card-security-title" className="h5 mb-1">Защита карты</h4><p className="muted small mb-0">PIN и подтверждение физических операций.</p></div>
        </div>
        {!selectableCards.length ? <div className="security-empty"><CreditCard size={30} aria-hidden="true" /><p className="mb-0">Нет активных карт, для которых можно настроить PIN.</p></div> : <>
          <div className="security-field"><label className="form-label" htmlFor="security-card">Карта</label><CustomSelect id="security-card" value={selectedCardId} options={selectableCards.map(card => ({ value: card.id as string, label: cardLabel(card) }))} onChange={selectCard} /></div>
          {selectedCard && <div className="security-card-summary"><span>{cardLabel(selectedCard)}</span><strong>{cardLoading ? 'Проверяем настройки…' : cardSecurity?.pinConfigured ? 'PIN настроен' : 'PIN не настроен'}</strong></div>}
          {cardLoading ? <p className="muted" role="status">Загружаем настройки карты…</p> : cardSecurity && <>
            {cardSecurity.locked && <div className="alert alert-soft" role="status">PIN временно заблокирован{formatLockedUntil(cardSecurity.lockedUntil) ? ` до ${formatLockedUntil(cardSecurity.lockedUntil)}` : ''}.</div>}
            <div className="security-field"><label className="form-label" htmlFor="security-card-pin">{cardSecurity.pinConfigured ? 'Новый PIN' : 'Установить PIN'}</label><div className="security-pin-row"><div className="security-pin-input"><input id="security-card-pin" className="form-control" type={showPin ? 'text' : 'password'} inputMode="numeric" maxLength={4} pattern="[0-9]{4}" autoComplete="new-password" value={pin} disabled={cardBusy} onChange={event => setPin(event.target.value.replace(/\D/g, '').slice(0, 4))} placeholder="••••" /><button type="button" aria-label={showPin ? 'Скрыть PIN' : 'Показать PIN'} aria-pressed={showPin} onClick={() => setShowPin(value => !value)}>{showPin ? <EyeOff size={18} /> : <Eye size={18} />}</button></div><button type="button" className="btn btn-sakura" disabled={cardBusy || pin.length !== 4} onClick={() => void savePin()}><KeyRound size={16} /> {cardSecurity.pinConfigured ? 'Изменить' : 'Установить'}</button></div></div>
            <div className="security-options-list">
              <label className="security-option is-fixed"><span><strong>Снятие наличных</strong><small>PIN обязателен для этой операции.</small></span><input type="checkbox" checked={cardSecurity.requirePinForWithdrawal} readOnly disabled /></label>
              <label className="security-option is-fixed"><span><strong>Внесение наличных</strong><small>PIN обязателен для этой операции.</small></span><input type="checkbox" checked={cardSecurity.requirePinForDeposit} readOnly disabled /></label>
              <label className="security-option"><span><strong>Оплата картой</strong><small>Запрашивать PIN перед оплатой.</small></span><input type="checkbox" checked={cardSecurity.requirePinForPayment} disabled={!cardSecurity.pinConfigured || cardBusy} onChange={event => setCardSecurity(current => current ? { ...current, requirePinForPayment: event.target.checked } : current)} /></label>
            </div>
            <div className="security-actions"><button type="button" className="btn btn-sakura" disabled={!cardSecurity.pinConfigured || cardBusy} onClick={() => void saveCardSettings()}>{cardBusy ? 'Сохраняем…' : 'Сохранить настройки карты'}</button>{cardSecurity.pinConfigured && <button type="button" className="btn btn-ghost" disabled={cardBusy} onClick={() => void deletePin()}>Отключить PIN</button>}</div>
          </>}
        </>}
      </section>
    </div>}
  </div>
}
