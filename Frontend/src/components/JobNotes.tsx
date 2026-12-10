import { type FormEvent, type KeyboardEvent, useState } from 'react'

const NOTES_MAX_LENGTH = 255

interface JobNotesProps {
  notes: string | null
  onSave: (notes: string | null) => void
}

export default function JobNotes({ notes, onSave }: JobNotesProps) {
  const [isEditing, setIsEditing] = useState(false)
  const [draft, setDraft] = useState('')

  function startEditing() {
    setDraft(notes ?? '')
    setIsEditing(true)
  }

  function handleSubmit(event: FormEvent) {
    event.preventDefault()
    const trimmed = draft.trim()
    const newNotes = trimmed === '' ? null : trimmed
    if (newNotes !== notes) {
      onSave(newNotes)
    }
    setIsEditing(false)
  }

  function handleKeyDown(event: KeyboardEvent) {
    if (event.key === 'Escape') {
      setIsEditing(false)
    }
  }

  if (isEditing) {
    return (
      <form className="job-notes" onSubmit={handleSubmit}>
        <input
          type="text"
          aria-label="Note"
          value={draft}
          maxLength={NOTES_MAX_LENGTH}
          autoFocus
          onChange={(event) => setDraft(event.target.value)}
          onKeyDown={handleKeyDown}
        />
        <span className="job-notes-count">{draft.length} / {NOTES_MAX_LENGTH}</span>
        <button type="submit">Save</button>
        <button type="button" onClick={() => setIsEditing(false)}>Cancel</button>
      </form>
    )
  }

  if (notes === null) {
    return (
      <p>
        <button type="button" className="link-button" onClick={startEditing}>Add note</button>
      </p>
    )
  }

  return (
    <p>
      Note: {notes}{' '}
      <button type="button" className="link-button" onClick={startEditing}>Edit</button>
    </p>
  )
}
