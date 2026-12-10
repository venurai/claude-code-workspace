import { render, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import App from './App'

describe('App smoke test', () => {
  it('renders the placeholder home page inside the layout', () => {
    render(<App />)

    expect(screen.getByRole('heading', { level: 1, name: 'Manager Management' })).toBeTruthy()
  })
})
