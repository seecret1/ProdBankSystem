import { useState, type FormEvent } from 'react'
import { getApiErrorMessage } from '../api/client'
import { createPayment } from '../api/payments'
import type { PaymentRequest } from '../types/bank'

export default function TransferPage() {
  const [form, setForm] = useState<PaymentRequest>({ sourceInvoiceId: '', destinationInvoiceId: '', amount: 1000, type: 'TRANSFER', currency: 'RUB' })
  const [result, setResult] = useState('')
  const [error, setError] = useState('')
  const [pending, setPending] = useState(false)

  const onSubmit = async (event: FormEvent) => {
    event.preventDefault()
    setPending(true)
    setError('')
    setResult('')
    try {
      const payment = await createPayment(form)
      setResult(`Платёж ${payment.id} создан и передан в обработку.`)
    } catch (requestError) {
      setError(getApiErrorMessage(requestError, 'Не удалось создать платёж.'))
    } finally {
      setPending(false)
    }
  }

  return <div className="py-3"><div className="row"><div className="col-lg-7"><div className="panel"><h3 className="section-title mb-1">Перевод между счетами</h3><p className="muted">Укажите идентификаторы счетов из invoice-service.</p>{result && <div className="alert alert-success-soft">{result}</div>}{error && <div className="alert alert-soft">{error}</div>}<form onSubmit={(event) => void onSubmit(event)}><div className="mb-3"><label className="form-label" htmlFor="sourceInvoice">Счёт списания</label><input id="sourceInvoice" className="form-control" value={form.sourceInvoiceId} onChange={(event) => setForm({ ...form, sourceInvoiceId: event.target.value })} required /></div><div className="mb-3"><label className="form-label" htmlFor="destinationInvoice">Счёт получателя</label><input id="destinationInvoice" className="form-control" value={form.destinationInvoiceId} onChange={(event) => setForm({ ...form, destinationInvoiceId: event.target.value })} required /></div><div className="row g-3 mb-4"><div className="col-md-8"><label className="form-label" htmlFor="paymentAmount">Сумма</label><input id="paymentAmount" type="number" min="0.01" step="0.01" className="form-control" value={form.amount} onChange={(event) => setForm({ ...form, amount: Number(event.target.value) })} required /></div><div className="col-md-4"><label className="form-label" htmlFor="paymentCurrency">Валюта</label><select id="paymentCurrency" className="form-select" value={form.currency} onChange={(event) => setForm({ ...form, currency: event.target.value })}><option value="RUB">RUB</option><option value="USD">USD</option><option value="EUR">EUR</option></select></div></div><button className="btn btn-sakura" type="submit" disabled={pending}>{pending ? 'Отправляем…' : 'Отправить'}</button></form></div></div></div></div>
}
