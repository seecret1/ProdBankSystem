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

          <div className="landing-hero__visual" aria-label="Коллекция премиальных банковских карт Aster Bank и цветущая сакура">
            <div className="hero-orbit hero-orbit--one" />
            <div className="hero-orbit hero-orbit--two" />
            <div className="landing-card-scene">
              <img
                className="landing-card-fan"
                src="/aster-card-fan.png"
                alt="Четыре карты Aster Bank: графитовая, зелёная, розовая с сакурой и светлая"
              />
              <div className="landing-card-scene__label landing-card-scene__label--top">
                <span>01</span> Карта под ваш ритм
              </div>
              <div className="landing-card-scene__label landing-card-scene__label--bottom">
                Выпуск онлайн · от 2 минут
              </div>
            </div>
            <SakuraArtwork className="landing-sakura-accent" hero alt="Ветка цветущей сакуры" />
          </div>
        </section>

        <section className="landing-card-collection" aria-labelledby="card-collection-title">
          <div className="landing-card-collection__heading">
            <div>
              <span>Коллекция Aster</span>
              <h2 id="card-collection-title">Не просто платёжный инструмент</h2>
            </div>
            <p>Выберите характер карты — спокойный, выразительный или премиальный. Управление каждой картой остаётся одинаково простым.</p>
          </div>
          <div className="landing-card-collection__grid">
            <article className="product-card product-card--graphite">
              <div className="product-card__visual"><span className="product-card__chip" /><strong>Aster</strong><small>DEBIT</small></div>
              <div><span>Graphite</span><h3>Сдержанная классика</h3><p>Матовая поверхность и глубокий графитовый тон.</p></div>
            </article>
            <article className="product-card product-card--sakura">
              <div className="product-card__visual"><span className="product-card__chip" /><strong>Aster</strong><small>PERSONAL</small></div>
              <div><span>Sakura</span><h3>Фирменный акцент</h3><p>Мягкий розовый металл и лепестки сакуры.</p></div>
            </article>
            <article className="product-card product-card--forest">
              <div className="product-card__visual"><span className="product-card__chip" /><strong>Aster</strong><small>CREDIT</small></div>
              <div><span>Forest</span><h3>Свобода с запасом</h3><p>Доступный лимит и расходы всегда перед глазами.</p></div>
            </article>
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
