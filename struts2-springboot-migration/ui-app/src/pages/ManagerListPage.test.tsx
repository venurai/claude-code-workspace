import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import { http, HttpResponse } from 'msw'
import { beforeEach, describe, expect, it } from 'vitest'
import { ToastProvider } from '../components/toast/ToastProvider'
import { server } from '../test/server'
import { ManagerListPage } from './ManagerListPage'

// Matches the list URL whatever base URL the test environment gives the API client.
const LIST_URL = '*/managers'

const MANAGER = {
  id: 7,
  cpr: 123456789,
  name: 'Hasan Ali Khan',
  age: 40,
  email: 'hasan@example.test',
  gender: 'M',
  mobile: 33333333,
  salary: 900,
  degree: 2,
  allowance: 150,
  active: true,
  address: { id: 3, building: 1, road: 2, block: 3, city: 'Dhaka', active: true },
  creationDate: '2026-01-01T10:00:00',
  creationUser: 'Test',
  updateDate: '2026-01-02T10:00:00',
  updateUser: 'Test',
}

/** Every GET /managers request the page made, in order. */
let requests: URL[] = []

/** Returns one manager and 25 rows in total, with paging derived from the query like the real API. */
function listHandler() {
  return http.get(LIST_URL, ({ request }) => {
    const url = new URL(request.url)
    requests.push(url)
    const pageNo = Number(url.searchParams.get('pageNo') ?? 1)
    const rowCount = Number(url.searchParams.get('rowCount') ?? 10)
    const totalRows = 25
    return HttpResponse.json({
      managers: [MANAGER],
      pageNo,
      pageCount: Math.ceil(totalRows / rowCount),
      rowCount,
      totalRows,
    })
  })
}

function renderPage() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  return render(
    <QueryClientProvider client={client}>
      <ToastProvider>
        <ManagerListPage />
      </ToastProvider>
    </QueryClientProvider>,
  )
}

function lastRequest(): URL {
  const url = requests.at(-1)
  if (!url) throw new Error('no request was made')
  return url
}

/** Sorted names of the query parameters present in a request. */
function paramNames(url: URL): string[] {
  const names: string[] = []
  url.searchParams.forEach((_value, key) => names.push(key))
  return names.sort()
}

/** The native select element for a field. Found by its name, because the label is not linked to it (see ManagerListPage). */
function selectField(name: string): HTMLSelectElement {
  const element = document.querySelector<HTMLSelectElement>(`select[name="${name}"]`)
  if (!element) throw new Error(`no select named ${name}`)
  return element
}

function search() {
  fireEvent.click(screen.getByRole('button', { name: 'Search' }))
}

beforeEach(() => {
  requests = []
  server.use(listHandler())
})

