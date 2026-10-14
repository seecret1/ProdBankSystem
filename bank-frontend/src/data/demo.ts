import type { BankAccount, BankCard, Operation } from '../types/bank'

export const demoUser = {
  firstName: 'Анна',
  lastName: 'Соколова',
  email: 'anna@prodbank.local',
}

export const demoCards: BankCard[] = [
  {
    number: '4276123456789012',
    type: 'DEBIT',
    paymentSystem: 'MIR',
    dateActivation: '2024-03-12',
    dateExpiry: '2028-03-31',
    status: 'ACTIVE',
    balance: 248_750.42,
    currency: 'RUB',
    holder: 'ANNA SOKOLOVA',
  },
  {
    number: '5533123498765432',
    type: 'CREDIT',
    paymentSystem: 'MIR',
    dateActivation: '2025-01-08',
    dateExpiry: '2029-01-31',
    status: 'ACTIVE',
    balance: 86_400,
    currency: 'RUB',
    holder: 'ANNA SOKOLOVA',
  },
  {
    number: '2200123400007788',
    type: 'DEBIT_PERSONAL',
    paymentSystem: 'MIR',
    dateActivation: '2023-11-02',
    dateExpiry: '2027-11-30',
    status: 'ACTIVE',
    balance: 1_240.18,
    currency: 'EUR',
    holder: 'ANNA SOKOLOVA',
  },
]

export const demoAccounts: BankAccount[] = [
  {
    id: 'acc-1',
    name: 'Текущий счёт',
    invoiceNumber: '40817810099910004321',
    currency: 'RUB',
    status: 'ACTIVE',
    balance: 248_750.42,
    cardId: '4276',
  },
  {
    id: 'acc-2',
    name: 'Накопительный',
    invoiceNumber: '40817810099910005555',
    currency: 'RUB',
    status: 'ACTIVE',
    balance: 512_000,
  },
  {
    id: 'acc-3',
    name: 'Валютный счёт',
    invoiceNumber: '40817840099910007788',
    currency: 'EUR',
    status: 'ACTIVE',
    balance: 1_240.18,
  },
]

export const demoOperations: Operation[] = [
  {
    id: 'op-1',
    title: 'Перевод Анне К.',
    category: 'Переводы',
    amount: 4_500,
    currency: 'RUB',
    date: '2026-09-06T09:12:00Z',
    direction: 'out',
  },
  {
    id: 'op-2',
    title: 'Зарплата',
    category: 'Поступления',
    amount: 185_000,
    currency: 'RUB',
    date: '2026-09-05T07:01:00Z',
    direction: 'in',
  },
  {
    id: 'op-3',
    title: 'Продукты',
    category: 'Покупки',
    amount: 2_340.5,
    currency: 'RUB',
    date: '2026-09-04T18:44:00Z',
    direction: 'out',
  },
  {
    id: 'op-4',
    title: 'Кофейня Sakura',
    category: 'Кафе',
    amount: 620,
    currency: 'RUB',
    date: '2026-09-04T11:20:00Z',
    direction: 'out',
  },
  {
    id: 'op-5',
    title: 'Кэшбэк',
    category: 'Бонусы',
    amount: 890,
    currency: 'RUB',
    date: '2026-09-03T23:59:00Z',
    direction: 'in',
  },
]
