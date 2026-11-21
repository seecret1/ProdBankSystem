/* oxlint-disable react/only-export-components -- provider and its hook intentionally share one context module */
import { CheckCircle2, CircleX, Clock3, LoaderCircle, X } from 'lucide-react'
import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
import { createPortal } from 'react-dom'
import { Link } from 'react-router-dom'
import { fetchPayment } from '../api/payments'
import type { PaymentResponse, PaymentStatus } from '../types/bank'

interface PaymentDetails {
  recipient: string
  source?: string
  historyPath?: string
}

interface TrackedPayment {
  payment: PaymentResponse
  details: PaymentDetails
  modalOpen: boolean
  toastVisible: boolean
  pollingWarning: boolean
}

interface PaymentTrackingContextValue {
  trackPayment: (payment: PaymentResponse, details: PaymentDetails) => void
}

const PaymentTrackingContext = createContext<PaymentTrackingContextValue | null>(null)
const terminalStatuses = new Set<PaymentStatus>(['COMPLETED', 'REJECTED', 'FAILED', 'CANCELLED'])

const statusContent: Record<PaymentStatus, { title: string; description: string; tone: string }> = {
  CREATED: { title: 'Платёж в обработке', description: 'Операция создана и ожидает обработки.', tone: 'processing' },
  AWAITING_CONFIRMATION: { title: 'Ожидает подтверждения', description: 'Подтвердите операцию, чтобы отправить её в обработку.', tone: 'processing' },
  CONFIRMED: { title: 'Платёж подтверждён', description: 'Операция поставлена в очередь на обработку.', tone: 'processing' },
  PROCESSING: { title: 'Платёж обрабатывается', description: 'Перевод выполняется. Можно закрыть это окно.', tone: 'processing' },
  COMPLETED: { title: 'Платёж выполнен', description: 'Деньги успешно переведены получателю.', tone: 'success' },
  REJECTED: { title: 'Платёж отклонён', description: 'Операция отклонена. Деньги не были переведены.', tone: 'error' },
  FAILED: { title: 'Платёж не выполнен', description: 'При обработке произошла ошибка. Деньги не были переведены.', tone: 'error' },
  CANCELLED: { title: 'Платёж отменён', description: 'Операция отменена. Деньги не были переведены.', tone: 'error' },
}

const formatMoney = (amount: number, currency: string) => new Intl.NumberFormat('ru-RU', {
  style: 'currency', currency,
}).format(amount)

const shortId = (value: string) => value.length > 18
  ? `${value.slice(0, 9)}…${value.slice(-5)}`
  : value

export function PaymentTrackingProvider({ children }: { children: ReactNode }) {
  const [payments, setPayments] = useState<TrackedPayment[]>([])

  const trackPayment = useCallback((payment: PaymentResponse, details: PaymentDetails) => {
    setPayments(current => [
      ...current.filter(item => item.payment.id !== payment.id),
      { payment, details, modalOpen: true, toastVisible: false, pollingWarning: false },
    ])
  }, [])

  const activePaymentIds = useMemo(() => payments
    .filter(item => !terminalStatuses.has(item.payment.status))
    .map(item => item.payment.id)
    .sort()
    .join('|'), [payments])

  useEffect(() => {
    if (!activePaymentIds) return
    let cancelled = false
    let timer = 0

    const poll = async () => {
      const ids = activePaymentIds.split('|')
      const results = await Promise.allSettled(ids.map(id => fetchPayment(id)))
      if (cancelled) return
      setPayments(current => current.map(item => {
        const index = ids.indexOf(item.payment.id)
        if (index < 0) return item
        const result = results[index]
        if (result.status === 'rejected') return { ...item, pollingWarning: true }
        const statusChanged = result.value.status !== item.payment.status
        return {
          ...item,
          payment: result.value,
          pollingWarning: false,
          toastVisible: item.toastVisible || statusChanged,
        }
      }))
      timer = window.setTimeout(poll, 1800)
    }

    timer = window.setTimeout(poll, 700)
    return () => {
      cancelled = true
      window.clearTimeout(timer)
    }
  }, [activePaymentIds])

  const closeModal = (id: string) => setPayments(current => current.map(item => item.payment.id === id
    ? { ...item, modalOpen: false, toastVisible: true }
    : item))

  const closeToast = (id: string) => setPayments(current => current.flatMap(item => {
    if (item.payment.id !== id) return [item]
    if (!item.modalOpen && terminalStatuses.has(item.payment.status)) return []
    return [{ ...item, toastVisible: false }]
  }))

  const visibleModal = [...payments].reverse().find(item => item.modalOpen)

  return <PaymentTrackingContext.Provider value={{ trackPayment }}>
    {children}
    {createPortal(<>
      {visibleModal && <PaymentStatusModal payment={visibleModal} onClose={() => closeModal(visibleModal.payment.id)} />}
      <div className="payment-status-toasts" aria-label="Статусы платежей" aria-live="polite">
        {payments.filter(item => item.toastVisible).map(item => (
          <PaymentStatusToast key={item.payment.id} payment={item} onClose={() => closeToast(item.payment.id)} />
        ))}
      </div>
    </>, document.body)}
  </PaymentTrackingContext.Provider>
}

