import { createBrowserRouter } from 'react-router'
import { AdminPage } from '@/features/admin/AdminPage'
import { AccountPage } from '@/features/auth/AccountPage'
import { AuthDonePage } from '@/features/auth/AuthDonePage'
import { LoginPage } from '@/features/auth/LoginPage'
import { RequireAuth } from '@/features/auth/RequireAuth'
import { RequireRole } from '@/features/auth/RequireRole'
import { HomePage } from '@/features/home/HomePage'
import { AppShell } from './layout/AppShell'
import { NotFoundPage } from './NotFoundPage'

export const router = createBrowserRouter([
  {
    element: <AppShell />,
    children: [
      { index: true, element: <HomePage /> },
      { path: 'login', element: <LoginPage /> },
      { path: 'auth/done', element: <AuthDonePage /> },
      {
        element: <RequireAuth />,
        children: [
          { path: 'account', element: <AccountPage /> },
          { element: <RequireRole role="ADMIN" />, children: [{ path: 'admin', element: <AdminPage /> }] },
        ],
      },
      { path: '*', element: <NotFoundPage /> },
    ],
  },
])
