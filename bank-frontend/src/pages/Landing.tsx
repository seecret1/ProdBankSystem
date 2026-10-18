import SakuraArtwork from '../components/SakuraArtwork'
import { ArrowRight, CreditCard, ShieldCheck, Sparkles, WalletCards } from 'lucide-react'
import { Link } from 'react-router-dom'
import SakuraBackground from '../components/SakuraBackground'

const advantages = [
  {
    icon: CreditCard,
    title: 'Карты без лишнего',
    text: 'Выпуск, управление и история операций в одном спокойном интерфейсе.',
  },
  {
    icon: WalletCards,
    title: 'Деньги под контролем',
    text: 'Счета, переводы и кредиты собраны в едином цифровом кабинете.',
  },
  {
    icon: ShieldCheck,
    title: 'Защита по умолчанию',
    text: 'Надёжная архитектура и прозрачные статусы каждой операции.',
  },
]

export default function Landing() {
  return (
    <div className="landing-page">
      <SakuraBackground variant="purple" density={18} />
      <header className="landing-header">
        <div className="landing-brand-info">
          <Link
            className="landing-brand"
            to="/"
            aria-label="Aster Bank — главная"
            aria-describedby="aster-name-explanation"
          >
            <span className="brand-mark">A</span>
            <span>Aster Bank</span>
          </Link>
          <button
            className="brand-help"
            type="button"
            aria-label="Почему банк называется Aster Bank"
            aria-describedby="aster-name-explanation"
          >
            ?
          </button>
          <span className="brand-name-tooltip" id="aster-name-explanation" role="tooltip">
            Aster — это «звезда» по-гречески и название цветка астры. Имя символизирует ясный ориентир,
            рост и процветание: банк помогает вашим финансовым планам расцветать.
          </span>
        </div>
        <nav className="landing-nav" aria-label="Основная навигация">
          <a href="#advantages">Возможности</a>
          <Link to="/login">Войти</Link>
          <Link className="btn btn-sakura" to="/register">Стать клиентом</Link>
        </nav>
      </header>

      <main>
        <section className="landing-hero">
          <div className="landing-hero__copy">
            <div className="hero-kicker"><Sparkles size={15} /> Финансы расцветают здесь</div>
            <h1>Банк, в котором легко расти</h1>
            <p>
              Карты, счета, переводы и кредиты — в цифровом пространстве,
              созданном вокруг ваших планов.
            </p>
            <div className="landing-hero__actions">
              <Link className="btn btn-sakura btn-lg" to="/register">
                Открыть счёт <ArrowRight size={18} />
              </Link>
              <Link className="btn btn-ghost btn-lg" to="/login">У меня есть аккаунт</Link>
            </div>
            <div className="hero-trust">
              <span>Быстрый выпуск карты</span>
              <span>Защищённые операции</span>
              <span>Поддержка 24/7</span>
            </div>
          </div>

          <div className="landing-hero__visual" aria-label="Сакура, банковские карты, сейф, монеты и банкноты">
            <div className="hero-orbit hero-orbit--one" />
            <div className="hero-orbit hero-orbit--two" />
            <SakuraArtwork hero alt="Цветущая сакура, сейф, монеты и денежные купюры" />
          </div>
        </section>

        <section className="landing-advantages" id="advantages">
          <div className="section-heading">
            <span>Всё необходимое</span>
            <h2>Финансовая свобода в одном приложении</h2>
          </div>
          <div className="advantage-grid">
            {advantages.map(({ icon: Icon, title, text }) => (
              <article className="advantage-card" key={title}>
                <div className="advantage-card__icon"><Icon size={22} /></div>
                <h3>{title}</h3>
                <p>{text}</p>
              </article>
            ))}
          </div>
        </section>
      </main>
    </div>
  )
}
