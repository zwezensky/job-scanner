import { useEffect, useRef } from 'react'
import { useJobDescription } from '../api/queries.ts'
import type { JobResult } from '../api/types.ts'

interface JobDescriptionDrawerProps {
  job: JobResult
  onClose: () => void
}

export default function JobDescriptionDrawer({ job, onClose }: JobDescriptionDrawerProps) {
  const dialogRef = useRef<HTMLDialogElement>(null)
  const description = useJobDescription(job.id)

  useEffect(() => {
    const dialog = dialogRef.current
    if (dialog && !dialog.open) {
      dialog.showModal()
    }
  }, [])

  return (
    <dialog ref={dialogRef} className="drawer" aria-labelledby="job-description-title" onClose={onClose}>
      <button type="button" onClick={() => dialogRef.current?.close()}>Close</button>
      <h2 id="job-description-title">{job.title}</h2>
      <p>{job.company}</p>
      {description.isPending && <p>Loading description…</p>}
      {description.isError && <p role="alert">Couldn't load the description: {description.error.message}</p>}
      {description.isSuccess && <p className="job-description">{description.data ?? 'No description was saved for this job.'}</p>}
    </dialog>
  )
}
