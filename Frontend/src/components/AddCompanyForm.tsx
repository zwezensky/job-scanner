import { useState, type SubmitEvent } from 'react'
import { useAddWatchlistCompany } from '../api/queries.ts'
import type { BoardType, NewWatchlistCompany, WatchlistCompany } from '../api/types.ts'
import { BOARD_LABELS } from './boardLabels.ts'

interface AddCompanyFormProps {
  companies: WatchlistCompany[]
}

export default function AddCompanyForm({ companies }: AddCompanyFormProps) {
  const [boardType, setBoardType] = useState<BoardType>('GREENHOUSE')
  const [companyName, setCompanyName] = useState('')
  const [boardSlug, setBoardSlug] = useState('')
  const [error, setError] = useState<string | null>(null)
  const addCompany = useAddWatchlistCompany()

  function handleSubmit(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault()

    const newCompany = {
      boardType,
      companyName: companyName.trim(),
      boardSlug: boardSlug.trim().toLowerCase(),
    }

    const validationError = validate(newCompany, companies)
    setError(validationError)
    if (validationError !== null) {
      return
    }

    addCompany.mutate(newCompany, {
      onSuccess: () => {
        setCompanyName('')
        setBoardSlug('')
      },
    })
  }

  return (
    <>
      <form className="add-company-form" onSubmit={handleSubmit}>
        <label className="field">
          Board
          <select value={boardType} onChange={(event) => setBoardType(event.target.value as BoardType)}>
            {Object.entries(BOARD_LABELS).map(([value, label]) => (
              <option key={value} value={value}>
                {label}
              </option>
            ))}
          </select>
        </label>

        <label className="field">
          Company name
          <input maxLength={200} value={companyName} onChange={(event) => setCompanyName(event.target.value)} />
        </label>

        <label className="field">
          Board slug
          <input maxLength={100} value={boardSlug} onChange={(event) => setBoardSlug(event.target.value)} />
        </label>

        <button type="submit" disabled={addCompany.isPending}>
          {addCompany.isPending ? 'Adding…' : 'Add company'}
        </button>
      </form>

      {error && <p role="alert">{error}</p>}
      {addCompany.isError && <p role="alert">Couldn't add the company: {addCompany.error.message}</p>}
    </>
  )
}

function validate(newCompany: NewWatchlistCompany, companies: WatchlistCompany[]): string | null {
  if (newCompany.companyName.length === 0) {
    return 'Enter a company name.'
  }
  if (!/^[a-z0-9_-]+$/.test(newCompany.boardSlug)) {
    return 'The board slug can only contain letters, digits, - and _.'
  }
  if (companies.some((company) => company.boardType === newCompany.boardType && company.boardSlug === newCompany.boardSlug)) {
    return 'That board is already on the watchlist.'
  }
  return null
}
