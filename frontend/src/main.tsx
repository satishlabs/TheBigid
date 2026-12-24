import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter } from 'react-router-dom'
import 'leaflet/dist/leaflet.css'
import '@/lib/leafletIcons'
import App from '@/app/App'
import { AuthProvider } from '@/context/auth'
import { AuthDialogProvider } from '@/context/auth-dialog'
import { ComposeProvider } from '@/context/compose'
import { PeopleProvider } from '@/context/people'
import { ToastProvider } from '@/context/toast'
import '@/styles/index.css'
import { applyTheme, readTheme } from '@/lib/theme'

applyTheme(readTheme())

if ('serviceWorker' in navigator) {
  window.addEventListener('load', () => {
    void navigator.serviceWorker.register('/sw.js')
  })
}

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <BrowserRouter>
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
    </BrowserRouter>
  </StrictMode>,
)
