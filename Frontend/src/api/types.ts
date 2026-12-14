export type ApplicationStatus = 'APPLIED' | 'REJECTED'
export type ScoringStatus = 'UNSCORED' | 'SCORED' | 'NEEDS_REVIEW'
export type BoardType = 'GREENHOUSE' | 'LEVER' | 'ASHBY'
export type RunTrigger = 'SCHEDULED' | 'MANUAL'

export interface ScoringSummary {
  scored: number
  needsReview: number
  leftUnscored: number
}

export interface RunResult {
  fetched: number
  matched: number
  saved: number
  skipped: number
  scoring: ScoringSummary
  emailSent: boolean
  emailedJobs: number
}

export interface PipelineRun {
  finishedAt: string
  triggeredBy: RunTrigger
  emailSent: boolean
  emailedJobs: number
  hirebaseQuotaRemaining: number | null
}

export interface WatchlistCompany {
  id: number
  boardType: BoardType
  boardSlug: string
  companyName: string
}

export interface NewWatchlistCompany {
  boardType: BoardType
  boardSlug: string
  companyName: string
}

export interface JobResult {
  id: number
  company: string
  title: string
  location: string | null
  remote: boolean
  payRange: string
  postedAt: string | null
  url: string
  scoringStatus: ScoringStatus
  score: number | null
  fit: string | null
  watch: string | null
  excludeReason: string | null
  saved: boolean
  seen: boolean
  notes: string | null
  applicationStatus: ApplicationStatus | null
  appliedAt: string | null
}

export interface Settings {
  maxAgeHours: number
  titleKeywords: string[]
  excludedTitleWords: string[]
  requiredKeywordGroups: string[][]
  remoteCountries: string[]
  localLocations: string[]
  excludedLocations: string[]
  payFloor: number
  digestTo: string | null
  digestMinScore: number
}
