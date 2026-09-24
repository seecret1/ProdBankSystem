import { demoAccounts } from '../data/demo'
import { formatMoney, maskAccount } from '../utils/format'

export default function AccountsPage() {
  return (
    <div className="py-3">
      <h3 className="section-title mb-3">Счета</h3>
      <div className="row g-3">
        {demoAccounts.map((account) => (
          <div className="col-md-6" key={account.id}>
            <div className="panel h-100">
              <div className="d-flex justify-content-between align-items-start">
                <div>
                  <div className="muted small">Счёт</div>
                  <h4 className="h5 fw-bold mb-1">{account.name}</h4>
                  <div className="muted">{maskAccount(account.invoiceNumber)}</div>
                </div>
                <span className="badge-soft">{account.currency}</span>
              </div>
              <div className="display-6 fw-bold mt-4">
                {formatMoney(account.balance, account.currency)}
              </div>
            </div>
          </div>
        ))}
      </div>
    </div>
  )
}