export function usePaymentTracking() {
  const context = useContext(PaymentTrackingContext)
  if (!context) throw new Error('usePaymentTracking must be used inside PaymentTrackingProvider')
  return context
}

function StatusIcon({ status, size = 24 }: { status: PaymentStatus; size?: number }) {
  if (status === 'COMPLETED') return <CheckCircle2 size={size} aria-hidden="true" />
  if (terminalStatuses.has(status)) return <CircleX size={size} aria-hidden="true" />
  if (status === 'AWAITING_CONFIRMATION') return <Clock3 size={size} aria-hidden="true" />
  return <LoaderCircle className="payment-status-spinner" size={size} aria-hidden="true" />
}

function PaymentSummary({ item }: { item: TrackedPayment }) {
  return <dl className="payment-status-details">
    <div><dt>Сумма</dt><dd>{formatMoney(item.payment.amount, item.payment.currency)}</dd></div>
    <div><dt>Получатель</dt><dd>{item.details.recipient}</dd></div>
    {item.details.source && <div><dt>Списано с</dt><dd>{item.details.source}</dd></div>}
    <div><dt>Номер платежа</dt><dd title={item.payment.id}>{shortId(item.payment.id)}</dd></div>
  </dl>
}

function PaymentStatusModal({ payment: item, onClose }: { payment: TrackedPayment; onClose: () => void }) {
  const content = statusContent[item.payment.status]
  return <div className="payment-status-backdrop" onMouseDown={event => { if (event.target === event.currentTarget) onClose() }}>
    <section className={`payment-status-modal is-${content.tone}`} role="dialog" aria-modal="true" aria-labelledby="payment-status-title">
      <div className="payment-status-heading">
        <span className="payment-status-icon"><StatusIcon status={item.payment.status} size={30} /></span>
        <div><h3 id="payment-status-title">{content.title}</h3><p>{content.description}</p></div>
        <button type="button" className="payment-status-close" aria-label="Закрыть окно статуса" onClick={onClose}><X size={20} /></button>
      </div>
      <PaymentSummary item={item} />
      {item.pollingWarning && <p className="payment-status-warning">Не удалось обновить статус. Повторяем попытку автоматически…</p>}
      {!terminalStatuses.has(item.payment.status) && <p className="payment-status-hint">Окно можно закрыть — обработка продолжится, а результат появится справа сверху.</p>}
      <div className="payment-status-actions">
        {item.details.historyPath && <Link className="btn btn-ghost" to={item.details.historyPath} onClick={onClose}>История операций</Link>}
        <button type="button" className="btn btn-ghost payment-status-dismiss" onClick={onClose}>
          {terminalStatuses.has(item.payment.status) ? 'Готово' : 'Закрыть и продолжить в фоне'}
        </button>
      </div>
    </section>
  </div>
}

function PaymentStatusToast({ payment: item, onClose }: { payment: TrackedPayment; onClose: () => void }) {
  const content = statusContent[item.payment.status]
  return <article className={`payment-status-toast is-${content.tone}`} role="status">
    <span className="payment-status-icon"><StatusIcon status={item.payment.status} /></span>
    <div className="payment-status-toast-body">
      <strong>{content.title}</strong>
      <span>{formatMoney(item.payment.amount, item.payment.currency)} · {item.details.recipient}</span>
      <small>Платёж {shortId(item.payment.id)}</small>
      {item.details.historyPath && terminalStatuses.has(item.payment.status) && <Link to={item.details.historyPath} onClick={onClose}>Открыть историю</Link>}
    </div>
    <button type="button" className="payment-status-close" aria-label="Скрыть уведомление" onClick={onClose}><X size={18} /></button>
  </article>
}
