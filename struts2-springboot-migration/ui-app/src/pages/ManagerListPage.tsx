import { zodResolver } from '@hookform/resolvers/zod'
import { Alert, Box, Button, Paper, Stack, Typography } from '@mui/material'
import type { KeyboardEvent } from 'react'
import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { ConfirmDialog } from '../components/ConfirmDialog'
import { DataTable, type DataColumn } from '../components/DataTable'
import { FormField } from '../components/FormField'
import { useToast } from '../components/toast/useToast'
import type { components } from '../api/types'
import {
  buildSearchQuery,
  EMPTY_SEARCH,
  searchFormSchema,
  type SearchFormValues,
} from '../features/managers/searchForm'
import { useManagerSearch } from '../features/managers/useManagerSearch'
import { useUpdateManagerActive } from '../features/managers/useUpdateManagerActive'
import { getErrorMessage } from '../utils/errors'

type Manager = components['schemas']['Manager']
/** A manager row with its number on the page (legacy `#` column, status.count). */
type ManagerRow = Manager & { rowNumber: number }

const DEFAULT_ROW_COUNT = 10
const ROW_COUNT_OPTIONS = [3, 5, 10, 15, 20]

/** Legacy keypress rule for number and tel inputs: only digits (no decimal point, no sign). */
function digitsOnly(event: KeyboardEvent<HTMLDivElement>) {
  if (event.key.length === 1 && !/[0-9]/.test(event.key)) {
    event.preventDefault()
  }
}

const show = (value: unknown) => (value === null || value === undefined ? '' : String(value))

const COLUMNS: DataColumn<ManagerRow>[] = [
  { key: 'rowNumber', header: '#', render: (r) => r.rowNumber },
  { key: 'id', header: 'Id', render: (r) => show(r.id) },
  { key: 'cpr', header: 'Cpr', render: (r) => show(r.cpr) },
  { key: 'name', header: 'Name', render: (r) => show(r.name) },
  { key: 'age', header: 'Age', render: (r) => show(r.age) },
  { key: 'email', header: 'Email', render: (r) => show(r.email) },
  { key: 'gender', header: 'Gender', render: (r) => show(r.gender) },
  { key: 'mobile', header: 'Mobile', render: (r) => show(r.mobile) },
  { key: 'salary', header: 'Salary', render: (r) => show(r.salary) },
  { key: 'addressId', header: 'Address Id', render: (r) => show(r.address?.id) },
  { key: 'addressBuilding', header: 'Address Building', render: (r) => show(r.address?.building) },
  { key: 'addressRoad', header: 'Address Road', render: (r) => show(r.address?.road) },
  { key: 'addressBlock', header: 'Address Block', render: (r) => show(r.address?.block) },
  { key: 'addressCity', header: 'Address City', render: (r) => show(r.address?.city) },
  { key: 'degree', header: 'Degree', render: (r) => show(r.degree) },
  { key: 'allowance', header: 'Allowance', render: (r) => show(r.allowance) },
  { key: 'active', header: 'Active', render: (r) => (r.active ? 'Yes' : 'No') },
  { key: 'creationDate', header: 'Creation Date', render: (r) => show(r.creationDate) },
  { key: 'creationUser', header: 'Creation User', render: (r) => show(r.creationUser) },
  { key: 'updateDate', header: 'Update Date', render: (r) => show(r.updateDate) },
  { key: 'updateUser', header: 'Update User', render: (r) => show(r.updateUser) },
]

