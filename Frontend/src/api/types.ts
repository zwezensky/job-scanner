// MAPPING RULES (Java -> TypeScript)
//   int, long, Integer           -> number
//   boolean                      -> boolean
//   String                       -> string
//   Instant                      -> string   (Jackson sends ISO-8601 text, e.g. "2026-11-25T18:00:00Z")
//   List<String>                 -> string[]
//   List<List<String>>           -> string[][]
//   enum                         -> a union of string literals: 'A' | 'B'
//                                   (not a TypeScript enum: this project's tsconfig sets
//                                   erasableSyntaxOnly, which rejects enums because they
//                                   generate runtime code)
//   anything that can be null    -> add | null, e.g. number | null
//
// Records become interfaces. "export" makes each one importable from api.ts and the pages.

export type JobStatus = 'NEW' | 'SENT'
export type ScoringStatus = 'UNSCORED' | 'SCORED' | 'NEEDS_REVIEW'
export type BoardType = 'GREENHOUSE' | 'LEVER'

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
  status: JobStatus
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
  digestMaxJobs: number
  digestMinScore: number
}
