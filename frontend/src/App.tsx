import { RouterProvider } from 'react-router-dom'
import AuthProvider from './auth/AuthProvider'
import { router } from './routes'

function App() {
  // AuthProvider bọc ngoài để mọi trang đọc được user đang đăng nhập (useAuth)
  return (
    <AuthProvider>
      <RouterProvider router={router} />
    </AuthProvider>
  )
}

export default App
