import { z } from 'zod'
import type { operations } from '../../api/types'

/** Query parameters of GET /managers, as generated from docs/api-contract/manager.yaml. */
export type ManagerSearchQuery = NonNullable<operations['searchManagers']['parameters']['query']>

/** Search form values. Every field is a string as typed; '' means the field is empty. */
export const searchFormSchema = z
  .object({
    id: z.string(),
    cpr: z.string(),
    name: z.string(),
    age: z.string(),
    email: z.string(),
    gender: z.string(),
    mobile: z.string(),
    salary: z.string(),
    addressId: z.string(),
    addressBuilding: z.string(),
    addressRoad: z.string(),
    addressBlock: z.string(),
    addressCity: z.string(),
    addressActive: z.string(),
    degree: z.string(),
    allowance: z.string(),
    active: z.string(),
  })
  .superRefine((values, ctx) => {
    // Same rules and messages as legacy js/common.js validateElement.
    // Legacy applies them only when the field has a value (no field on this screen is required).
    const fail = (path: 'name' | 'mobile' | 'cpr' | 'email', label: string, rule: string) =>
      ctx.addIssue({ code: 'custom', path: [path], message: `${label} ${rule}` })

    if (values.name.length > 0 && values.name.trim().split(' ').length <= 2) {
      fail('name', 'Name', 'should contain three tokens')
    }
    if (values.mobile.length > 0) {
      if (!values.mobile.startsWith('3') && !values.mobile.startsWith('6')) {
        fail('mobile', 'Mobile', 'should start with 6 or 3')
      } else if (values.mobile.length !== 8) {
        fail('mobile', 'Mobile', 'should contain 8 digits')
      }
    }
    if (values.cpr.length > 0 && values.cpr.length !== 9) {
      fail('cpr', 'Cpr', 'should contain 9 digits')
    }
    if (values.email.length > 0 && !EMAIL_PATTERN.test(values.email)) {
      fail('email', 'Email', 'is not valid')
    }
  })

export type SearchFormValues = z.infer<typeof searchFormSchema>

/** Same expression as legacy js/common.js. */
const EMAIL_PATTERN =
  /^(([^<>()[\]\\.,;:\s@"]+(\.[^<>()[\]\\.,;:\s@"]+)*)|(".+"))@((\[[0-9]{1,3}\.[0-9]{1,3}\.[0-9]{1,3}\.[0-9]{1,3}\])|(([a-zA-Z\-0-9]+\.)+[a-zA-Z]{2,}))$/

export const EMPTY_SEARCH: SearchFormValues = {
  id: '',
  cpr: '',
  name: '',
  age: '',
  email: '',
  gender: '',
  mobile: '',
  salary: '',
  addressId: '',
  addressBuilding: '',
  addressRoad: '',
  addressBlock: '',
  addressCity: '',
  addressActive: '',
  degree: '',
  allowance: '',
  active: '',
}

const isBlank = (value: string) => value.trim() === ''

/** Text filter: blank fields are left out. Other values are sent as typed (the server decides about "0"). */
const text = (value: string) => (isBlank(value) ? undefined : value)

/** Numeric filter: blank fields are left out. Any number, including 0, is sent. */
const number = (value: string) => (isBlank(value) ? undefined : Number(value.trim()))

/** Yes/No select: '' (Active option) is left out, 'true' = Yes, 'false' = No. */
const flag = (value: string) => (value === 'true' ? true : value === 'false' ? false : undefined)

/**
 * Builds the query for GET /managers. Empty fields are omitted, so the server sees no filter for them.
 * A typed "0" is sent, because for text and integer fields the server treats "0" as no filter,
 * and for salary and allowance it is a real filter (legacy behavior).
 */
export function buildSearchQuery(values: SearchFormValues, pageNo: number, rowCount: number): ManagerSearchQuery {
  return {
    id: number(values.id),
    cpr: number(values.cpr),
    name: text(values.name),
    age: number(values.age),
    email: text(values.email),
    gender: text(values.gender),
    mobile: number(values.mobile),
    salary: number(values.salary),
    addressId: number(values.addressId),
    addressBuilding: number(values.addressBuilding),
    addressRoad: number(values.addressRoad),
    addressBlock: number(values.addressBlock),
    addressCity: text(values.addressCity),
    addressActive: flag(values.addressActive),
    degree: number(values.degree),
    allowance: number(values.allowance),
    active: flag(values.active),
    pageNo,
    rowCount,
  }
}
