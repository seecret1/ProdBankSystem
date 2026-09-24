export type CardType = 'DEBIT' | 'DEBIT_PERSONAL' | 'CREDIT'
export type CardStatus = 'PENDING' | 'ACTIVE' | 'BLOCKED' | 'EXPIRED' | 'EXTENDED'
export type InvoiceStatus = 'ACTIVE' | 'FROZEN' | 'CLOSED'

export interface JwtAuthenticationDto {
  token: string
  refreshToken: string
}

export interface SignInByEmailRequest {
  email: string
  password: string
}

export interface SignUpRequest {
  username: string
  email: string
  password: string
  confirmPassword: string
  firstName: string
  lastName: string
  middleName?: string
  birthDate: string
}

export interface BankCard {
  number: string
  type: CardType
  dateActivation: string
  dateExpiry: string
  status: CardStatus
  userId?: string
  balance: number
  currency: string
  holder: string
}

export interface BankAccount {
  id: string
  name: string
  invoiceNumber: string
  currency: string
  status: InvoiceStatus
  balance: number
  cardId?: string
}

export interface Operation {
  id: string
  title: string
  category: string
  amount: number
  currency: string
  date: string
  direction: 'in' | 'out'
}
