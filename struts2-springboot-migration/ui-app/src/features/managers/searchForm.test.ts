import { describe, expect, it } from 'vitest'
import { buildSearchQuery, EMPTY_SEARCH, searchFormSchema } from './searchForm'

describe('buildSearchQuery', () => {
  it('leaves out empty and blank fields', () => {
    const query = buildSearchQuery({ ...EMPTY_SEARCH, name: '   ', salary: '', active: '' }, 1, 10)

    expect(query).toEqual({ pageNo: 1, rowCount: 10 })
  })

  it('keeps a typed 0 for salary, allowance and text fields', () => {
    const query = buildSearchQuery({ ...EMPTY_SEARCH, salary: '0', allowance: '0', gender: '0' }, 1, 10)

    expect(query.salary).toBe(0)
    expect(query.allowance).toBe(0)
    expect(query.gender).toBe('0')
  })

  it('maps Yes and No selects to booleans and the Active option to nothing', () => {
    expect(buildSearchQuery({ ...EMPTY_SEARCH, addressActive: 'true' }, 1, 10).addressActive).toBe(true)
    expect(buildSearchQuery({ ...EMPTY_SEARCH, addressActive: 'false' }, 1, 10).addressActive).toBe(false)
    expect(buildSearchQuery({ ...EMPTY_SEARCH, addressActive: '' }, 1, 10).addressActive).toBeUndefined()
  })
})

describe('searchFormSchema', () => {
  it('accepts an empty form, because no field is required', () => {
    expect(searchFormSchema.safeParse(EMPTY_SEARCH).success).toBe(true)
  })

  it('accepts a name with three tokens', () => {
    expect(searchFormSchema.safeParse({ ...EMPTY_SEARCH, name: 'Hasan Ali Khan' }).success).toBe(true)
  })
})
