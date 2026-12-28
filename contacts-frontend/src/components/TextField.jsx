import { useId, useState } from 'react'

export default function TextField({ label, type = 'text', error, hint, onChange, ...props }) {
  const id = useId()
  const [revealed, setRevealed] = useState(false)
  const isPassword = type === 'password'
  const message = error ?? hint

  return (
    <div>
      <label htmlFor={id} className="mb-1 block text-sm font-semibold">
        {label}
      </label>
      <div className="relative">
        <input
          id={id}
          type={isPassword && revealed ? 'text' : type}
          aria-invalid={Boolean(error)}
          aria-describedby={message ? `${id}-message` : undefined}
          onChange={(event) => onChange(event.target.value)}
          className={`h-11 w-full rounded-sm border border-field-rule bg-paper px-3 hover:border-ink aria-invalid:border-danger disabled:cursor-not-allowed disabled:opacity-55 ${isPassword ? 'pr-16' : ''}`}
          {...props}
        />
        {isPassword && (
          <button
            type="button"
            aria-label={revealed ? 'Hide password' : 'Show password'}
            onClick={() => setRevealed(!revealed)}
            className="absolute inset-y-0 right-0 cursor-pointer rounded-sm px-3 text-sm font-semibold text-accent hover:text-accent-deep active:text-ink"
          >
            {revealed ? 'Hide' : 'Show'}
          </button>
        )}
      </div>
      {/* always takes one line, so the form doesn't jump when an error shows up */}
      <p id={`${id}-message`} className={`mt-1 min-h-5 text-sm ${error ? 'text-danger' : 'text-ink-soft'}`}>
        {message}
      </p>
    </div>
  )
}
