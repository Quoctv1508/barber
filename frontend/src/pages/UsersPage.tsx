// Trang danh sách người dùng — CHỈ GIAO DIỆN, dữ liệu mẫu viết cứng.

import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { PATHS } from "../auth/paths";
import { getErrorMessage } from "../api/api";
import { getUsers } from "../api/userApi";
import type { UserResponse } from "../types/auth";
import type { PageResponse } from "./page";


  const PAGE_SIZE = 10;
// Khi làm logic: thay các <tr> mẫu bằng users.map(...) lấy từ API.
function UsersPage() {


  const [data, setData] = useState<PageResponse<UserResponse> | null>(null)
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() =>{
    let ignore = false
    setLoading(true)
    setError('')

    getUsers(page, PAGE_SIZE)
    .then((res) => {if (!ignore) setData(res)})
    .catch((err) => {if (!ignore) setError(getErrorMessage(err))})
    .finally(() => {if(!ignore) setLoading(false)})

    return () => {ignore = true}
  }, [page])






  return (
    <>
      {/* Tiêu đề */}
      <div className="d-flex flex-wrap align-items-center justify-content-between gap-2 mb-4">
        <div>
          <h1 className="h3 fw-bold mb-0">Người dùng</h1>
          <p className="text-muted mb-0">Danh sách tài khoản trong hệ thống</p>
        </div>
        <button type="button" className="btn btn-outline-dark">
          Tải lại
        </button>
      </div>

      {error && <div className="alert alert-danger">{error}</div>}

      <div className="card shadow-sm border-0">
        {/* Bộ lọc */}
        <div className="card-body border-bottom">
          <div className="row g-2">
            <div className="col-md-8">
              <input
                type="search"
                className="form-control"
                placeholder="Tìm theo tên, số điện thoại, email..."
              />
            </div>
            <div className="col-md-4">
              <select className="form-select">
                <option value="">Tất cả vai trò</option>
                <option value="ADMIN">Quản trị</option>
                <option value="BARBER">Thợ cắt</option>
                <option value="CUSTOMER">Khách hàng</option>
              </select>
            </div>
          </div>
        </div>

        {/* Bảng */}
        <div className="table-responsive">
          <table className="table table-hover align-middle mb-0">
            <thead className="table-light">
              <tr>
                <th className="ps-3">Người dùng</th>
                <th>Số điện thoại</th>
                <th>Email</th>
                <th>Vai trò</th>
                <th>Trạng thái</th>
                <th>Ngày tạo</th>
                <th className="pe-3 text-end"></th>
              </tr>
            </thead>
            <tbody>
              {data?.content.map((u) => (
                <tr key={u.id}>
                  <td className="ps-3">
                    <div className="fw-semibold">{u.fullName}</div>
                    <div className="text-muted small">#{u.id}</div>
                  </td>
                  <td>{u.phone}</td>
                  <td>{u.email ?? <span className="text-muted">-</span>}</td>
                  <td>
                    {
                      u.role == "ADMIN"
                        ? <span className="badge rounded-pill text-bg-danger">{u.role}</span> 
                        : <span className="badge rounded-pill text-bg-secondary">{u.role}</span>
                    }
                  </td>
                  <td>
                     {u.active
                        ? <span className="badge text-bg-success">Hoạt động</span>
                        : <span className="badge text-bg-light text-muted border">Đã khoá</span>}
                  </td>
                   <td className="text-muted small">
                    {new Date(u.createdAt).toLocaleString('vi-VN')}
                  </td>
                  <td className="pe-3 text-end">
                    <Link to={PATHS.adminUserEdit(u.id)} className="btn btn-sm btn-outline-dark">
                      Sửa
                    </Link>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
          {
            data && (
              <div className="d-flex justify-content-between align-items-center p-3 border-top">
                <span className="text-muted small">
                  Trang {data.page + 1} / {data.totalPages} · {data.totalElements} người dùng
                </span>
                <div className="btn-group">
                  <button className="btn btn-outline-secondary btn-sm"
                    disabled={page === 0 || loading}
                    onClick={() => setPage(page - 1)}>Trước</button>
                  <button className="btn btn-outline-secondary btn-sm"
                    disabled = {page + 1 >= data.totalPages || loading}
                    onClick={() => setPage(page + 1)}
                  >Sau</button>
                </div>
              </div>
            )
          }
        </div>
      </div>
    </>
  )
}

export default UsersPage