describe('ManagerListPage', () => {
  it('shows the legacy list columns and the manager row on first load', async () => {
    renderPage()

    expect(await screen.findByText('Hasan Ali Khan')).toBeTruthy()
    for (const header of ['Address City', 'Creation User', 'Update Date', 'Active']) {
      expect(screen.getByRole('columnheader', { name: header })).toBeTruthy()
    }
    expect(screen.getByRole('cell', { name: 'Dhaka' })).toBeTruthy()
    expect(screen.getByRole('cell', { name: 'Yes' })).toBeTruthy()
  })

  it('shows no edit or add controls (not built yet)', async () => {
    renderPage()
    await screen.findByText('Hasan Ali Khan')

    expect(screen.queryByRole('button', { name: /edit|add/i })).toBeNull()
  })

  it('first load sends only the paging parameters', async () => {
    renderPage()
    await screen.findByText('Hasan Ali Khan')

    expect(paramNames(lastRequest())).toEqual(['pageNo', 'rowCount'])
    expect(lastRequest().searchParams.get('pageNo')).toBe('1')
    expect(lastRequest().searchParams.get('rowCount')).toBe('10')
  })

  it('search omits blank fields and sends the typed values', async () => {
    renderPage()
    await screen.findByText('Hasan Ali Khan')

    fireEvent.change(screen.getByLabelText('Name'), { target: { value: 'Hasan Ali Khan' } })
    fireEvent.change(screen.getByLabelText('Gender'), { target: { value: 'M' } })
    fireEvent.change(screen.getByLabelText('Id'), { target: { value: '   ' } })
    search()

    await waitFor(() => expect(lastRequest().searchParams.get('name')).toBe('Hasan Ali Khan'))
    expect(paramNames(lastRequest())).toEqual(['gender', 'name', 'pageNo', 'rowCount'])
  })

  it('sends a typed 0 for salary as a filter value', async () => {
    renderPage()
    await screen.findByText('Hasan Ali Khan')

    fireEvent.change(screen.getByLabelText('Salary'), { target: { value: '0' } })
    search()

    await waitFor(() => expect(lastRequest().searchParams.get('salary')).toBe('0'))
    expect(lastRequest().searchParams.has('allowance')).toBe(false)
  })

  it('sends a typed 0 for text and integer fields so the server treats it as no filter', async () => {
    renderPage()
    await screen.findByText('Hasan Ali Khan')

    // Name is not used here: any non-empty name must have three tokens (legacy rule), so "0" is blocked there.
    fireEvent.change(screen.getByLabelText('Gender'), { target: { value: '0' } })
    fireEvent.change(screen.getByLabelText('Degree'), { target: { value: '0' } })
    search()

    await waitFor(() => expect(lastRequest().searchParams.get('gender')).toBe('0'))
    expect(lastRequest().searchParams.get('degree')).toBe('0')
  })

  it('Address Active No sends false and the Active option sends nothing', async () => {
    renderPage()
    await screen.findByText('Hasan Ali Khan')

    fireEvent.change(selectField('addressActive'), { target: { value: 'false' } })
    fireEvent.change(selectField('active'), { target: { value: '' } })
    search()

    await waitFor(() => expect(lastRequest().searchParams.get('addressActive')).toBe('false'))
    expect(lastRequest().searchParams.has('active')).toBe(false)
  })

  it('blocks a name with two tokens before any request is sent', async () => {
    renderPage()
    await screen.findByText('Hasan Ali Khan')

    fireEvent.change(screen.getByLabelText('Name'), { target: { value: 'Hasan Ali' } })
    search()

    expect(await screen.findByText('Name should contain three tokens')).toBeTruthy()
    expect(requests).toHaveLength(1)
  })

  it('shows the legacy messages for mobile, cpr and email, and sends nothing', async () => {
    renderPage()
    await screen.findByText('Hasan Ali Khan')

    fireEvent.change(screen.getByLabelText('Mobile'), { target: { value: '1234567' } })
    fireEvent.change(screen.getByLabelText('Cpr'), { target: { value: '12345' } })
    fireEvent.change(screen.getByLabelText('Email'), { target: { value: 'not-an-email' } })
    search()

    expect(await screen.findByText('Mobile should start with 6 or 3')).toBeTruthy()
    expect(screen.getByText('Cpr should contain 9 digits')).toBeTruthy()
    expect(screen.getByText('Email is not valid')).toBeTruthy()
    expect(requests).toHaveLength(1)
  })

  it('mobile starting with 3 but not 8 digits shows the length message', async () => {
    renderPage()
    await screen.findByText('Hasan Ali Khan')

    fireEvent.change(screen.getByLabelText('Mobile'), { target: { value: '3123' } })
    search()

    expect(await screen.findByText('Mobile should contain 8 digits')).toBeTruthy()
  })

  it('numeric fields accept only digits, as the legacy keypress rule does', async () => {
    renderPage()
    await screen.findByText('Hasan Ali Khan')
    const id = screen.getByLabelText('Id')

    expect(fireEvent.keyPress(id, { key: 'a', code: 'KeyA', charCode: 97 })).toBe(false)
    expect(fireEvent.keyPress(id, { key: '5', code: 'Digit5', charCode: 53 })).toBe(true)
  })

  it('Next requests the next page, Last goes to the final page, and Rows resets to page 1', async () => {
    renderPage()
    await screen.findByText('Hasan Ali Khan')
    expect(screen.getByText('Page 1 of 3')).toBeTruthy()

    fireEvent.click(screen.getByRole('button', { name: 'Next' }))
    expect(await screen.findByText('Page 2 of 3')).toBeTruthy()
    expect(lastRequest().searchParams.get('pageNo')).toBe('2')

    fireEvent.click(screen.getByRole('button', { name: 'Last' }))
    expect(await screen.findByText('Page 3 of 3')).toBeTruthy()

    fireEvent.change(selectField('rowCount'), { target: { value: '5' } })
    await waitFor(() => expect(lastRequest().searchParams.get('rowCount')).toBe('5'))
    expect(lastRequest().searchParams.get('pageNo')).toBe('1')
    expect(await screen.findByText('Page 1 of 5')).toBeTruthy()
  })

  it('Search resets the list to page 1', async () => {
    renderPage()
    await screen.findByText('Hasan Ali Khan')
    fireEvent.click(screen.getByRole('button', { name: 'Next' }))
    await screen.findByText('Page 2 of 3')

    search()

    await waitFor(() => expect(lastRequest().searchParams.get('pageNo')).toBe('1'))
    expect(await screen.findByText('Page 1 of 3')).toBeTruthy()
  })

  it('shows the server error message when the list request fails', async () => {
    server.use(
      http.get(LIST_URL, () =>
        HttpResponse.json({ message: 'Some error occur while processing' }, { status: 500 }),
      ),
    )
    renderPage()

    expect(await screen.findByText('Some error occur while processing')).toBeTruthy()
    expect(screen.queryByRole('table')).toBeNull()
  })

  it('shows the empty-table message and zero totals when no manager matches', async () => {
    server.use(
      http.get(LIST_URL, () =>
        HttpResponse.json({ managers: [], pageNo: 1, pageCount: 0, rowCount: 10, totalRows: 0 }),
      ),
    )
    renderPage()

    expect(await screen.findByText('No records found')).toBeTruthy()
    expect(screen.getByText('Total: 0')).toBeTruthy()
    expect(screen.getByText('Page 1 of 0')).toBeTruthy()
  })
})

