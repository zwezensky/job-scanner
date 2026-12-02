import { useState } from 'react'

interface WordListInputProps {
  label: string
  words: string[]
  onChange: (words: string[]) => void
}

export default function WordListInput({ label, words, onChange }: WordListInputProps) {
  const [text, setText] = useState(words.join(', '))

  function handleChange(newText: string) {
    setText(newText)
    onChange(toWords(newText))
  }

  return (
    <label className="field">
      {label}
      <input value={text} onChange={(event) => handleChange(event.target.value)} />
    </label>
  )
}

function toWords(text: string): string[] {
  return text
    .split(',')
    .map((word) => word.trim())
    .filter((word) => word !== '')
}
