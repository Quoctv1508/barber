/// <reference types="vite/client" />

// Khai báo kiểu cho biến môi trường để TypeScript gợi ý và kiểm tra
interface ImportMetaEnv {
  readonly VITE_API_URL?: string
}

interface ImportMeta {
  readonly env: ImportMetaEnv
}
