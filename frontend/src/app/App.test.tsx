import { render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { describe, expect, it } from 'vitest'
import App from '@/app/App'
import { AuthProvider } from '@/context/auth'
import { AuthDialogProvider } from '@/context/auth-dialog'
import { ComposeProvider } from '@/context/compose'
import { PeopleProvider } from '@/context/people'
import { ToastProvider } from '@/context/toast'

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
    expect(screen.getByPlaceholderText('Search as you type: posts, people, places')).toBeTruthy()
    expect(screen.getByLabelText('Choose theme')).toBeTruthy()
  })
})
