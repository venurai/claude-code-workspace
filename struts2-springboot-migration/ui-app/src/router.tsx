import { createBrowserRouter } from 'react-router-dom'
import { AppLayout } from './components/AppLayout'
import { HomePage } from './pages/HomePage'
import { ManagerListPage } from './pages/ManagerListPage'

export const router = createBrowserRouter([
  {
    path: '/',
    element: <AppLayout />,
    children: [
      { index: true, element: <HomePage /> },
      { path: 'managers', element: <ManagerListPage /> },
    ],
  },
])
