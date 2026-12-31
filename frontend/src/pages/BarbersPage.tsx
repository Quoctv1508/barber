// Trang danh sách thợ (admin): lấy từ GET /api/admin/barbers, có phân trang,
// khoá / mở khoá thợ qua PATCH /api/admin/barbers/{id}/active (có hỏi xác nhận).
// Thêm / sửa thợ ở BarberFormPage.

import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { getErrorMessage } from "../api/api";
import { getBarbers, setBarberActive } from "../api/barberApi";
import { PATHS } from "../auth/paths";
import ConfirmDialog from "../components/ConfirmDialog";
import type { AdminBarber } from "../types/barber";
import type { PageResponse } from "../types/page";
import { formatDateTime } from "../utils/format";

const PAGE_SIZE = 10;

// Kết quả tải gần nhất, gắn với số trang đã gọi
type LoadResult = {
  page: number;
  data: PageResponse<AdminBarber> | null;
  error: string;
};

function BarbersPage() {
  const [page, setPage] = useState(0);
  const [result, setResult] = useState<LoadResult | null>(null);

  // Thợ đang chờ xác nhận khoá / mở khoá
  const [target, setTarget] = useState<AdminBarber | null>(null);
  const [toggling, setToggling] = useState(false);
  const [toggleError, setToggleError] = useState("");


  useEffect(() => {
    let ignore = false;

    getBarbers(page, PAGE_SIZE)
      .then((res) => {
        if (!ignore) setResult({ page, data: res, error: "" });
      })
      .catch((err) => {
        // Lỗi thì giữ dữ liệu trang cũ để vẫn bấm Trước/Sau được
        if (!ignore) {
          setResult((prev) => ({ page, data: prev?.data ?? null, error: getErrorMessage(err) }));
        }
      });

    return () => {
      ignore = true;
    };
  }, [page]);

  // Suy ra từ state thay vì setLoading trong effect
  const loading = result?.page !== page;
  const data = result?.data ?? null;
  const error = !loading && result ? result.error : "";

  function openConfirm(b: AdminBarber) {
    setToggleError("");
    setTarget(b);
  }

  function closeConfirm() {
    if (!toggling) setTarget(null);
  }

  async function confirmToggle() {
    if (!target) return;
    setToggling(true);
    setToggleError("");
    try {
      const updated = await setBarberActive(target.id, !target.active);
      // Thay đúng dòng vừa đổi, không tải lại cả trang
      setResult((prev) =>
        prev?.data
          ? {
              ...prev,
              data: {
                ...prev.data,
                content: prev.data.content.map((b) => (b.id === updated.id ? updated : b)),
              },
            }
          : prev,
      );
      setTarget(null);
    } catch (err) {
      setToggleError(getErrorMessage(err));
    } finally {
      setToggling(false);
    }
  }



  const locking = target?.active === true;

  return (
    <>
      {/* Tiêu đề */}
      <div className="d-flex flex-wrap align-items-center justify-content-between gap-2 mb-4">
        <div>
          <h1 className="h3 fw-bold mb-0">Thợ cắt tóc</h1>
          <p className="text-muted mb-0">Danh sách thợ, khoá hoặc mở khoá tài khoản thợ</p>
        </div>
        <Link to={PATHS.adminBarberNew} className="btn btn-dark">
          + Thêm thợ
        </Link>
      </div>

      {error && <div className="alert alert-danger">{error}</div>}

      <div className="card shadow-sm border-0">
        <div className="table-responsive">
          <table className="table table-hover align-middle mb-0">
            <thead className="table-light">
              <tr>
                <th className="ps-3">Thợ</th>
                <th>Số điện thoại</th>
                <th>Chi nhánh</th>
                <th className="text-end">Kinh nghiệm</th>
                <th className="text-end">Đánh giá</th>
                <th>Trạng thái</th>
                <th>Ngày tạo</th>
                <th className="pe-3 text-end"></th>
              </tr>
            </thead>
            <tbody>
              {data?.content.length === 0 && (
                <tr>
                  <td colSpan={8} className="text-center text-muted py-4">
                    Chưa có thợ nào
                  </td>
                </tr>
              )}
              {data?.content.map((b) => (
                <tr key={b.id}
                >
                  
                  <td className="ps-3">
                    <div className="fw-semibold">{b.fullName}</div>
                    <div className="text-muted small">
                      #{b.id}
                      {b.email && <> · {b.email}</>}
                    </div>
                  </td>
                  <td>{b.phone}</td>
                  <td>{b.branchName}</td>
                  <td className="text-end">{b.experienceYears} năm</td>
                  <td className="text-end">
                    {b.ratingCount > 0 ? (
                      <>
                        {b.ratingAvg.toFixed(1)} <span className="text-muted small">({b.ratingCount})</span>
                      </>
                    ) : (
                      <span className="text-muted">Chưa có</span>
                    )}
                  </td>
                  <td>
                    {b.active ? (
                      <span className="badge text-bg-success">Hoạt động</span>
                    ) : (
                      <span className="badge text-bg-light text-muted border">Đã khoá</span>
                    )}
                  </td>
                  <td className="text-muted small">{formatDateTime(b.createdAt)}</td>
                  <td className="pe-3 text-end text-nowrap">
                    <Link to={PATHS.adminBarberEdit(b.id)} className="btn btn-sm btn-outline-dark me-2">
                      Sửa
                    </Link>
                    <Link to={PATHS.adminBarberSchedule(b.id)} className="btn btn-sm btn-outline-dark me-2">
                      Lịch làm
                    </Link>
                    <button
                      type="button"
                      className={`btn btn-sm ${b.active ? "btn-outline-danger" : "btn-outline-success"}`}
                      onClick={() => openConfirm(b)}
                    >
                      {b.active ? "Khoá" : "Mở khoá"}
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
          {data && (
            <div className="d-flex justify-content-between align-items-center p-3 border-top">
              <span className="text-muted small">
                Trang {data.totalPages === 0 ? 0 : data.page + 1} / {data.totalPages} · {data.totalElements} thợ
              </span>
              <div className="btn-group">
                <button
                  className="btn btn-outline-secondary btn-sm"
                  disabled={page === 0 || loading}
                  onClick={() => setPage(page - 1)}
                >
                  Trước
                </button>
                <button
                  className="btn btn-outline-secondary btn-sm"
                  disabled={page + 1 >= data.totalPages || loading}
                  onClick={() => setPage(page + 1)}
                >
                  Sau
                </button>
              </div>
            </div>
          )}
        </div>
      </div>

      <ConfirmDialog
        show={target !== null}
        title={locking ? "Khoá thợ" : "Mở khoá thợ"}
        confirmText={locking ? "Khoá" : "Mở khoá"}
        confirmVariant={locking ? "danger" : "primary"}
        loading={toggling}
        onConfirm={confirmToggle}
        onCancel={closeConfirm}
      >
        {locking ? (
          <p className="mb-0">
            Khoá <strong>{target?.fullName}</strong>? Thợ sẽ không nhận lịch mới và không đăng nhập
            được nữa.
          </p>
        ) : (
          <p className="mb-0">
            Mở khoá <strong>{target?.fullName}</strong>? Thợ sẽ đăng nhập và nhận lịch lại được.
          </p>
        )}
        {toggleError && <div className="alert alert-danger mt-3 mb-0">{toggleError}</div>}
      </ConfirmDialog>
    </>
  );
}

export default BarbersPage;