/** Manager Management list screen (F1, search and list). Edit, activate and add are not built yet. */
export function ManagerListPage() {
  const form = useForm<SearchFormValues>({
    resolver: zodResolver(searchFormSchema),
    defaultValues: EMPTY_SEARCH,
  })
  // The list shows the filters of the last Search click, not the values being typed.
  const [applied, setApplied] = useState<SearchFormValues>(EMPTY_SEARCH)
  const [pageNo, setPageNo] = useState(1)
  const [rowCount, setRowCount] = useState(DEFAULT_ROW_COUNT)

  const { data, error } = useManagerSearch(buildSearchQuery(applied, pageNo, rowCount))
  const activation = useUpdateManagerActive()
  const { showToast } = useToast()
  // The manager whose activation is awaiting confirmation. Null = dialog closed.
  const [target, setTarget] = useState<{ id: number; active: boolean } | null>(null)

  const confirmActivation = () => {
    if (!target) return
    activation.mutate(target, {
      onSuccess: (response) => {
        showToast(response.message, 'success')
        setTarget(null)
      },
      onError: (error) => {
        showToast(getErrorMessage(error), 'error')
        setTarget(null)
      },
    })
  }

  // Legacy: the row shows Activate for inactive managers and Deactivate for active ones.
  const columns: DataColumn<ManagerRow>[] = [
    ...COLUMNS,
    {
      key: 'actions',
      header: '',
      render: (row) => (
        <Button
          size="small"
          variant="outlined"
          disabled={activation.isPending}
          onClick={() => setTarget({ id: row.id, active: !row.active })}
        >
          {row.active ? 'Deactivate' : 'Activate'}
        </Button>
      ),
    },
  ]

  const onSearch = form.handleSubmit((values) => {
    setApplied(values)
    setPageNo(1)
  })

  const rows: ManagerRow[] = (data?.managers ?? []).map((manager, index) => ({
    ...manager,
    rowNumber: index + 1,
  }))

  // Text and numeric fields share one render helper so the legacy attributes stay consistent.
  const textField = (
    name: keyof SearchFormValues,
    label: string,
    maxLength: number,
    options: { type?: string; digits?: boolean } = {},
  ) => {
    const { ref, ...registered } = form.register(name)
    return (
      <FormField
        key={name}
        id={`managerSearch-${name}`}
        label={label}
        type={options.type ?? 'text'}
        inputRef={ref}
        {...registered}
        error={form.formState.errors[name]?.message}
        slotProps={{ htmlInput: { maxLength } }}
        onKeyPress={options.digits ? digitsOnly : undefined}
      />
    )
  }

  const flagField = (name: 'addressActive' | 'active', label: string) => {
    const { ref, ...registered } = form.register(name)
    return (
      <FormField
        key={name}
        id={`managerSearch-${name}`}
        label={label}
        select
        slotProps={{ select: { native: true } }}
        inputRef={ref}
        {...registered}
      >
        <option value="">Active</option>
        <option value="true">Yes</option>
        <option value="false">No</option>
      </FormField>
    )
  }

  const totalRows = data?.totalRows ?? 0
  const pageCount = data?.pageCount ?? 0

  return (
    <Stack spacing={3}>
      <Typography variant="h5" component="h1">
        Manager Management
      </Typography>

      <form onSubmit={onSearch} noValidate>
        <Paper sx={{ p: 2 }}>
          <Typography variant="h6" gutterBottom>
            Manager Search
          </Typography>
          <Box sx={{ display: 'flex', flexWrap: 'wrap', gap: 2 }}>
            {textField('id', 'Id', 10, { type: 'tel', digits: true })}
            {textField('cpr', 'Cpr', 9, { type: 'tel', digits: true })}
            {textField('name', 'Name', 255)}
            {textField('age', 'Age', 2, { type: 'tel', digits: true })}
            {textField('email', 'Email', 255, { type: 'email' })}
            {textField('gender', 'Gender', 1)}
            {textField('mobile', 'Mobile', 8, { type: 'tel', digits: true })}
            {textField('salary', 'Salary', 17, { type: 'number', digits: true })}
            {textField('addressId', 'Address Id', 10, { type: 'tel', digits: true })}
            {textField('addressBuilding', 'Address Building', 10, { type: 'tel', digits: true })}
            {textField('addressRoad', 'Address Road', 10, { type: 'tel', digits: true })}
            {textField('addressBlock', 'Address Block', 10, { type: 'tel', digits: true })}
            {textField('addressCity', 'Address City', 100)}
            {flagField('addressActive', 'Address Active')}
            {textField('degree', 'Degree', 10, { type: 'tel', digits: true })}
            {textField('allowance', 'Allowance', 10, { type: 'number', digits: true })}
            {flagField('active', 'Active')}
          </Box>
          <Box sx={{ display: 'flex', justifyContent: 'center', mt: 2 }}>
            <Button type="submit" variant="contained" color="inherit">
              Search
            </Button>
          </Box>
        </Paper>
      </form>

      {error && <Alert severity="error">{getErrorMessage(error)}</Alert>}

      <ConfirmDialog
        open={target !== null}
        title={target?.active === false ? 'Deactivate Manager' : 'Activate Manager'}
        message={
          target?.active === false
            ? 'Are you sure to deactivate Manager'
            : 'Are you sure to activate Manager'
        }
        confirmLabel={target?.active === false ? 'Deactivate' : 'Activate'}
        loading={activation.isPending}
        onConfirm={confirmActivation}
        onCancel={() => {
          if (!activation.isPending) setTarget(null)
        }}
      />

      {data && (
        <Stack spacing={2}>
          <Typography variant="h6">Manager List</Typography>
          <DataTable columns={columns} rows={rows} getRowId={(row) => row.id ?? row.rowNumber} />

          <Box sx={{ display: 'flex', flexWrap: 'wrap', alignItems: 'center', gap: 2 }}>
            {pageNo !== 1 && (
              <Button variant="contained" color="inherit" onClick={() => setPageNo(1)}>
                First
              </Button>
            )}
            {pageNo !== 1 && (
              <Button variant="contained" color="inherit" onClick={() => setPageNo(pageNo - 1)}>
                Previous
              </Button>
            )}
            <FormField
              id="managerSearch-rowCount"
              name="rowCount"
              label="Rows"
              select
              slotProps={{ select: { native: true } }}
              value={rowCount}
              onChange={(event) => {
                setRowCount(Number(event.target.value))
                setPageNo(1)
              }}
              sx={{ width: 120 }}
            >
              {ROW_COUNT_OPTIONS.map((option) => (
                <option key={option} value={option}>
                  {option}
                </option>
              ))}
            </FormField>
            <Typography>{`Total: ${totalRows}`}</Typography>
            <Typography>{`Page ${pageNo} of ${pageCount}`}</Typography>
            {pageNo !== pageCount && (
              <Button variant="contained" color="inherit" onClick={() => setPageNo(pageNo + 1)}>
                Next
              </Button>
            )}
            {pageNo !== pageCount && (
              <Button variant="contained" color="inherit" onClick={() => setPageNo(pageCount)}>
                Last
              </Button>
            )}
          </Box>
        </Stack>
      )}
    </Stack>
  )
}
