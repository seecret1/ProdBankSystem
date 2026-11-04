import { useEffect, useRef, useState } from 'react'
import { createPortal } from 'react-dom'
import { ArrowDownLeft, ArrowUpRight, Eye, EyeOff, History } from 'lucide-react'
import type { BankCard, CardSecuritySettings } from '../types/bank'
import { extendCard, fetchCardAction, fetchInvoice, fetchInvoiceHistory, restoreInvoice, restrictInvoice, type CardActionRequest, type Invoice, type InvoiceHistory } from '../api/cardOperations'
import { fetchCardSecurity, removeCardPin, setCardPin, updateCardSecurity } from '../api/cards'
import { getApiErrorMessage } from '../api/client'

const extensionWarning = 'Заявка рассматривается некоторое время. Рассматриваются только карты, срок действия которых истекает в течение ближайшего года.'
type ConfirmAction = 'extend' | 'block' | 'freeze' | 'unblock' | 'unfreeze'
type HistoryFilter = 'ALL' | 'INCOME' | 'EXPENSE'
const confirmationContent: Record<ConfirmAction, { title: string; message: string; confirmLabel: string }> = {
  extend: { title: 'Продление срока действия', message: extensionWarning, confirmLabel: 'Отправить заявку' },
  block: { title: 'Блокировка счёта', message: 'После блокировки операции по счёту будут недоступны. Подтвердите блокировку счёта.', confirmLabel: 'Заблокировать' },
  freeze: { title: 'Заморозка счёта', message: 'После заморозки операции по счёту будут временно приостановлены. Подтвердите заморозку счёта.', confirmLabel: 'Заморозить' },
  unblock: { title: 'Разблокировка счёта', message: 'После разблокировки операции по счёту снова станут доступны. Подтвердите разблокировку счёта.', confirmLabel: 'Разблокировать' },
  unfreeze: { title: 'Разморозка счёта', message: 'После разморозки операции по счёту снова станут доступны. Подтвердите разморозку счёта.', confirmLabel: 'Разморозить' },
}
const labels: Record<string, string> = { ACTIVE: 'Активен', BLOCKED: 'Заблокирован', FREEZE: 'Заморожен', UNBLOCK: 'Разблокировка', UNFREEZE: 'Разморозка', EXTENDING: 'Продление карты', SUCCESS: 'Выполнено', PENDING: 'На рассмотрении', REJECTED: 'Отклонено', ERROR: 'Ошибка', DEPOSIT: 'Пополнение', WITHDRAWAL: 'Снятие', TRANSFER: 'Перевод', PAYMENT: 'Оплата', REFUND: 'Возврат', CONVERSION: 'Конвертация', COMMISSION: 'Комиссия' }
const label = (value: string) => labels[value] ?? value
const date = (value: string) => new Date(value).toLocaleString('ru-RU')
const maskAccountNumber = (value: string) => {
  const compact = value.replace(/\s/g, '')
  if (compact.length <= 4) return compact
  const hidden = '•'.repeat(compact.length - 4).replace(/(.{4})/g, '$1 ').trim()
  return `${hidden} ${compact.slice(-4)}`
}