describe('ManagerListPage activation (F2)', () => {
  /** PATCH requests the page sent, with their parsed bodies. */
  let patches: { url: URL; body: unknown }[] = []

  function patchHandler(respond: () => Response | Promise<Response>) {
    return http.patch('*/managers/:id/active', async ({ request }) => {
      patches.push({ url: new URL(request.url), body: await request.json() })
      return respond()
    })
  }

  function dialog() {
    return screen.getByRole('dialog')
  }

  beforeEach(() => {
    patches = []
  })

  it('deactivates an active manager after confirmation, shows the legacy message, and refreshes the list', async () => {
    server.use(
      patchHandler(() =>
        HttpResponse.json({ id: 7, active: false, message: 'Manger 7 has been deactivated successfully' }),
      ),
    )
    renderPage()
    await screen.findByText('Hasan Ali Khan')
    const listRequestsBefore = requests.length

    fireEvent.click(screen.getByRole('button', { name: 'Deactivate' }))
    expect(within(dialog()).getByText('Deactivate Manager')).toBeTruthy()
    expect(within(dialog()).getByText('Are you sure to deactivate Manager')).toBeTruthy()

    fireEvent.click(within(dialog()).getByRole('button', { name: 'Deactivate' }))

    expect(await screen.findByText('Manger 7 has been deactivated successfully')).toBeTruthy()
    expect(patches).toHaveLength(1)
    expect(patches[0].url.pathname.endsWith('/managers/7/active')).toBe(true)
    expect(patches[0].body).toEqual({ active: false })
    await waitFor(() => expect(requests.length).toBeGreaterThan(listRequestsBefore))
    await waitFor(() => expect(screen.queryByRole('dialog')).toBeNull())
  })

  it('shows the server message when the manager is not found and closes the dialog', async () => {
    server.use(patchHandler(() => HttpResponse.json({ message: 'Manager 7 not found' }, { status: 404 })))
    renderPage()
    await screen.findByText('Hasan Ali Khan')

    fireEvent.click(screen.getByRole('button', { name: 'Deactivate' }))
    fireEvent.click(within(dialog()).getByRole('button', { name: 'Deactivate' }))

    expect(await screen.findByText('Manager 7 not found')).toBeTruthy()
    await waitFor(() => expect(screen.queryByRole('dialog')).toBeNull())
  })

  it('cancelling the dialog sends no request', async () => {
    server.use(patchHandler(() => HttpResponse.json({ id: 7, active: false, message: 'unused' })))
    renderPage()
    await screen.findByText('Hasan Ali Khan')

    fireEvent.click(screen.getByRole('button', { name: 'Deactivate' }))
    fireEvent.click(within(dialog()).getByRole('button', { name: 'Close' }))

    await waitFor(() => expect(screen.queryByRole('dialog')).toBeNull())
    expect(patches).toHaveLength(0)
  })

  it('disables the row button and the confirm button while the request is pending', async () => {
    let release!: () => void
    const gate = new Promise<void>((resolve) => {
      release = resolve
    })
    server.use(
      patchHandler(async () => {
        await gate
        return HttpResponse.json({ id: 7, active: false, message: 'Manger 7 has been deactivated successfully' })
      }),
    )
    renderPage()
    await screen.findByText('Hasan Ali Khan')

    fireEvent.click(screen.getByRole('button', { name: 'Deactivate' }))
    fireEvent.click(within(dialog()).getByRole('button', { name: 'Deactivate' }))

    await waitFor(() =>
      expect(
        screen.getAllByRole('button', { name: 'Deactivate', hidden: true }).every((b) => (b as HTMLButtonElement).disabled),
      ).toBe(true),
    )
    expect(within(dialog()).getByRole('button', { name: 'Close' }).hasAttribute('disabled')).toBe(true)

    release()
    expect(await screen.findByText('Manger 7 has been deactivated successfully')).toBeTruthy()
  })

  it('shows Activate for an inactive manager and sends active true', async () => {
    server.use(
      http.get(LIST_URL, () =>
        HttpResponse.json({
          managers: [{ ...MANAGER, active: false }],
          pageNo: 1,
          pageCount: 1,
          rowCount: 10,
          totalRows: 1,
        }),
      ),
      patchHandler(() => HttpResponse.json({ id: 7, active: true, message: 'Manger 7 has been activated successfully' })),
    )
    renderPage()
    await screen.findByText('Hasan Ali Khan')

    fireEvent.click(screen.getByRole('button', { name: 'Activate' }))
    fireEvent.click(within(dialog()).getByRole('button', { name: 'Activate' }))

    expect(await screen.findByText('Manger 7 has been activated successfully')).toBeTruthy()
    expect(patches[0].body).toEqual({ active: true })
  })
})
