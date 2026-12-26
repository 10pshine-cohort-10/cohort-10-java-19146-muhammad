import TextField from './TextField'

const options = [
  { type: 'email', label: 'Email', fieldLabel: 'Email address', inputType: 'email', autoComplete: 'email' },
  { type: 'phone', label: 'Phone', fieldLabel: 'Phone number', inputType: 'tel', autoComplete: 'tel' },
]

/** The Email/Phone toggle with its input. Both values are kept, so switching back and forth loses nothing. */
export default function IdentifierField({ legend, values, errors, onChange }) {
  const selected = options.find((option) => option.type === values.identifierType)

  return (
    <fieldset>
      <legend className="mb-1 text-sm font-semibold">{legend}</legend>
      <div className="mb-3 grid grid-cols-2 rounded-sm border border-field-rule">
        {options.map(({ type, label }) => (
          <label
            key={type}
            className="relative flex h-11 cursor-pointer items-center justify-center font-semibold text-ink-soft hover:text-ink has-checked:bg-paper-deep has-checked:text-ink has-focus-visible:outline-2 has-focus-visible:outline-offset-2 has-focus-visible:outline-accent"
          >
            <input
              type="radio"
              name="identifierType"
              value={type}
              checked={type === selected.type}
              onChange={() => onChange('identifierType', type)}
              className="absolute inset-0 cursor-pointer opacity-0"
            />
            {label}
          </label>
        ))}
      </div>
      <TextField
        key={selected.type}
        required
        label={selected.fieldLabel}
        name={selected.type}
        type={selected.inputType}
        autoComplete={selected.autoComplete}
        value={values[selected.type]}
        error={errors[selected.type]}
        onChange={(value) => onChange(selected.type, value)}
      />
    </fieldset>
  )
}