export default function CardOperations({ card, onCardChanged, onInvoiceChanged }: { card: BankCard; onCardChanged: () => void; onInvoiceChanged?: (invoice: Invoice) => void }) {
  const [invoice, setInvoice] = useState<Invoice | null>(null)
  const [accountLoading, setAccountLoading] = useState(Boolean(card.invoiceId))
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [busy, setBusy] = useState(false)
  const [confirm, setConfirm] = useState<ConfirmAction | null>(null)
  const [request, setRequest] = useState<CardActionRequest | null>(null)
  const [history, setHistory] = useState<InvoiceHistory | null>(null)
  const [showHistory, setShowHistory] = useState(false)
  const [historyLoading, setHistoryLoading] = useState(false)
  const [historyError, setHistoryError] = useState('')
  const [historyFilter, setHistoryFilter] = useState<HistoryFilter>('ALL')
  const [showInvoiceNumber, setShowInvoiceNumber] = useState(false)
  const [page, setPage] = useState(0)
  const [security, setSecurity] = useState<CardSecuritySettings | null>(null)
  const [pin, setPin] = useState('')
  const [securityBusy, setSecurityBusy] = useState(false)
  const key = useRef<string | null>(null)
  const today = new Date(); today.setHours(0, 0, 0, 0)
  const limit = new Date(today); limit.setFullYear(limit.getFullYear() + 1)
  const expiry = new Date(`${card.dateExpiry}T00:00:00`)
  const eligible = expiry >= today && expiry <= limit && Boolean(card.id && card.invoiceId) && !['PENDING', 'REJECTED'].includes(card.status)

  useEffect(() => {
    let active = true
    if (card.invoiceId) void fetchInvoice(card.invoiceId, card.type)
      .then(data => { if (active) { setInvoice(data); onInvoiceChanged?.(data) } })
      .catch(reason => { if (active) setError(getApiErrorMessage(reason, 'Не удалось загрузить счёт.')) })
      .finally(() => { if (active) setAccountLoading(false) })
    return () => { active = false }
  }, [card.invoiceId, card.type, onInvoiceChanged])

  useEffect(() => {
    if (!card.id) return
    let active = true
    void fetchCardSecurity(card.id)
      .then(value => { if (active) setSecurity(value) })
      .catch(reason => { if (active) setError(getApiErrorMessage(reason, 'Не удалось загрузить настройки PIN.')) })
    return () => { active = false }
  }, [card.id])

  const savePin = async () => {
    if (!card.id || !/^\d{4}$/.test(pin)) {
      setError('PIN должен состоять ровно из четырёх цифр.')
      return
    }
    setSecurityBusy(true); setError('')
    try {
      setSecurity(await setCardPin(card.id, pin))
      setPin('')
      setNotice('PIN карты установлен.')
    } catch (reason) { setError(getApiErrorMessage(reason, 'Не удалось установить PIN.')) }
    finally { setSecurityBusy(false) }
  }

  const deletePin = async () => {
    if (!card.id) return
    setSecurityBusy(true); setError('')
    try {
      setSecurity(await removeCardPin(card.id))
      setPin('')
      setNotice('PIN удалён. Снятие и внесение денег будут недоступны до установки нового PIN.')
    } catch (reason) { setError(getApiErrorMessage(reason, 'Не удалось отключить PIN.')) }
    finally { setSecurityBusy(false) }
  }

  const saveSecurity = async () => {
    if (!card.id || !security) return
    setSecurityBusy(true); setError('')
    try {
      setSecurity(await updateCardSecurity(card.id, security))
      setNotice('Настройки безопасности карты сохранены.')
    } catch (reason) { setError(getApiErrorMessage(reason, 'Не удалось сохранить настройки PIN.')) }
    finally { setSecurityBusy(false) }
  }

  const loadHistory = async (nextPage = 0) => {
    if (!card.invoiceId) return
    setShowHistory(true); setHistoryLoading(true); setHistoryError('')
    try {
      const result = await fetchInvoiceHistory(card.invoiceId, card.type, nextPage)
      setHistory(current => nextPage === 0 || !current ? result : {
        operations: [...current.operations, ...result.operations], invoiceActions: [...current.invoiceActions, ...result.invoiceActions],
        cardActions: [...current.cardActions, ...result.cardActions], hasNext: result.hasNext,
      })
      setPage(nextPage)
    } catch (reason) { setHistoryError(getApiErrorMessage(reason, 'Не удалось загрузить историю.')) }
    finally { setHistoryLoading(false) }
  }

  const execute = async () => {
    if (!confirm || !card.invoiceId || busy) return
    setBusy(true); setError(''); setNotice('')
    try {
      if (confirm === 'extend' && card.id && eligible) {
        key.current ??= crypto.randomUUID()
        const result = await extendCard(card.id, key.current)
        setRequest(result)
        setNotice(result.status === 'PENDING' ? 'Заявка отправлена на рассмотрение. Срок карты изменится только после одобрения.' : label(result.status))
      } else if (confirm === 'block' || confirm === 'freeze') {
        const updatedInvoice = await restrictInvoice(card.invoiceId, card.type, confirm)
        setInvoice(updatedInvoice)
        onInvoiceChanged?.(updatedInvoice)
        setNotice(confirm === 'block' ? 'Счёт заблокирован.' : 'Счёт заморожен.')
        if (showHistory) void loadHistory()
      } else if (confirm === 'unblock' || confirm === 'unfreeze') {
        const updatedInvoice = await restoreInvoice(card.invoiceId, card.type, confirm)
        setInvoice(updatedInvoice)
        onInvoiceChanged?.(updatedInvoice)
        setNotice(confirm === 'unblock' ? 'Счёт разблокирован.' : 'Счёт разморожен.')
        if (showHistory) void loadHistory()
      }
      setConfirm(null)
    } catch (reason) { setError(getApiErrorMessage(reason, 'Не удалось выполнить действие. Попробуйте ещё раз.')) }
    finally { setBusy(false) }
  }

  const openConfirmation = (action: ConfirmAction) => {
    setError('')
    setConfirm(action)
  }

  const checkRequest = async () => {
    if (!request) return
    setBusy(true); setError('')
    try {
      const result = await fetchCardAction(request.traceId)
      setRequest(result)
      setNotice(`${label(result.status)}${result.message ? `: ${result.message}` : ''}`)
      if (result.status === 'SUCCESS') onCardChanged()
      if (result.status !== 'PENDING') key.current = null
    } catch (reason) { setError(getApiErrorMessage(reason, 'Не удалось проверить заявку.')) }
    finally { setBusy(false) }
  }
  const money = (value: number) => new Intl.NumberFormat('ru-RU', { style: 'currency', currency: invoice?.currency ?? 'RUB' }).format(value)
  const activeOperations = history?.operations.filter(operation => operation.isActive) ?? []
  const incomeTotal = activeOperations
    .filter(operation => operation.direction === 'INCOME')
    .reduce((total, operation) => total + operation.amount, 0)
  const expenseTotal = activeOperations
    .filter(operation => operation.direction === 'EXPENSE')
    .reduce((total, operation) => total + (operation.fullAmount ?? operation.amount), 0)
  const filteredOperations = history?.operations.filter(operation => historyFilter === 'ALL' || operation.direction === historyFilter) ?? []

  return <section className="panel mt-4 card-operations" aria-label="Операции карты и счёта">
    <h4 className="h5">Управление картой</h4>
    <div className="card-primary-actions mb-3">
      <button type="button" className="btn btn-ghost d-inline-flex align-items-center gap-2" disabled={!invoice || historyLoading || busy} aria-expanded={showHistory} onClick={() => showHistory ? setShowHistory(false) : void loadHistory()}>
        <History size={18} aria-hidden="true" />
        История операций
      </button>
      <button className="btn btn-ghost" type="button" disabled={busy || request?.status === 'PENDING'} onClick={() => openConfirmation('extend')}>Продлить срок действия</button>
    </div>
    {security && <div className="card-security-settings mb-4">
      <h5 className="h6">PIN и физические операции</h5>
      <p className="muted small">PIN обязателен для снятия и внесения денег. Для оплаты его можно включить отдельно. После трёх неверных попыток ввод временно блокируется.</p>
      <div className="d-flex flex-wrap align-items-end gap-2 mb-3">
        <div><label className="form-label" htmlFor={`card-pin-${card.id}`}>{security.pinConfigured ? 'Новый PIN' : 'Установить PIN'}</label><input id={`card-pin-${card.id}`} className="form-control" type="password" inputMode="numeric" maxLength={4} pattern="[0-9]{4}" autoComplete="new-password" value={pin} onChange={event => setPin(event.target.value.replace(/\D/g, '').slice(0, 4))} /></div>
        <button type="button" className="btn btn-sakura" disabled={securityBusy || pin.length !== 4} onClick={() => void savePin()}>{security.pinConfigured ? 'Изменить PIN' : 'Установить PIN'}</button>
        {security.pinConfigured && <button type="button" className="btn btn-ghost" disabled={securityBusy} onClick={() => void deletePin()}>Отключить PIN</button>}
      </div>
      {security.locked && <div className="alert alert-soft" role="status">PIN временно заблокирован{security.lockedUntil ? ` до ${date(security.lockedUntil)}` : ''}.</div>}
      <label className="form-check mb-2"><input className="form-check-input" type="checkbox" checked readOnly disabled /><span className="form-check-label">PIN обязателен при снятии денег</span></label>
      <label className="form-check mb-2"><input className="form-check-input" type="checkbox" checked readOnly disabled /><span className="form-check-label">PIN обязателен при внесении денег</span></label>
      <fieldset disabled={!security.pinConfigured || securityBusy}>
        <label className="form-check mb-2"><input className="form-check-input" type="checkbox" checked={security.requirePinForPayment} onChange={event => setSecurity(current => current ? { ...current, requirePinForPayment: event.target.checked } : current)} /><span className="form-check-label">Запрашивать PIN при оплате</span></label>
        <button type="button" className="btn btn-ghost mt-2" disabled={securityBusy} onClick={() => void saveSecurity()}>Сохранить настройки PIN</button>
      </fieldset>
    </div>}
    {error && <div className="alert alert-soft" role="alert">{error}</div>}
    {notice && <div className="alert alert-success-soft" role="status">{notice}</div>}
    {request && <div className="mt-3"><span>Заявка: {label(request.status)}</span> <button className="btn btn-ghost btn-sm" disabled={busy} onClick={() => void checkRequest()}>Проверить решение</button></div>}
    <h4 className="h5 mt-4">Счёт карты</h4>
    {accountLoading ? <p role="status">Загружаем счёт…</p> : invoice ? <>
      <p className="small d-flex flex-wrap align-items-center gap-2">
        <span className="account-number">{showInvoiceNumber ? invoice.invoiceNumber : maskAccountNumber(invoice.invoiceNumber)}</span>
        <button type="button" className="btn btn-ghost sensitive-value-toggle" aria-label={showInvoiceNumber ? 'Скрыть номер счёта' : 'Показать номер счёта'} aria-pressed={showInvoiceNumber} onClick={() => setShowInvoiceNumber(value => !value)}>
          {showInvoiceNumber ? <EyeOff size={18} aria-hidden="true" /> : <Eye size={18} aria-hidden="true" />}
        </button>
      </p>
      <div className="d-flex flex-wrap gap-2">
        {invoice.status === 'BLOCKED' ? (
          <button type="button" className="btn btn-ghost" disabled={busy} onClick={() => openConfirmation('unblock')}>Разблокировать счёт</button>
        ) : (
          <button type="button" className="btn btn-ghost" disabled={busy} onClick={() => openConfirmation('block')}>Заблокировать счёт</button>
        )}
        {invoice.status === 'FREEZE' ? (
          <button type="button" className="btn btn-ghost" disabled={busy} onClick={() => openConfirmation('unfreeze')}>Разморозить счёт</button>
        ) : invoice.status === 'ACTIVE' ? (
          <button type="button" className="btn btn-ghost" disabled={busy} onClick={() => openConfirmation('freeze')}>Заморозить счёт</button>
        ) : null}
      </div>
    </> : <p className="muted small">{card.invoiceId ? 'Счёт недоступен. Обновите данные карты, чтобы повторить загрузку.' : 'Счёт ещё не привязан к карте.'}</p>}
    {confirm && <ConfirmationModal action={confirm} busy={busy} eligible={eligible} error={error} onConfirm={() => void execute()} onCancel={() => setConfirm(null)} />}
    {showHistory && <div className="mt-3">
      <h5>История операций</h5>
      {historyError && <div className="alert alert-soft" role="alert">{historyError}<button className="btn btn-ghost btn-sm ms-2" disabled={historyLoading} onClick={() => void loadHistory(history ? page + 1 : 0)}>Повторить</button></div>}
      {history && <>
        <div className="history-summary" aria-label="Сводка доходов и расходов по загруженным операциям">
          <div className="history-summary-card history-summary-card--income">
            <span><ArrowDownLeft size={18} aria-hidden="true" /> Доходы</span>
            <strong>+{money(incomeTotal)}</strong>
          </div>
          <div className="history-summary-card history-summary-card--expense">
            <span><ArrowUpRight size={18} aria-hidden="true" /> Расходы</span>
            <strong>−{money(expenseTotal)}</strong>
          </div>
          <div className="history-summary-card">
            <span>Итог</span>
            <strong>{money(incomeTotal - expenseTotal)}</strong>
          </div>
        </div>
        <p className="muted small history-summary-caption">Суммы рассчитаны по загруженным активным операциям.</p>
        <div className="history-filters" role="group" aria-label="Фильтр движения средств">
          {([['ALL', 'Все'], ['INCOME', 'Доходы'], ['EXPENSE', 'Расходы']] as const).map(([value, title]) => (
            <button key={value} type="button" className={`history-filter${historyFilter === value ? ' is-selected' : ''}`} aria-pressed={historyFilter === value} onClick={() => setHistoryFilter(value)}>{title}</button>
          ))}
        </div>
        <h6>Движение средств · Operation</h6>
        {!history.operations.length && <p className="muted small">Сохранённых денежных операций нет.</p>}
        {!!history.operations.length && !filteredOperations.length && <p className="muted small">Операций выбранного типа нет.</p>}
        {filteredOperations.map(op => {
          const income = op.direction === 'INCOME'
          const displayedAmount = income ? op.amount : (op.fullAmount ?? op.amount)
          return <div className={`history-entry operation-history-entry ${income ? 'is-income' : 'is-expense'}`} key={op.id}>
            <span className="operation-direction-icon" aria-hidden="true">{income ? <ArrowDownLeft size={19} /> : <ArrowUpRight size={19} />}</span>
            <div className="operation-history-main">
              <strong>{label(op.operationType)}</strong>
              <div className="muted small">{date(op.createdAt)} · Комиссия: {money(op.commissionAmount ?? 0)}{!op.isActive && ' · Неактивна'}</div>
            </div>
            <strong className="operation-history-amount">{income ? '+' : '−'}{money(displayedAmount)}</strong>
          </div>
        })}
        <h6 className="mt-3">Действия со счётом · InvoiceAction</h6>
        {!history.invoiceActions.length && !history.cardActions.length && <p className="muted small">Действий со счётом пока нет.</p>}
        {history.invoiceActions.map(event => <div className="history-entry" key={event.id}><strong>{label(event.action)}</strong><div className="muted small">{date(event.createdAt)} · Предыдущий статус: {label(event.previousStatus)}</div></div>)}
        {history.cardActions.map(event => <div className="history-entry" key={event.id}><strong>{label(event.action)} · {label(event.status)}</strong>{event.dateExpiry && <div className="small">Запрошенный срок: {event.dateExpiry}</div>}{event.message && <div className="muted small">{event.message}</div>}</div>)}
        {history.hasNext && <button type="button" className="btn btn-ghost mt-2" disabled={historyLoading} onClick={() => void loadHistory(page + 1)}>Загрузить ещё</button>}
      </>}
      {historyLoading && <p role="status">Загружаем историю…</p>}
    </div>}
  </section>
}

