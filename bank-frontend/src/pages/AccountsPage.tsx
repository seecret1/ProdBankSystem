import { CreditCard, Landmark } from 'lucide-react'
import { Link } from 'react-router-dom'

export default function AccountsPage() {
  return <div className="py-3"><h3 className="section-title mb-3">Счета</h3><div className="panel empty-state"><Landmark size={34} /><h4 className="h5 mt-3">Счета создаются автоматически</h4><p className="muted mb-3">invoice-service открывает дебетовый или кредитный счёт после успешной обработки заказа. Публичного API получения счетов текущего пользователя в backend пока нет, поэтому кабинет не показывает вымышленные данные.</p><div className="d-flex justify-content-center gap-2"><Link className="btn btn-sakura" to="/app/cards"><CreditCard size={16} className="me-2" />Выпустить карту</Link><Link className="btn btn-ghost" to="/app/credits">Оформить кредит</Link></div></div></div>
}
