import { useState, type SubmitEvent } from 'react'
import { useProfile, useSaveProfile } from '../api/queries.ts'

export default function ProfilePage() {
  const profile = useProfile()

  return (
    <>
      <h1>Profile</h1>
      <p>Claude scores every job against this text. Without one, jobs stay unscored.</p>

      {profile.isPending && <p>Loading the profile…</p>}
      {profile.isError && <p role="alert">Couldn't load the profile: {profile.error.message}</p>}
      {profile.data !== undefined && <ProfileForm savedText={profile.data} />}
    </>
  )
}

interface ProfileFormProps {
  savedText: string
}

function ProfileForm({ savedText }: ProfileFormProps) {
  const [text, setText] = useState(savedText)
  const saveProfile = useSaveProfile()

  const hasChanges = text.trim() !== savedText
  const isBlank = text.trim().length === 0
  const canSave = hasChanges && !isBlank && !saveProfile.isPending

  function handleSubmit(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!canSave) {
      return
    }

    saveProfile.mutate(text)
  }

  return (
    <form className="profile-form" onSubmit={handleSubmit}>
      <textarea rows={24} value={text} onChange={(event) => setText(event.target.value)} />

      <div>
        <button type="submit" disabled={!canSave}>
          {saveProfile.isPending ? 'Saving...' : 'Save'}
        </button>
      </div>

      {saveProfile.isError && <p role="alert">Couldn't save the profile: {saveProfile.error.message}</p>}
      {saveProfile.isSuccess && !hasChanges && <p>Saved.</p>}
    </form>
  )
}
