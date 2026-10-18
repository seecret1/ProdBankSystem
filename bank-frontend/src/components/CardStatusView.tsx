import type { CardStatus } from '../types/bank'

const statuses: Record<CardStatus, { label: string; description: string; tone: string }> = {
  PENDING: { label: 'Оформляется', description: 'Заявка проверяется. Для карты с доставкой также нужно назначить курьера и открыть счёт.', tone: 'pending' },
  ACTIVE: { label: 'Активна', description: 'Карта активирована, счёт открыт. Статус карты не означает, что доставка уже завершена.', tone: 'active' },
  REJECTED: { label: 'Заявка отклонена', description: 'Выпуск не одобрен. Возможны ограничения по счетам или отсутствие свободного курьера. Точная причина пока недоступна.', tone: 'rejected' },
  BLOCKED: { label: 'Заблокирована', description: 'Операции по карте ограничены.', tone: 'rejected' },
  FREEZE: { label: 'Приостановлена', description: 'Операции по карте временно приостановлены.', tone: 'pending' },
  EXPIRED: { label: 'Срок истёк', description: 'Срок действия карты закончился.', tone: 'neutral' },
  EXTENDED: { label: 'Срок продлён', description: 'Срок действия карты продлён.', tone: 'active' },
}

export default function CardStatusView({ status, compact = false }: { status: CardStatus; compact?: boolean }) {
  const details = statuses[status] ?? { label: 'Статус уточняется', description: 'Обновите список карт позже.', tone: 'neutral' }
  return <div className={compact ? 'card-status-compact' : 'card-status-detail'}>
    <span className={`card-status card-status--${details.tone}`}><span aria-hidden="true">●</span> {details.label}</span>
    {!compact && <p className="muted small mt-2 mb-0">{details.description}</p>}
  </div>
}
