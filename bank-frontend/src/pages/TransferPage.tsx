import { ArrowRight, CheckCircle2, CreditCard, Landmark, Phone, RefreshCw, Send, ShieldCheck } from 'lucide-react'
import { useCallback, useEffect, useMemo, useRef, useState, type FormEvent, type ReactNode } from 'react'
import { createPortal } from 'react-dom'
import { Link } from 'react-router-dom'
import { fetchInvoice, type Invoice } from '../api/cardOperations'
import { fetchYourCards } from '../api/cards'
import { getApiErrorMessage } from '../api/client'
import { confirmPayment, createCardTransfer, createInvoiceTransfer, createPhoneTransfer } from '../api/payments'
import CustomSelect from '../components/CustomSelect'
import type { BankCard, PaymentResponse } from '../types/bank'

interface TransferAccount {
  card: BankCard
  invoice: Invoice
}

type TransferMode = 'OWN' | 'CARD' | 'PHONE'

const maskNumber = (value: string) => {
  const compact = value.replace(/\s/g, '')
  return compact.length > 4 ? `•••• ${compact.slice(-4)}` : compact
}

const shortId = (value: string) => value.length > 16
  ? `${value.slice(0, 8)}…${value.slice(-4)}`
  : value

const cardDigits = (value: string) => value.replace(/\D/g, '').slice(0, 19)

const formatCardNumber = (value: string) => cardDigits(value).replace(/(.{4})/g, '$1 ').trim()

const normalizePhone = (value: string) => {
  const trimmed = value.trim()
  const digits = trimmed.replace(/\D/g, '').slice(0, 15)
  return trimmed.startsWith('+') ? `+${digits}` : digits
}

const cardTypeLabel = (card: BankCard) => card.type === 'CREDIT'
  ? 'Кредитная карта'
  : card.type === 'DEBIT_PERSONAL' ? 'Именная карта' : 'Дебетовая карта'

const accountDisplayedAmount = (account: TransferAccount) => account.card.type === 'CREDIT'
  ? account.invoice.availableAmount ?? account.invoice.balance
  : account.invoice.balance

function transferCommission(account: TransferAccount | null, amount: number) {
  if (!account || account.card.type === 'CREDIT' || !Number.isFinite(amount) || amount <= 0) return 0

  const { freeLimit, spendingLimit } = account.invoice
  if (freeLimit === undefined || spendingLimit === undefined || amount <= freeLimit) return 0

  const taxableAmount = amount - freeLimit
  if (taxableAmount <= spendingLimit || spendingLimit <= 0) return 0

  const excessAmount = taxableAmount - spendingLimit
  const rawPercent = excessAmount / spendingLimit * 100
  const percent = Math.round(10 * (1 - Math.exp(-rawPercent / 10)) * 100) / 100
  const commissionRate = Math.min(percent / 100 * 0.5, 0.05)
  return Math.round(excessAmount * commissionRate * 100) / 100
}

