import { Check, ChevronDown } from 'lucide-react'
import { useEffect, useRef, useState, type KeyboardEvent } from 'react'

export interface SelectOption<T extends string = string> {
  value: T
  label: string
  disabled?: boolean
}

interface CustomSelectProps<T extends string> {
  id: string
  value: T
  options: SelectOption<T>[]
  onChange: (value: T) => void
  ariaLabel?: string
  required?: boolean
}

export default function CustomSelect<T extends string>({ id, value, options, onChange, ariaLabel, required }: CustomSelectProps<T>) {
  const [open, setOpen] = useState(false)
  const selectedIndex = Math.max(0, options.findIndex(option => option.value === value))
  const [activeIndex, setActiveIndex] = useState(selectedIndex)
  const rootRef = useRef<HTMLDivElement | null>(null)
  const triggerRef = useRef<HTMLButtonElement | null>(null)
  const selected = options[selectedIndex]

  useEffect(() => {
    if (!open) return
    const close = (event: PointerEvent) => {
      if (!rootRef.current?.contains(event.target as Node)) setOpen(false)
    }
    document.addEventListener('pointerdown', close)
    return () => document.removeEventListener('pointerdown', close)
  }, [open])

  const openMenu = () => {
    setActiveIndex(selectedIndex)
    setOpen(true)
  }

  const move = (direction: 1 | -1) => {
    let next = activeIndex
    for (let attempt = 0; attempt < options.length; attempt += 1) {
      next = (next + direction + options.length) % options.length
      if (!options[next].disabled) break
    }
    setActiveIndex(next)
  }

  const choose = (index: number) => {
    const option = options[index]
    if (!option || option.disabled) return
    onChange(option.value)
    setActiveIndex(index)
    setOpen(false)
    triggerRef.current?.focus()
  }

  const onKeyDown = (event: KeyboardEvent<HTMLButtonElement>) => {
    if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
      event.preventDefault()
      if (!open) openMenu()
      else move(event.key === 'ArrowDown' ? 1 : -1)
      return
    }
    if (event.key === 'Home' || event.key === 'End') {
      event.preventDefault()
      const available = options.map((option, index) => ({ option, index })).filter(item => !item.option.disabled)
      setActiveIndex(event.key === 'Home' ? available[0]?.index ?? 0 : available.at(-1)?.index ?? 0)
      if (!open) setOpen(true)
      return
    }
    if (event.key === 'Enter' || event.key === ' ') {
      event.preventDefault()
      if (open) choose(activeIndex)
      else openMenu()
      return
    }
    if (event.key === 'Escape' && open) {
      event.preventDefault()
      setOpen(false)
    }
  }

  return <div ref={rootRef} className={`custom-select ${open ? 'is-open' : ''}`}>
    <button
      ref={triggerRef}
      id={id}
      type="button"
      className="form-select custom-select-trigger"
      aria-label={ariaLabel}
      aria-haspopup="listbox"
      aria-expanded={open}
      aria-controls={`${id}-options`}
      aria-activedescendant={open ? `${id}-option-${activeIndex}` : undefined}
      aria-required={required}
      onClick={() => open ? setOpen(false) : openMenu()}
      onKeyDown={onKeyDown}
    >
      <span>{selected?.label ?? 'Выберите значение'}</span>
      <ChevronDown size={18} aria-hidden="true" />
    </button>
    {open && <div id={`${id}-options`} className="custom-select-menu" role="listbox" aria-labelledby={id}>
      {options.map((option, index) => <button
        id={`${id}-option-${index}`}
        key={option.value}
        type="button"
        role="option"
        tabIndex={-1}
        className={`custom-select-option ${index === activeIndex ? 'is-active' : ''} ${option.value === value ? 'is-selected' : ''}`}
        aria-selected={option.value === value}
        disabled={option.disabled}
        onPointerEnter={() => { if (!option.disabled) setActiveIndex(index) }}
        onClick={() => choose(index)}
      >
        <span>{option.label}</span>
        {option.value === value && <Check size={16} aria-hidden="true" />}
      </button>)}
    </div>}
  </div>
}
