import type { WatchlistCompany } from '../api/types.ts'
import { BOARD_LABELS } from './boardLabels.ts'

interface WatchlistTableProps {
  companies: WatchlistCompany[]
  onRemove: (company: WatchlistCompany) => void
  isRemoving: boolean
}

export default function WatchlistTable({ companies, onRemove, isRemoving }: WatchlistTableProps) {
  return (
    <table className="data-table watchlist-table">
      <thead>
        <tr>
          <th>Company</th>
          <th>Board</th>
          <th>Slug</th>
          <th>Actions</th>
        </tr>
      </thead>
      <tbody>
        {companies.map((company) => (
          <tr key={company.id}>
            <td>{company.companyName}</td>
            <td>{BOARD_LABELS[company.boardType]}</td>
            <td>{company.boardSlug}</td>
            <td>
              <button
                type="button"
                aria-label={`Remove ${company.companyName}`}
                onClick={() => onRemove(company)}
                disabled={isRemoving}
              >
                Remove
              </button>
            </td>
          </tr>
        ))}
      </tbody>
    </table>
  )
}