export default function TransferPage() {
  const [accounts, setAccounts] = useState<TransferAccount[]>([])
  const [sourceInvoiceId, setSourceInvoiceId] = useState('')
  const [destinationInvoiceId, setDestinationInvoiceId] = useState('')
  const [destinationCardNumber, setDestinationCardNumber] = useState('')
  const [destinationPhone, setDestinationPhone] = useState('')
  const [transferMode, setTransferMode] = useState<TransferMode>('OWN')
  const [amount, setAmount] = useState('')
  const [loading, setLoading] = useState(true)
  const [pending, setPending] = useState(false)
  const [confirming, setConfirming] = useState(false)
  const [error, setError] = useState('')
  const [warning, setWarning] = useState('')
  const [payment, setPayment] = useState<PaymentResponse | null>(null)
  const [awaitingPayment, setAwaitingPayment] = useState<PaymentResponse | null>(null)
  const [lastRecipientLabel, setLastRecipientLabel] = useState('')

  const loadAccounts = useCallback(async () => {
    setLoading(true)
    setError('')
    setWarning('')
    try {
      const cards = await fetchYourCards()
      const results = await Promise.allSettled(cards.filter(card => card.invoiceId).map(async card => ({
        card,
        invoice: await fetchInvoice(card.invoiceId as string, card.type),
      })))
      const loadedAccounts = results
        .filter((result): result is PromiseFulfilledResult<TransferAccount> => result.status === 'fulfilled')
        .map(result => result.value)
      setAccounts(loadedAccounts)
      setSourceInvoiceId(current => loadedAccounts.some(account => account.invoice.id === current)
        ? current
        : loadedAccounts.find(account => account.invoice.status === 'ACTIVE')?.invoice.id ?? '')
      if (results.some(result => result.status === 'rejected')) {
        setWarning('Некоторые счета не удалось загрузить. Они временно недоступны для перевода.')
      }
    } catch (requestError) {
      setAccounts([])
      setError(getApiErrorMessage(requestError, 'Не удалось загрузить счета для перевода.'))
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    const loadTimer = window.setTimeout(() => void loadAccounts(), 0)
    return () => window.clearTimeout(loadTimer)
  }, [loadAccounts])

  const source = useMemo(
    () => accounts.find(account => account.invoice.id === sourceInvoiceId) ?? null,
    [accounts, sourceInvoiceId],
  )
  const ownDestinations = accounts.filter(account => account.invoice.id !== sourceInvoiceId && account.invoice.status === 'ACTIVE')
  const ownDestination = ownDestinations.find(account => account.invoice.id === destinationInvoiceId) ?? null
  const normalizedCardNumber = cardDigits(destinationCardNumber)
  const normalizedPhone = normalizePhone(destinationPhone)
  const recipientLabel = transferMode === 'OWN'
    ? ownDestination
      ? `${cardTypeLabel(ownDestination.card)} ${maskNumber(ownDestination.card.number)}`
      : ''
    : transferMode === 'CARD'
      ? normalizedCardNumber ? `Карта ${maskNumber(normalizedCardNumber)}` : ''
      : normalizedPhone ? `Телефон ${normalizedPhone}` : ''
  const numericAmount = Number(amount.replace(',', '.'))
  const commission = transferCommission(source, numericAmount)
  const totalDebit = (Number.isFinite(numericAmount) && numericAmount > 0 ? numericAmount : 0) + commission
  const availableAmount = source?.invoice.availableAmount ?? source?.invoice.balance ?? 0
  const hasEnteredAmount = /^\d+(?:[.,]\d{1,2})?$/.test(amount) && numericAmount > 0
  const hasEnoughMoney = hasEnteredAmount && totalDebit <= availableAmount
  const shortage = hasEnteredAmount ? Math.max(0, totalDebit - availableAmount) : 0
  const money = (value: number, currency = source?.invoice.currency ?? 'RUB') => new Intl.NumberFormat('ru-RU', {
    style: 'currency', currency,
  }).format(value)
  const fundsAmountText = !source
    ? '—'
    : hasEnteredAmount && !hasEnoughMoney
      ? `Не хватает ${money(shortage)}`
      : money(availableAmount)

  const validate = () => {
    if (!source) return 'Выберите счёт списания.'
    if (source.invoice.status !== 'ACTIVE') return 'Переводы доступны только с активного счёта.'
    if (transferMode === 'OWN') {
      if (!ownDestination) return 'Выберите собственный счёт зачисления.'
      if (ownDestination.invoice.currency !== source.invoice.currency) {
        return 'Для перевода валюты счетов должны совпадать.'
      }
    }
    if (transferMode === 'CARD') {
      if (!/^[0-9]{12,19}$/.test(normalizedCardNumber)) {
        return 'Введите номер карты получателя: от 12 до 19 цифр.'
      }
      if (normalizedCardNumber === cardDigits(source.card.number)) {
        return 'Нельзя перевести деньги на ту же карту.'
      }
    }
    if (transferMode === 'PHONE' && !/^\+?[0-9]{10,15}$/.test(normalizedPhone)) {
      return 'Введите номер телефона получателя: от 10 до 15 цифр.'
    }
    if (!/^\d+(?:[.,]\d{1,2})?$/.test(amount) || !Number.isFinite(numericAmount) || numericAmount <= 0) {
      return 'Введите положительную сумму с точностью не более двух знаков.'
    }
    if (totalDebit > availableAmount) {
      return 'На счёте недостаточно средств.'
    }
    return ''
  }

  const openConfirmation = (event: FormEvent) => {
    event.preventDefault()
    setPayment(null)
    const validationError = validate()
    setError(validationError)
    if (!validationError) setConfirming(true)
  }

  const submit = async () => {
    if (!source || pending) return
    const validationError = validate()
    if (validationError) {
      setConfirming(false)
      setError(validationError)
      return
    }
    setPending(true)
    setError('')
    try {
      const transferBase = {
        sourceInvoiceId: source.invoice.id,
        amount: numericAmount,
        currency: source.invoice.currency,
      }
      const result = transferMode === 'OWN'
        ? await createInvoiceTransfer({ ...transferBase, destinationInvoiceId: ownDestination?.invoice.id ?? '' })
        : transferMode === 'CARD'
          ? await createCardTransfer({ ...transferBase, destinationCardNumber: normalizedCardNumber })
          : await createPhoneTransfer({ ...transferBase, destinationPhone: normalizedPhone })
      setLastRecipientLabel(recipientLabel)
      if (result.confirmationRequired) {
        setAwaitingPayment(result)
        setPayment(null)
      } else {
        setPayment(result)
      }
      setConfirming(false)
      if (!result.confirmationRequired) {
        setAmount('')
        if (transferMode === 'CARD') setDestinationCardNumber('')
        if (transferMode === 'PHONE') setDestinationPhone('')
        await loadAccounts()
      }
    } catch (requestError) {
      setError(getApiErrorMessage(requestError, 'Не удалось создать перевод.'))
      setConfirming(false)
    } finally {
      setPending(false)
    }
  }

  const confirmAwaitingPayment = async () => {
    if (!awaitingPayment?.confirmationToken || pending) return
    setPending(true); setError('')
    try {
      const confirmed = await confirmPayment(awaitingPayment.id, awaitingPayment.confirmationToken)
      setPayment(confirmed)
      setAwaitingPayment(null)
      setAmount('')
      if (transferMode === 'CARD') setDestinationCardNumber('')
      if (transferMode === 'PHONE') setDestinationPhone('')
      await loadAccounts()
    } catch (requestError) { setError(getApiErrorMessage(requestError, 'Не удалось подтвердить перевод.')) }
    finally { setPending(false) }
  }

  return <div className="py-2 transfer-page">
    <div className="transfer-page-heading d-flex flex-wrap justify-content-between align-items-center gap-3 mb-3">
      <div><h3 className="section-title mb-1">Перевод денег</h3><p className="muted mb-0">Между своими счетами, по номеру карты или телефона.</p></div>
      <button type="button" className="btn btn-ghost d-flex align-items-center gap-2" disabled={loading || pending} onClick={() => void loadAccounts()}><RefreshCw size={16} aria-hidden="true" /> Обновить счета</button>
    </div>
    {warning && <div className="alert alert-soft" role="status">{warning}</div>}
    {error && <div className="alert alert-soft" role="alert">{error}</div>}
    <section className="panel security-shortcut mb-3" aria-label="Безопасность переводов"><div><ShieldCheck size={22} aria-hidden="true" /><span><strong>Подтверждение переводов</strong><small>Порог и способ подтверждения настраиваются в разделе безопасности.</small></span></div><Link className="btn btn-ghost" to="/app/security">Настроить</Link></section>
    {awaitingPayment && <section className="panel mb-3" role="status"><h4 className="h6">Требуется подтверждение</h4><p>Перевод ещё не отправлен в обработку. Подтвердите операцию отдельным действием.</p><div className="d-flex gap-2"><button type="button" className="btn btn-sakura" disabled={pending} onClick={() => void confirmAwaitingPayment()}>{pending ? 'Подтверждаем…' : 'Подтвердить и отправить'}</button><button type="button" className="btn btn-ghost" disabled={pending} onClick={() => setAwaitingPayment(null)}>Отмена</button></div></section>}
    {payment && <div className="panel transfer-success mb-4" role="status"><CheckCircle2 size={30} aria-hidden="true" /><div><h4 className="h5 mb-1">Перевод принят в обработку</h4><p className="mb-1">{money(payment.amount, payment.currency)} отправлено: {lastRecipientLabel || `счёт ${shortId(payment.destinationInvoiceId)}`}.</p><span className="muted small">Номер платежа: {payment.id}</span>{source?.card.id && <div><Link className="bank-card-details-link mt-2" to={`/app/cards/${source.card.id}`}>Посмотреть историю операций</Link></div>}</div></div>}

    {loading ? <div className="panel" role="status">Загружаем доступные счета…</div> : !accounts.length ? <div className="panel empty-state"><Landmark size={36} aria-hidden="true" /><h4 className="h5 mt-3">Нет доступных счетов</h4><p className="muted">Для перевода нужна карта с созданным счётом.</p><Link className="btn btn-sakura" to="/app/cards">Перейти к картам</Link></div> : <div className="row g-3">
      <div className="col-lg-7"><form className="panel transfer-form" onSubmit={openConfirmation}><fieldset disabled={pending}>
        <TransferStep number="1" title="Счёт списания" description="Выберите карту, с которой нужно отправить деньги." />
        <CustomSelect id="sourceInvoice" ariaLabel="Счёт списания" value={sourceInvoiceId} options={[
          { value: '', label: 'Выберите счёт' },
          ...accounts.map(account => ({ value: account.invoice.id, label: `${cardTypeLabel(account.card)} ${maskNumber(account.card.number)} · ${account.card.type === 'CREDIT' ? 'доступно ' : ''}${money(accountDisplayedAmount(account), account.invoice.currency)}${account.card.type === 'CREDIT' && account.invoice.usedAmount !== undefined ? ` · использовано ${money(account.invoice.usedAmount, account.invoice.currency)}` : ''}${account.invoice.status !== 'ACTIVE' ? ' · недоступен' : ''}`, disabled: account.invoice.status !== 'ACTIVE' })),
        ]} onChange={(invoiceId) => { setSourceInvoiceId(invoiceId); if (transferMode === 'OWN') setDestinationInvoiceId('') }} required />

        <TransferStep number="2" title="Получатель" description="Выберите способ перевода и укажите получателя." className="mt-3" />
        <div className="transfer-mode" role="group" aria-label="Способ перевода">
          <button type="button" className={transferMode === 'OWN' ? 'is-selected' : ''} aria-pressed={transferMode === 'OWN'} onClick={() => { setTransferMode('OWN'); setDestinationCardNumber(''); setDestinationPhone(''); setError('') }}>Между счетами</button>
          <button type="button" className={transferMode === 'CARD' ? 'is-selected' : ''} aria-pressed={transferMode === 'CARD'} onClick={() => { setTransferMode('CARD'); setDestinationInvoiceId(''); setDestinationPhone(''); setError('') }}>По номеру карты</button>
          <button type="button" className={transferMode === 'PHONE' ? 'is-selected' : ''} aria-pressed={transferMode === 'PHONE'} onClick={() => { setTransferMode('PHONE'); setDestinationInvoiceId(''); setDestinationCardNumber(''); setError('') }}>По телефону</button>
        </div>
        {transferMode === 'OWN' && <div className="mt-2"><label className="form-label" htmlFor="ownDestinationInvoice">Собственный счёт зачисления</label><CustomSelect id="ownDestinationInvoice" value={destinationInvoiceId} options={[{ value: '', label: 'Выберите свой счёт' }, ...ownDestinations.map(account => ({ value: account.invoice.id, label: `${cardTypeLabel(account.card)} ${maskNumber(account.card.number)} · ${account.card.type === 'CREDIT' ? 'доступно ' : ''}${money(accountDisplayedAmount(account), account.invoice.currency)}${account.card.type === 'CREDIT' && account.invoice.usedAmount !== undefined ? ` · использовано ${money(account.invoice.usedAmount, account.invoice.currency)}` : ''}${source && account.invoice.currency !== source.invoice.currency ? ' · другая валюта' : ''}`, disabled: Boolean(source && account.invoice.currency !== source.invoice.currency) }))]} onChange={setDestinationInvoiceId} required />{!ownDestinations.length && <p className="muted small mt-2 mb-0">Других активных счетов пока нет.</p>}</div>}
        {transferMode === 'CARD' && <div className="mt-2"><label className="form-label" htmlFor="destinationCardNumber">Номер карты получателя</label><input id="destinationCardNumber" className="form-control" value={destinationCardNumber} onChange={event => setDestinationCardNumber(formatCardNumber(event.target.value))} placeholder="0000 0000 0000 0000" inputMode="numeric" autoComplete="cc-number" maxLength={23} required /><p className="muted small mt-2 mb-0">Введите от 12 до 19 цифр без имени владельца карты.</p></div>}
        {transferMode === 'PHONE' && <div className="mt-2"><label className="form-label" htmlFor="destinationPhone">Телефон получателя</label><input id="destinationPhone" className="form-control" value={destinationPhone} onChange={event => setDestinationPhone(normalizePhone(event.target.value))} placeholder="+79991234567" type="tel" inputMode="tel" autoComplete="tel" maxLength={16} required /><p className="muted small mt-2 mb-0">Перевод поступит на основной счёт получателя в валюте списания.</p></div>}

        <TransferStep number="3" title="Сумма перевода" description="Комиссия и доступность средств рассчитываются сразу." className="mt-3" />
        <div className="transfer-amount-row">
          <div>
            <div className="input-group transfer-amount-input"><input id="paymentAmount" aria-label="Сумма перевода" inputMode="decimal" className="form-control" value={amount} onChange={event => setAmount(event.target.value.replace(/[^0-9.,]/g, ''))} placeholder="0,00" aria-describedby="transferCommission transferFundsStatus" required /><span className="input-group-text">{source?.invoice.currency ?? 'RUB'}</span></div>
            <div id="transferCommission" className="transfer-commission" aria-live="polite"><span>Комиссия</span><strong>{money(commission)}</strong></div>
          </div>
          <div id="transferFundsStatus" className={`transfer-funds-status ${hasEnoughMoney ? 'is-enough' : hasEnteredAmount ? 'is-short' : ''}`} role="status" aria-live="polite">
            <span>{!source ? 'Счёт не выбран' : !hasEnteredAmount ? 'Доступно для перевода' : hasEnoughMoney ? 'Средств достаточно' : 'Недостаточно средств'}</span>
            <strong key={fundsAmountText} className="transfer-amount-reveal">{fundsAmountText}</strong>
          </div>
        </div>
        <button className="btn btn-sakura mt-3 d-inline-flex align-items-center gap-2" type="submit" disabled={pending || !source}><Send size={17} aria-hidden="true" /> Продолжить</button>
      </fieldset></form></div>

      <div className="col-lg-5"><aside className="panel transfer-preview" aria-label="Детали перевода"><h4 className="h5 mb-3">Детали перевода</h4><TransferPoint icon={<CreditCard size={19} />} title="Со счёта" value={source ? `${cardTypeLabel(source.card)} ${maskNumber(source.card.number)}` : 'Не выбран'} detail={source ? `${source.card.type === 'CREDIT' ? 'Доступно ' : ''}${money(accountDisplayedAmount(source), source.invoice.currency)}${source.card.type === 'CREDIT' && source.invoice.usedAmount !== undefined ? ` · использовано ${money(source.invoice.usedAmount, source.invoice.currency)}` : ''}` : undefined} /><div className="transfer-preview-arrow"><ArrowRight size={20} aria-hidden="true" /></div><TransferPoint icon={transferMode === 'PHONE' ? <Phone size={19} /> : transferMode === 'CARD' ? <CreditCard size={19} /> : <Landmark size={19} />} title={transferMode === 'OWN' ? 'На свой счёт' : transferMode === 'CARD' ? 'На карту' : 'По телефону'} value={recipientLabel || 'Не указан'} detail={transferMode === 'OWN' && ownDestination ? maskNumber(ownDestination.invoice.invoiceNumber) : undefined} /><div className="transfer-preview-total"><span>К списанию</span><strong>{numericAmount > 0 ? money(totalDebit) : '—'}</strong></div></aside></div>
    </div>}

    {confirming && source && <TransferConfirmation source={source} recipient={recipientLabel} amount={numericAmount} commission={commission} pending={pending} onConfirm={() => void submit()} onCancel={() => setConfirming(false)} />}
  </div>
}

function TransferStep({ number, title, description, className = '' }: { number: string; title: string; description: string; className?: string }) {
  return <div className={`transfer-step ${className}`}><span className="transfer-step-number">{number}</span><div><span className="form-label d-block mb-1">{title}</span><p className="muted small mb-2">{description}</p></div></div>
}

function TransferPoint({ icon, title, value, detail }: { icon: ReactNode; title: string; value: string; detail?: string }) {
  return <div className="transfer-point"><span className="transfer-point-icon" aria-hidden="true">{icon}</span><div><span className="muted small">{title}</span><strong>{value}</strong>{detail && <small className="muted">{detail}</small>}</div></div>
}

function TransferConfirmation({ source, recipient, amount, commission, pending, onConfirm, onCancel }: { source: TransferAccount; recipient: string; amount: number; commission: number; pending: boolean; onConfirm: () => void; onCancel: () => void }) {
  const cancelRef = useRef<HTMLButtonElement | null>(null)
  const formattedAmount = new Intl.NumberFormat('ru-RU', { style: 'currency', currency: source.invoice.currency }).format(amount)
  const formattedCommission = new Intl.NumberFormat('ru-RU', { style: 'currency', currency: source.invoice.currency }).format(commission)
  useEffect(() => {
    cancelRef.current?.focus()
    const previousOverflow = document.body.style.overflow
    document.body.style.overflow = 'hidden'
    const onKeyDown = (event: KeyboardEvent) => { if (event.key === 'Escape' && !pending) onCancel() }
    document.addEventListener('keydown', onKeyDown)
    return () => {
      document.body.style.overflow = previousOverflow
      document.removeEventListener('keydown', onKeyDown)
    }
  }, [onCancel, pending])
  return createPortal(<div className="confirmation-modal-backdrop" onMouseDown={event => { if (event.target === event.currentTarget && !pending) onCancel() }}><div className="confirmation-modal" role="dialog" aria-modal="true" aria-labelledby="transfer-confirmation-title"><div className="confirmation-modal-header"><h3 id="transfer-confirmation-title">Подтверждение перевода</h3><button className="confirmation-modal-close" type="button" aria-label="Закрыть" disabled={pending} onClick={onCancel}>×</button></div><p className="confirmation-modal-message">Перевести <strong>{formattedAmount}</strong> со счёта {maskNumber(source.invoice.invoiceNumber)} получателю «{recipient}»?</p><p className="confirmation-modal-note">Комиссия: {formattedCommission}. Проверьте данные получателя. После отправки платёж будет передан в обработку.</p><div className="confirmation-modal-actions"><button className="btn btn-sakura" type="button" disabled={pending} onClick={onConfirm}>{pending ? 'Отправляем…' : 'Подтвердить перевод'}</button><button ref={cancelRef} className="btn btn-ghost" type="button" disabled={pending} onClick={onCancel}>Отмена</button></div></div></div>, document.body)
}
