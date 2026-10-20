import type { Page, Problem } from '~/types/api'

/**
 * A failed request. `fields` holds the messages of a validation failure by field name,
 * so that a form can show each message next to its field.
 */
export class ApiError extends Error {
  constructor(
    readonly status: number,
    message: string,
    readonly fields: Record<string, string> = {},
  ) {
    super(message)
  }
}

interface RequestOptions {
  method?: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE'
  query?: Record<string, string | number>
  body?: Record<string, unknown>
}

export function useApi() {
  const baseURL = useRuntimeConfig().public.apiBase

  async function api<T>(path: string, options: RequestOptions = {}): Promise<T> {
    try {
      return await $fetch<T>(path, { baseURL, ...options })
    }
    catch (error) {
      throw toApiError(error)
    }
  }

  /** Loads every page of a collection, e.g. to fill a select with existing objects. */
  async function fetchAll<T>(path: string): Promise<T[]> {
    const items: T[] = []
    for (let page = 0; ; page++) {
      const response = await api<Page<T>>(path, { query: { page, size: 100 } })
      items.push(...response.content)
      if (page + 1 >= response.totalPages) {
        return items
      }
    }
  }

  return { api, fetchAll }
}

/** The server reports errors as problem details (RFC 9457). */
function toApiError(error: unknown): ApiError {
  const problem = (error as { data?: Problem }).data
  if (!problem?.status) {
    return new ApiError(0, 'The server is not reachable')
  }
  const fields: Record<string, string> = {}
  for (const { field, message } of problem.errors ?? []) {
    fields[field] = message
  }
  return new ApiError(problem.status, problem.detail ?? problem.title, fields)
}
