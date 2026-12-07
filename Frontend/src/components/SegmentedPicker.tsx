interface SegmentedPickerProps<T> {
  label: string
  options: readonly T[]
  value: T
  onChange: (value: T) => void
  formatOption: (option: T) => string
}

export default function SegmentedPicker<T extends string | number>({ label, options, value, onChange, formatOption }: SegmentedPickerProps<T>) {
  return (
    <div className="segmented" role="group" aria-label={label}>
      {options.map((option) => (
        <button
          key={option}
          type="button"
          aria-pressed={option === value}
          onClick={() => onChange(option)}
        >
          {formatOption(option)}
        </button>
      ))}
    </div>
  )
}
