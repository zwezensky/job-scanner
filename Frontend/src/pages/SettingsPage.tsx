import { useState, type SubmitEvent } from 'react'
import { useSaveSettings, useSettings } from '../api/queries.ts'
import type { Settings } from '../api/types.ts'
import KeywordGroupsEditor from '../components/KeywordGroupsEditor.tsx'
import WordListInput from '../components/WordListInput.tsx'

export default function SettingsPage() {
  const settings = useSettings()

  return (
    <>
      <h1>Settings</h1>
      <p>Changes apply from the next run. Jobs already found aren't filtered again.</p>

      {settings.isPending && <p>Loading the settings…</p>}
      {settings.isError && <p role="alert">Couldn't load the settings: {settings.error.message}</p>}
      {settings.data && <SettingsForm savedSettings={settings.data} />}
    </>
  )
}

interface SettingsFormProps {
  savedSettings: Settings
}

function SettingsForm({ savedSettings }: SettingsFormProps) {
  const [settings, setSettings] = useState<Settings>(savedSettings)
  const saveSettings = useSaveSettings()

  function updateSetting<K extends keyof Settings>(key: K, value: Settings[K]) {
    setSettings((prevSettings: Settings) => ({ ...prevSettings, [key]: value }))
  }

  const hasChanges = JSON.stringify(settings) !== JSON.stringify(savedSettings)
  const validationError = validate(settings)
  const canSave = hasChanges && validationError === null && !saveSettings.isPending

  function handleSubmit(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!canSave) {
      return
    }
    saveSettings.mutate(settings)
  }

  return (
    <form className="settings-form" onSubmit={handleSubmit}>
      <fieldset>
        <legend>Filters</legend>
        <NumberField
          label="Maximum job age (hours)"
          value={settings.maxAgeHours}
          onChange={(value) => updateSetting('maxAgeHours', value)}
        />
        <WordListInput
          label="Title keywords (a title needs one)"
          words={settings.titleKeywords}
          onChange={(words) => updateSetting('titleKeywords', words)}
        />
        <WordListInput
          label="Excluded title words"
          words={settings.excludedTitleWords}
          onChange={(words) => updateSetting('excludedTitleWords', words)}
        />
        <KeywordGroupsEditor
          groups={settings.requiredKeywordGroups}
          onChange={(groups) => updateSetting('requiredKeywordGroups', groups)}
        />
        <WordListInput
          label="Remote countries"
          words={settings.remoteCountries}
          onChange={(words) => updateSetting('remoteCountries', words)}
        />
        <WordListInput
          label="Local locations (hybrid or on-site)"
          words={settings.localLocations}
          onChange={(words) => updateSetting('localLocations', words)}
        />
        <WordListInput
          label="Excluded locations"
          words={settings.excludedLocations}
          onChange={(words) => updateSetting('excludedLocations', words)}
        />
        <NumberField
          label="Pay floor (yearly, USD)"
          value={settings.payFloor}
          onChange={(value) => updateSetting('payFloor', value)}
        />
      </fieldset>

      <fieldset>
        <legend>Digest</legend>
        <label className="field">
          Email address
          <input
            type="email"
            value={settings.digestTo ?? ''}
            onChange={(event) => updateSetting('digestTo', event.target.value === '' ? null : event.target.value)}
          />
        </label>
        <NumberField
          label="Minimum score (0–100)"
          value={settings.digestMinScore}
          onChange={(value) => updateSetting('digestMinScore', value)}
        />
      </fieldset>

      <div>
        <button type="submit" disabled={!canSave}>
          {saveSettings.isPending ? 'Saving…' : 'Save'}
        </button>
      </div>

      {hasChanges && validationError && <p role="alert">{validationError}</p>}
      {saveSettings.isError && <p role="alert">Couldn't save the settings: {saveSettings.error.message}</p>}
      {saveSettings.isSuccess && !hasChanges && <p>Saved.</p>}
    </form>
  )
}

interface NumberFieldProps {
  label: string
  value: number
  onChange: (value: number) => void
}

function NumberField({ label, value, onChange }: NumberFieldProps) {
  return (
    <label className="field">
      {label}
      <input
        type="number"
        value={Number.isNaN(value) ? '' : value}
        onChange={(event) => onChange(event.target.valueAsNumber)}
      />
    </label>
  )
}

function validate(settings: Settings): string | null {
  if (!isWholeNumberAtLeast(settings.maxAgeHours, 1)) {
    return 'The maximum job age must be a whole number of hours, at least 1.'
  }
  if (!isWholeNumberAtLeast(settings.payFloor, 0)) {
    return 'The pay floor must be a whole number, 0 or more.'
  }
  if (settings.requiredKeywordGroups.some((group) => group.length === 0)) {
    return 'Each required keyword group needs at least one word. Remove empty groups.'
  }
  if (settings.digestTo !== null && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(settings.digestTo.trim())) {
    return 'Enter a valid email address, or leave it empty.'
  }
  if (!isWholeNumberAtLeast(settings.digestMinScore, 0) || settings.digestMinScore > 100) {
    return 'The minimum score must be a whole number from 0 to 100.'
  }
  return null
}

function isWholeNumberAtLeast(value: number, minimum: number): boolean {
  return Number.isInteger(value) && value >= minimum
}
