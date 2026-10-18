import { useEffect, useRef, useState, type FormEvent } from 'react'
import { createPortal } from 'react-dom'
import { Eye, EyeOff, Pencil } from 'lucide-react'
import { useNavigate } from 'react-router-dom'
import { completeIndividualProfile, fetchIndividualProfile, fetchUnmaskedIndividualProfile, updateIndividualProfile } from '../api/profile'
import { getApiErrorMessage } from '../api/client'
import { useAuth } from '../context/AuthContext'
import type { IndividualProfileResponse, IndividualRequest } from '../types/bank'

const initialProfile: IndividualRequest = {
  passportNumber: '',
  phoneNumber: '',
  address: { address: '', zipCode: '', city: '', countryCode: 'RUS' },
}

function toForm(profile: IndividualProfileResponse): IndividualRequest {
  return {
    passportNumber: profile.passportNumber,
    phoneNumber: profile.phoneNumber,
    address: {
      address: profile.address.address,
      zipCode: profile.address.zipCode,
      city: profile.address.city,
      countryCode: profile.address.countryCode,
    },
  }
}

export default function ProfilePage() {
  const navigate = useNavigate()
  const { user, markProfileComplete } = useAuth()
  const isNewProfile = user?.status === 'PENDING_PROFILE'
  const [form, setForm] = useState(initialProfile)
  const [maskedProfile, setMaskedProfile] = useState<IndividualProfileResponse | null>(null)
  const [unmaskedProfile, setUnmaskedProfile] = useState<IndividualProfileResponse | null>(null)
  const [revealed, setRevealed] = useState({ passport: false, phone: false })
  const [editing, setEditing] = useState(false)
  const [confirmSave, setConfirmSave] = useState(false)
  const [pending, setPending] = useState(false)
  const [sensitiveLoading, setSensitiveLoading] = useState(false)
  const [loading, setLoading] = useState(!isNewProfile)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')

  useEffect(() => {
    let active = true
    if (!user || user.status === 'PENDING_PROFILE') return () => { active = false }
    void fetchIndividualProfile()
      .then((profile) => {
        if (!active) return
        setMaskedProfile(profile)
        setForm(toForm(profile))
      })
      .catch((requestError) => {
        if (active) setError(getApiErrorMessage(requestError, 'Не удалось загрузить персональные данные.'))
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [user])

  const loadUnmaskedProfile = async () => {
    if (unmaskedProfile) return unmaskedProfile
    setSensitiveLoading(true)
    setError('')
    try {
      const profile = await fetchUnmaskedIndividualProfile()
      setUnmaskedProfile(profile)
      return profile
    } catch (requestError) {
      setError(getApiErrorMessage(requestError, 'Не удалось раскрыть персональные данные.'))
      return null
    } finally {
      setSensitiveLoading(false)
    }
  }

  const toggleSensitive = async (field: 'passport' | 'phone') => {
    if (revealed[field]) {
      setRevealed(current => ({ ...current, [field]: false }))
      return
    }
    const profile = await loadUnmaskedProfile()
    if (profile) setRevealed(current => ({ ...current, [field]: true }))
  }

  const startEditing = async () => {
    const profile = await loadUnmaskedProfile()
    if (!profile) return
    setForm(toForm(profile))
    setRevealed({ passport: true, phone: true })
    setEditing(true)
    setSuccess('')
  }

  const cancelEditing = () => {
    if (maskedProfile) setForm(toForm(maskedProfile))
    setEditing(false)
    setRevealed({ passport: false, phone: false })
    setError('')
  }

  const payload = (): IndividualRequest => ({
    ...form,
    passportNumber: form.passportNumber.toUpperCase(),
    address: { ...form.address, countryCode: form.address.countryCode.toUpperCase() },
  })

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    setError('')
    setSuccess('')
    if (!isNewProfile) {
      if (editing) setConfirmSave(true)
      return
    }
    setPending(true)
    try {
      await completeIndividualProfile(payload())
      markProfileComplete()
      navigate('/app', { replace: true })
    } catch (requestError) {
      setError(getApiErrorMessage(requestError, 'Не удалось сохранить профиль. Возможно, он уже заполнен.'))
    } finally {
      setPending(false)
    }
  }

  const saveChanges = async () => {
    setPending(true)
    setError('')
    try {
      await updateIndividualProfile(payload())
      const refreshed = await fetchIndividualProfile()
      setMaskedProfile(refreshed)
      setUnmaskedProfile(null)
      setForm(toForm(refreshed))
      setEditing(false)
      setRevealed({ passport: false, phone: false })
      setConfirmSave(false)
      setSuccess('Персональные данные обновлены.')
    } catch (requestError) {
      setError(getApiErrorMessage(requestError, 'Не удалось обновить персональные данные.'))
      setConfirmSave(false)
    } finally {
      setPending(false)
    }
  }

  const readOnly = !isNewProfile && !editing
  const passportValue = readOnly && revealed.passport && unmaskedProfile ? unmaskedProfile.passportNumber : form.passportNumber
  const phoneValue = readOnly && revealed.phone && unmaskedProfile ? unmaskedProfile.phoneNumber : form.phoneNumber

  return (
    <div className="py-3">
      <div className="panel profile-panel">
        {isNewProfile && (
          <div className="profile-required mb-4">
            <span>Последний шаг</span>
            <strong>Заполните данные, чтобы открыть доступ к картам, счетам и кредитам.</strong>
          </div>
        )}
        <h3 className="section-title mb-1">Профиль клиента</h3>
        <p className="muted mb-4">Эти данные обязательны для обработки заказов карт и кредитов.</p>
        {!isNewProfile && !editing && <p className="muted small">Нажмите на иконку глаза, чтобы временно показать паспорт или телефон.</p>}
        {error && <div className="alert alert-soft" role="alert">{error}</div>}
        {success && <div className="alert alert-success-soft" role="status">{success}</div>}
        {loading ? <p className="muted" role="status">Загружаем персональные данные…</p> : <form onSubmit={(event) => void submit(event)}>
          <div className="row g-3">
            <div className="col-md-6">
              <label className="form-label" htmlFor="profilePassport">Номер паспорта</label>
              <div className="d-flex align-items-center gap-2">
                <input id="profilePassport" className="form-control" pattern="[A-Za-z0-9]{10}" minLength={10} maxLength={10} value={passportValue} onChange={(event) => setForm({ ...form, passportNumber: event.target.value.replace(/[^a-zA-Z0-9]/g, '').slice(0, 10).toUpperCase() })} readOnly={readOnly} required />
                {readOnly && <button type="button" className="btn btn-ghost sensitive-value-toggle flex-shrink-0" aria-label={revealed.passport ? 'Скрыть номер паспорта' : 'Показать номер паспорта'} aria-pressed={revealed.passport} disabled={sensitiveLoading} onClick={() => void toggleSensitive('passport')}>{revealed.passport ? <EyeOff size={18} aria-hidden="true" /> : <Eye size={18} aria-hidden="true" />}</button>}
              </div>
            </div>
            <div className="col-md-6">
              <label className="form-label" htmlFor="profilePhone">Телефон</label>
              <div className="d-flex align-items-center gap-2">
                <input id="profilePhone" type="tel" className="form-control" pattern="\+?[0-9]{10,15}" placeholder="+79991234567" value={phoneValue} onChange={(event) => setForm({ ...form, phoneNumber: event.target.value.replace(/(?!^\+)[^0-9]/g, '') })} readOnly={readOnly} required />
                {readOnly && <button type="button" className="btn btn-ghost sensitive-value-toggle flex-shrink-0" aria-label={revealed.phone ? 'Скрыть номер телефона' : 'Показать номер телефона'} aria-pressed={revealed.phone} disabled={sensitiveLoading} onClick={() => void toggleSensitive('phone')}>{revealed.phone ? <EyeOff size={18} aria-hidden="true" /> : <Eye size={18} aria-hidden="true" />}</button>}
              </div>
            </div>
            <div className="col-md-6">
              <label className="form-label" htmlFor="profileAddress">Адрес</label>
              <input id="profileAddress" className="form-control" value={form.address.address} onChange={(event) => setForm({ ...form, address: { ...form.address, address: event.target.value } })} readOnly={readOnly} required />
            </div>
            <div className="col-md-3">
              <label className="form-label" htmlFor="profileCity">Город</label>
              <input id="profileCity" className="form-control" value={form.address.city} onChange={(event) => setForm({ ...form, address: { ...form.address, city: event.target.value } })} readOnly={readOnly} required />
            </div>
            <div className="col-md-3">
              <label className="form-label" htmlFor="profileZip">Индекс</label>
              <input id="profileZip" className="form-control" value={form.address.zipCode} onChange={(event) => setForm({ ...form, address: { ...form.address, zipCode: event.target.value } })} readOnly={readOnly} required />
            </div>
            <div className="col-md-4">
              <label className="form-label" htmlFor="profileCountry">Код страны</label>
              <input id="profileCountry" className="form-control" minLength={3} maxLength={3} value={form.address.countryCode} onChange={(event) => setForm({ ...form, address: { ...form.address, countryCode: event.target.value.replace(/[^a-zA-Z]/g, '').toUpperCase() } })} readOnly={readOnly} required />
            </div>
          </div>
          {isNewProfile && <button className="btn btn-sakura mt-4" type="submit" disabled={pending}>{pending ? 'Сохраняем…' : 'Завершить профиль'}</button>}
          {!isNewProfile && !editing && <button className="btn btn-sakura mt-4 d-inline-flex align-items-center gap-2" type="button" disabled={sensitiveLoading} onClick={() => void startEditing()}><Pencil size={18} aria-hidden="true" />{sensitiveLoading ? 'Загружаем…' : 'Изменить данные'}</button>}
          {!isNewProfile && editing && <div className="d-flex flex-wrap gap-2 mt-4"><button className="btn btn-sakura" type="submit" disabled={pending}>Сохранить изменения</button><button className="btn btn-ghost" type="button" disabled={pending} onClick={cancelEditing}>Отмена</button></div>}
        </form>}
      </div>
      {confirmSave && <ProfileSaveConfirmation busy={pending} onConfirm={() => void saveChanges()} onCancel={() => setConfirmSave(false)} />}
    </div>
  )
}

function ProfileSaveConfirmation({ busy, onConfirm, onCancel }: { busy: boolean; onConfirm: () => void; onCancel: () => void }) {
  const cancelButtonRef = useRef<HTMLButtonElement | null>(null)

  useEffect(() => {
    const previousOverflow = document.body.style.overflow
    document.body.style.overflow = 'hidden'
    cancelButtonRef.current?.focus()
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape' && !busy) onCancel()
    }
    document.addEventListener('keydown', onKeyDown)
    return () => {
      document.removeEventListener('keydown', onKeyDown)
      document.body.style.overflow = previousOverflow
    }
  }, [busy, onCancel])

  return createPortal(
    <div className="confirmation-modal-backdrop" onMouseDown={(event) => { if (event.target === event.currentTarget && !busy) onCancel() }}>
      <div className="confirmation-modal" role="dialog" aria-modal="true" aria-labelledby="profile-confirmation-title" aria-describedby="profile-confirmation-message">
        <div className="confirmation-modal-header">
          <h3 id="profile-confirmation-title">Подтверждение изменений</h3>
          <button className="confirmation-modal-close" type="button" aria-label="Закрыть" disabled={busy} onClick={onCancel}>×</button>
        </div>
        <p id="profile-confirmation-message" className="confirmation-modal-message">Сохранить изменения персональных данных? Проверьте номер паспорта, телефон и адрес перед подтверждением.</p>
        <div className="confirmation-modal-actions">
          <button type="button" className="btn btn-sakura" disabled={busy} onClick={onConfirm}>{busy ? 'Сохраняем…' : 'Подтвердить и сохранить'}</button>
          <button ref={cancelButtonRef} type="button" className="btn btn-ghost" disabled={busy} onClick={onCancel}>Отмена</button>
        </div>
      </div>
    </div>,
    document.body,
  )
}
