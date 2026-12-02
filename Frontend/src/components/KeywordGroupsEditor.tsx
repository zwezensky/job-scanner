import { useState } from 'react'
import WordListInput from './WordListInput.tsx'

interface KeywordGroupsEditorProps {
  groups: string[][]
  onChange: (groups: string[][]) => void
}

export default function KeywordGroupsEditor({ groups, onChange }: KeywordGroupsEditorProps) {
  const [groupKeys, setGroupKeys] = useState(() => groups.map((_, index) => index))
  const [nextKey, setNextKey] = useState(groups.length)

  function updateGroup(index: number, words: string[]) {
    onChange(groups.map((group, groupIndex) => (groupIndex === index ? words : group)))
  }

  function addGroup() {
    onChange([...groups, []])
    setGroupKeys([...groupKeys, nextKey])
    setNextKey(nextKey + 1)
  }

  function removeGroup(index: number) {
    onChange(groups.filter((_, groupIndex) => groupIndex !== index))
    setGroupKeys(groupKeys.filter((_, keyIndex) => keyIndex !== index))
  }

  return (
    <div className="keyword-groups">
      <span>Required keywords: a job needs a word from every group</span>
      {groups.map((group, index) => (
        <div key={groupKeys[index]} className="keyword-group">
          <WordListInput
            label={`Group ${index + 1}`}
            words={group}
            onChange={(words) => updateGroup(index, words)}
          />
          <button type="button" onClick={() => removeGroup(index)}>
            Remove
          </button>
        </div>
      ))}
      <div>
        <button type="button" onClick={addGroup}>
          Add group
        </button>
      </div>
    </div>
  )
}
