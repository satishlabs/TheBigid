import { render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { describe, expect, it } from 'vitest'
import App from './App'
import { AuthProvider } from './auth'
import { AuthDialogProvider } from './auth-dialog'
import { ComposeProvider } from './compose'
import { PeopleProvider } from './people'
import { ToastProvider } from './toast'

describe('App', () => {
  it('renders the login link for guests', async () => {
    render(
      <MemoryRouter>
        <AuthProvider>
          <ToastProvider>
            <AuthDialogProvider>
              <ComposeProvider>
                <PeopleProvider>
                  <App />
                </PeopleProvider>
              </ComposeProvider>
            </AuthDialogProvider>
          </ToastProvider>
        </AuthProvider>
      </MemoryRouter>,
    )
    expect(await screen.findByText('Log in')).toBeTruthy()
    expect(screen.getByPlaceholderText('Search as you type: posts, places, tags')).toBeTruthy()
  })
})
