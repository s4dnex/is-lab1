// Types of the REST API, written after doc/api (the OpenAPI description).

export const DIFFICULTIES = ['VERY_EASY', 'IMPOSSIBLE', 'INSANE', 'HOPELESS', 'TERRIBLE'] as const
export type Difficulty = typeof DIFFICULTIES[number]

export const COLORS = ['GREEN', 'RED', 'BLACK', 'YELLOW', 'ORANGE'] as const
export type Color = typeof COLORS[number]

export interface Coordinates {
  id: number
  x: number
  y: number
}

export interface Discipline {
  id: number
  name: string
  selfStudyHours: number
  labsCount: number | null
}

export interface Location {
  id: number
  x: number
  y: number
  z: number
  name: string
}

export interface Person {
  id: number
  name: string
  eyeColor: Color
  hairColor: Color
  location: Location | null
  birthday: string
  weight: number
  passportID: string | null
}

export interface LabWork {
  id: number
  name: string
  coordinates: Coordinates
  creationDate: string
  description: string | null
  difficulty: Difficulty | null
  discipline: Discipline | null
  minimalPoint: number
  author: Person
}

export interface Page<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

export type EntityType = 'LABWORK' | 'COORDINATES' | 'DISCIPLINE' | 'PERSON' | 'LOCATION'

export interface ChangeEvent {
  entity: EntityType
  action: 'CREATED' | 'UPDATED' | 'DELETED'
  id: number
  /** The object as it is after the change; null for a deletion. */
  data: LabWork | Coordinates | Discipline | Person | Location | null
}

export interface Problem {
  title: string
  status: number
  detail?: string
  errors?: { field: string, message: string }[]
}
