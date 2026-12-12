export type CardType = 'DEBIT' | 'DEBIT_PERSONAL' | 'CREDIT'
export type CardStatus = 'PENDING' | 'ACTIVE' | 'REJECTED' | 'BLOCKED' | 'FREEZE' | 'EXPIRED' | 'EXTENDED'
export type InvoiceStatus = 'ACTIVE' | 'FROZEN' | 'CLOSED'
export type CardReceivingMethod = 'DIGITAL' | 'OFFICE' | 'DELIVERY_COURIER'
export type PaymentSystem = 'MIR'
export type CreditType = 'CASH'
export type CreditStatus = 'PENDING' | 'ACTIVE' | 'REJECTED' | 'ERROR'
export type PaymentType = 'TRANSFER' | 'CARD_PAYMENT' | 'WITHDRAWAL' | 'DEPOSIT' | 'CREDIT_PAYMENT'
export type PaymentStatus = 'CREATED' | 'AWAITING_CONFIRMATION' | 'CONFIRMED' | 'PROCESSING' | 'COMPLETED' | 'REJECTED' | 'FAILED' | 'CANCELLED'
export type UserStatus = 'PENDING_PROFILE' | 'ACTIVE' | 'INACTIVE' | 'BLOCKED'

export interface JwtAuthenticationDto {
  token: string
  refreshToken: string
}

export interface SignInByEmailRequest {
  email: string
  password: string
}

export interface SignInByUsernameRequest {
  username: string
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
  id?: string
  invoiceId?: string | null
  number: string
  type: CardType
  paymentSystem: PaymentSystem
  dateActivation: string
  dateExpiry: string
  status: CardStatus
  userId?: string
  balance?: number
  availableAmount?: number
  creditLimit?: number
  availableCredit?: number
  usedAmount?: number
  currency?: string
  holder?: string
}

export interface CurrentUserResponse {
  id: string
  username: string
  status: UserStatus
  email: string
  firstName: string
  lastName: string
  middleName?: string
  birthDate: string
  role: 'ROLE_USER' | 'ROLE_ADMIN' | 'ROLE_MANAGER'
}

export interface AddressRequest {
  address: string
  zipCode: string
  city: string
  countryCode: string
}

export interface OfficeOption {
  id: string
  name: string
  contactPhone: string
  scheduleJson: string
  active: boolean
  address: AddressRequest
}

export interface IndividualRequest {
  passportNumber: string
  phoneNumber: string
  address: AddressRequest
}

export interface IndividualProfileResponse extends IndividualRequest {
  id: string
  firstName: string
  lastName: string
  middleName?: string
  email: string
}

export interface CardDeliveryRequest {
  plannedDeliveryTime: string
  address: AddressRequest
}

export interface PageResponse<T> {
  totalElements: number
  totalPages: number
  data: T[]
}

export interface CardCreateRequest {
  type: CardType
  paymentSystem: PaymentSystem
  currency: string
  balance: number
  receivingMethod: CardReceivingMethod
  cardDeliveryRequest?: CardDeliveryRequest
  comment?: string
}

export interface CreditCreateRequest {
  creditType: CreditType
  creditLimit: number
  currency: string
  comment?: string
}

export interface CreditResponse {
  id: string
  status: CreditStatus
  creditType: CreditType
  currency: string
  creditLimit: number
  availableCredit: number
  usedAmount: number
}

export interface PaymentRequest {
  sourceInvoiceId: string
  destinationInvoiceId: string
  amount: number
  type: PaymentType
  currency: string
  cardAuthorizationToken?: string
}

export interface InvoiceTransferRequest {
  sourceInvoiceId: string
  destinationInvoiceId: string
  amount: number
  currency: string
}

export interface CardTransferRequest {
  sourceInvoiceId: string
  destinationCardNumber: string
  amount: number
  currency: string
}

export interface PhoneTransferRequest {
  sourceInvoiceId: string
  destinationPhone: string
  amount: number
  currency: string
}

export interface PaymentResponse extends PaymentRequest {
  id: string
  status: PaymentStatus
  confirmationRequired: boolean
  confirmationToken?: string | null
}

export interface CardSecuritySettings {
  pinConfigured: boolean
  requirePinForPayment: boolean
  requirePinForWithdrawal: boolean
  requirePinForDeposit: boolean
  locked: boolean
  lockedUntil?: string | null
}

export interface PaymentSecuritySettings {
  transferConfirmationEnabled: boolean
  confirmationThreshold?: number | null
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

export interface NotificationItem {
  id: string
  type: string
  title: string
  body: string
  data: Record<string, string>
  readAt: string | null
  createdAt: string
}

export interface SpringPage<T> {
  content: T[]
  totalElements: number
  totalPages: number
  number: number
  size: number
  first: boolean
  last: boolean
}