function ConfirmationModal({ action, busy, eligible, error, onConfirm, onCancel }: {
  action: ConfirmAction
  busy: boolean
  eligible: boolean
  error: string
  onConfirm: () => void
  onCancel: () => void
}) {
  const cancelButtonRef = useRef<HTMLButtonElement | null>(null)
  const content = confirmationContent[action]
  const extensionUnavailable = action === 'extend' && !eligible

  useEffect(() => {
    const previousOverflow = document.body.style.overflow
    document.body.style.overflow = 'hidden'
    cancelButtonRef.current?.focus()
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape' && !busy) onCancel()
    }
    document.addEventListener('keydown', onKeyDown)
    return () => {
      document.removeEventListener('keydown', onKeyDown)
      document.body.style.overflow = previousOverflow
    }
  }, [busy, onCancel])

  return createPortal(
    <div className="confirmation-modal-backdrop" onMouseDown={(event) => {
      if (event.target === event.currentTarget && !busy) onCancel()
    }}>
      <div className="confirmation-modal" role="dialog" aria-modal="true" aria-labelledby="confirmation-modal-title" aria-describedby="confirmation-modal-message">
        <div className="confirmation-modal-header">
          <h3 id="confirmation-modal-title">{content.title}</h3>
          <button className="confirmation-modal-close" type="button" aria-label="Закрыть" disabled={busy} onClick={onCancel}>×</button>
        </div>
        <p id="confirmation-modal-message" className="confirmation-modal-message">{content.message}</p>
        {extensionUnavailable && <p className="confirmation-modal-note">Для этой карты продление сейчас недоступно: необходим привязанный счёт и срок окончания действия от сегодня до одного года.</p>}
        {error && <div className="alert alert-soft mb-0" role="alert">{error}</div>}
        <div className="confirmation-modal-actions">
          <button type="button" className="btn btn-sakura" disabled={busy || extensionUnavailable} onClick={onConfirm}>{busy ? 'Выполняется…' : content.confirmLabel}</button>
          <button ref={cancelButtonRef} type="button" className="btn btn-ghost" disabled={busy} onClick={onCancel}>Отмена</button>
        </div>
      </div>
    </div>,
    document.body,
  )
}
