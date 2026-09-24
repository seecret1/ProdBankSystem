import { useEffect, useState } from 'react'
import { fetchYourCards } from '../api/cards'
import BankCardView from '../components/BankCardView'
import { demoCards } from '../data/demo'
import type { BankCard } from '../types/bank'

export default function CardsPage() {
  const [cards, setCards] = useState<BankCard[]>(demoCards)

  useEffect(() => {
    void fetchYourCards()
      .then((remote) => {
        if (remote.length > 0) {
          setCards(
            remote.map((card, index) => ({
              ...demoCards[index % demoCards.length],
              ...card,
              holder: card.holder ?? demoCards[0].holder,
              balance: card.balance ?? demoCards[index % demoCards.length].balance,
              currency: card.currency ?? 'RUB',
            })),
          )
        }
      })
      .catch(() => {
        setCards(demoCards)
      })
  }, [])

  return (
    <div className="py-3">
      <h3 className="section-title mb-3">Мои карты</h3>
      <div className="row g-3">
        {cards.map((card) => (
          <div className="col-md-6 col-xl-4" key={card.number}>
            <BankCardView card={card} />
            <div className="panel mt-2">
              <div className="d-flex justify-content-between">
                <span className="muted">Статус</span>
                <span className="badge-soft">{card.status}</span>
              </div>
              <div className="d-flex justify-content-between mt-2">
                <span className="muted">Активация</span>
                <span>{card.dateActivation}</span>
              </div>
            </div>
          </div>
        ))}
      </div>
    </div>
  )
}
