import { useId, useRef, useState } from 'react'
import Button from '../components/Button'
import TextField from '../components/TextField'

const MAX_ROWS = 10 // same as the backend

/** The list of phones or emails in the contact form, each one with its label. */
export default function EntryFields({
  legend,
  list,
  field,
  fieldLabel,
  inputType,
  addLabel,
  suggestions,
  rows,
  errors,
  createRow,
  onChange,
}) {
  const suggestionsId = useId()
  const groupRef = useRef(null)
  const [addedKey, setAddedKey] = useState(null)

  const updateRow = (index, property, value, errorName) =>
    onChange(
      list,
      rows.map((row, i) => (i === index ? { ...row, [property]: value } : row)),
      errorName,
    )

  const addRow = () => {
    const row = createRow()
    setAddedKey(row.key)
    onChange(list, [...rows, row], `${list}[${rows.length}]`)
  }

  const removeRow = (index) => {
    // this row is about to disappear, so move the focus to another one (every row has two inputs)
    groupRef.current.querySelectorAll('input')[index === 0 ? 2 : 0].focus()
    onChange(
      list,
      rows.filter((_, i) => i !== index),
    )
  }

  return (
    <fieldset ref={groupRef} className="mb-5 min-w-0">
      <legend className="mb-3 w-full border-b border-rule pb-1 font-display text-lg font-semibold">{legend}</legend>
      <datalist id={suggestionsId}>
        {suggestions.map((suggestion) => (
          <option key={suggestion} value={suggestion} />
        ))}
      </datalist>

      {rows.map((row, index) => {
        const labelName = `${list}[${index}].label`
        const valueName = `${list}[${index}].${field}`
        const rowName = `${fieldLabel.toLowerCase()} ${index + 1}`
        return (
          <div key={row.key} className="grid gap-x-3 sm:grid-cols-[minmax(0,2fr)_minmax(0,3fr)]">
            <TextField
              required
              label="Label"
              name={labelName}
              list={suggestionsId}
              autoComplete="off"
              value={row.label}
              error={errors[labelName]}
              onChange={(value) => updateRow(index, 'label', value, labelName)}
            />
            <TextField
              required
              label={fieldLabel}
              name={valueName}
              type={inputType}
              autoComplete="off"
              autoFocus={row.key === addedKey}
              value={row.value}
              error={errors[valueName]}
              onChange={(value) => updateRow(index, 'value', value, valueName)}
            />
            {rows.length > 1 && (
              <button
                type="button"
                aria-label={`Remove ${row.value || rowName}`}
                onClick={() => removeRow(index)}
                className="-mt-3 mb-2 h-11 cursor-pointer justify-self-end rounded-sm px-2 text-sm font-semibold text-danger underline-offset-4 hover:underline active:text-danger-deep sm:col-span-2"
              >
                Remove
              </button>
            )}
          </div>
        )
      })}

      {rows.length < MAX_ROWS && (
        <Button variant="quiet" onClick={addRow}>
          {addLabel}
        </Button>
      )}
    </fieldset>
  )
}
