import { useDeleteWatchlistCompany, useWatchlist } from '../api/queries.ts'
import type { WatchlistCompany } from '../api/types.ts'
import AddCompanyForm from '../components/AddCompanyForm.tsx'
import WatchlistTable from '../components/WatchlistTable.tsx'

export default function WatchlistPage() {
  const watchlist = useWatchlist()
  const deleteCompany = useDeleteWatchlistCompany()

  function handleRemove(company: WatchlistCompany) {
    if (window.confirm(`Would you like to remove ${company.companyName} from your watchlist?`)) {
      deleteCompany.mutate(company.id)
    }
  }

  return (
    <>
      <h1>Watchlist</h1>

      {watchlist.isPending && <p>Loading the watchlist…</p>}
      {watchlist.isError && <p role="alert">Couldn't load the watchlist: {watchlist.error.message}</p>}
      {watchlist.data && (
        <>
          <AddCompanyForm companies={watchlist.data} />
          {watchlist.data.length === 0 && <p>No companies yet. Add one above.</p>}
          {watchlist.data.length > 0 && (
            <WatchlistTable companies={watchlist.data} onRemove={handleRemove} isRemoving={deleteCompany.isPending} />
          )}
        </>
      )}

      {deleteCompany.isError && <p role="alert">Couldn't remove the company: {deleteCompany.error.message}</p>}
    </>
  )
}
