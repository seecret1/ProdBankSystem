import { useState, type FormEvent } from 'react'
import { demoAccounts } from '../data/demo'
import { formatMoney } from '../utils/format'

export default function TransferPage() {
  const [done, setDone] = useState('')
  const [amount, setAmount] = useState('1000')
  const [to, setTo] = useState('')
  const [from, setFrom] = useState(demoAccounts[0]?.id ?? '')

  const onSubmit = (event: FormEvent) => {
    event.preventDefault()
    const source = demoAccounts.find((a) => a.id === from)
    setDone(
      `Черновик перевода ${amount} ${source?.currency ?? 'RUB'} на ${to || 'указанный счёт'} сохранён.`,
    )
  }

  return (
    <div className="py-3">
      <div className="row">
        <div className="col-lg-7">
          <div className="panel">
            <h3 className="section-title mb-3">Перевод</h3>
            {done && <div className="alert alert-soft">{done}</div>}
            <form onSubmit={onSubmit}>
              <div className="mb-3">
                <label className="form-label" htmlFor="from">
                  Счёт списания
                </label>
                <select
                  id="from"
                  className="form-select"
                  value={from}
                  onChange={(e) => setFrom(e.target.value)}
                >
                  {demoAccounts.map((account) => (
                    <option key={account.id} value={account.id}>
                      {account.name} · {formatMoney(account.balance, account.currency)}
                    </option>
                  ))}
                </select>
              </div>
              <div className="mb-3">
                <label className="form-label" htmlFor="to">
                  Телефон, карта или счёт
                </label>
                <input
                  id="to"
                  className="form-control"
                  placeholder="+7 или 40817…"
                  value={to}
                  onChange={(e) => setTo(e.target.value)}
                  required
                />
              </div>
              <div className="mb-4">
                <label className="form-label" htmlFor="amount">
                  Сумма
                </label>
                <input
                  id="amount"
                  type="number"
                  min="1"
                  className="form-control"
                  value={amount}
                  onChange={(e) => setAmount(e.target.value)}
                  required
                />
              </div>
              <button className="btn btn-sakura" type="submit">
                Отправить
              </button>
            </form>
          </div>
        </div>
      </div>
    </div>
  )
}
