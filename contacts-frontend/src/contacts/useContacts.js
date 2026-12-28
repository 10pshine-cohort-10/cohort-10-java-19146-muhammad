import { useEffect, useState } from 'react'
import { api } from '../api/client'

const PAGE_SIZE = 20
const SEARCH_DELAY = 300

/** Loads one page of contacts. The old page stays in `data` while the next one is loading. */
export function useContacts(searchText) {
  const [request, setRequest] = useState({ search: '', page: 0 })
  const [result, setResult] = useState({})

  // wait until the user stops typing, not one request per letter
  useEffect(() => {
    const search = searchText.trim()
    const timer = setTimeout(
      () => setRequest((current) => (current.search === search ? current : { search, page: 0 })),
      SEARCH_DELAY,
    )
    return () => clearTimeout(timer)
  }, [searchText])

  useEffect(() => {
    let ignore = false

    api(`/api/contacts?${new URLSearchParams({ ...request, size: PAGE_SIZE })}`).then(
      (data) => {
        if (ignore) return
        // the last contact of the last page was deleted, so go back to a page that exists
        const lastPage = Math.max(data.page.totalPages - 1, 0)
        if (request.page > lastPage) setRequest({ ...request, page: lastPage })
        else setResult({ request, data })
      },
      (error) => {
        if (!ignore) setResult({ request, error })
      },
    )

    return () => {
      ignore = true
    }
  }, [request])

  return {
    data: result.data,
    error: result.error,
    loading: result.request !== request,
    search: request.search,
    setPage: (page) => setRequest((current) => ({ ...current, page })),
    reload: () => setRequest((current) => ({ ...current })),
  }
}
