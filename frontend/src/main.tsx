import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter } from 'react-router-dom'
import 'leaflet/dist/leaflet.css'
import './leafletIcons'
import App from './App'
import { AuthProvider } from './auth'
import { AuthDialogProvider } from './auth-dialog'
import { ComposeProvider } from './compose'
import { PeopleProvider } from './people'
import { ToastProvider } from './toast'
import './index.css'
import { applyTheme, readTheme } from './theme'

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
