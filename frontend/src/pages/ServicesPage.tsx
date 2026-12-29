// Trang danh sách dịch vụ (admin): lấy từ GET /api/admin/services (gồm cả dịch vụ đã tắt), có phân trang,
// tắt / bật lại dịch vụ qua PATCH /api/admin/services/{id}/active (có hỏi xác nhận).
// Không xoá cứng dịch vụ: tắt để khách không đặt được nữa, lịch cũ giữ nguyên.
// Thêm / sửa dịch vụ ở ServiceFormPage.

import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { getErrorMessage } from "../api/api";
import { PATHS } from "../auth/paths";
import { getServices, setServiceActive } from "../api/serviceApi";
import ConfirmDialog from "../components/ConfirmDialog";
import type { PageResponse } from "../types/page";
import type { AdminService } from "../types/service";
import { formatDateTime, formatVnd } from "../utils/format";

const PAGE_SIZE = 10;

// Kết quả tải gần nhất, gắn với số trang đã gọi
type LoadResult = {
  page: number;
  data: PageResponse<AdminService> | null;
  error: string;
};

function ServicesPage() {
  const [page, setPage] = useState(0);
  const [result, setResult] = useState<LoadResult | null>(null);

  // Dịch vụ đang chờ xác nhận tắt / bật
  const [target, setTarget] = useState<AdminService | null>(null);
  const [toggling, setToggling] = useState(false);
  const [toggleError, setToggleError] = useState("");

  useEffect(() => {
    let ignore = false;

    getServices(page, PAGE_SIZE)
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

  function openConfirm(s: AdminService) {
    setToggleError("");
    setTarget(s);
  }

  function closeConfirm() {
    if (!toggling) setTarget(null);
  }

  async function confirmToggle() {
    if (!target) return;
    setToggling(true);
    setToggleError("");
    try {
      const updated = await setServiceActive(target.id, !target.active);
      // Thay đúng dòng vừa đổi, không tải lại cả trang
      setResult((prev) =>
        prev?.data
          ? {
              ...prev,
              data: {
                ...prev.data,
                content: prev.data.content.map((s) => (s.id === updated.id ? updated : s)),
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

  const turningOff = target?.active === true;

  return (
    <>
      {/* Tiêu đề */}
      <div className="d-flex flex-wrap align-items-center justify-content-between gap-2 mb-4">
        <div>
          <h1 className="h3 fw-bold mb-0">Dịch vụ</h1>
          <p className="text-muted mb-0">Danh sách dịch vụ, giá và thời lượng; tắt hoặc bật lại dịch vụ</p>
        </div>
        <Link to={PATHS.adminServiceNew} className="btn btn-dark">
          + Thêm dịch vụ
        </Link>
      </div>

      {error && <div className="alert alert-danger">{error}</div>}

      <div className="card shadow-sm border-0">
        <div className="table-responsive">
          <table className="table table-hover align-middle mb-0">
            <thead className="table-light">
              <tr>
                <th className="ps-3">Dịch vụ</th>
                <th>Nhóm</th>
                <th className="text-end">Giá</th>
                <th className="text-end">Thời lượng</th>
                <th>Trạng thái</th>
                <th>Ngày tạo</th>
                <th className="pe-3 text-end"></th>
              </tr>
            </thead>
            <tbody>
              {loading && !data && (
                <tr>
                  <td colSpan={7} className="text-center py-4">
                    <span className="spinner-border spinner-border-sm" aria-hidden="true" />
                  </td>
                </tr>
              )}
              {data?.content.length === 0 && (
                <tr>
                  <td colSpan={7} className="text-center text-muted py-4">
                    Chưa có dịch vụ nào
                  </td>
                </tr>
              )}
              {data?.content.map((s) => (
                <tr key={s.id}>
                  <td className="ps-3">
                    <div className="fw-semibold">{s.name}</div>
                    <div className="text-muted small text-truncate" style={{ maxWidth: 280 }}>
                      #{s.id}
                      {s.description && <> · {s.description}</>}
                    </div>
                  </td>
                  <td>{s.categoryName ?? <span className="text-muted">-</span>}</td>
                  <td className="text-end text-nowrap">{formatVnd(s.price)}</td>
                  <td className="text-end text-nowrap">{s.durationMinutes} phút</td>
                  <td>
                    {s.active ? (
                      <span className="badge text-bg-success">Đang bật</span>
                    ) : (
                      <span className="badge text-bg-light text-muted border">Đã tắt</span>
                    )}
                  </td>
                  <td className="text-muted small">{formatDateTime(s.createdAt)}</td>
                  <td className="pe-3 text-end text-nowrap">
                    <Link to={PATHS.adminServiceEdit(s.id)} className="btn btn-sm btn-outline-dark me-2">
                      Sửa
                    </Link>
                    <button
                      type="button"
                      className={`btn btn-sm ${s.active ? "btn-outline-danger" : "btn-outline-success"}`}
                      onClick={() => openConfirm(s)}
                    >
                      {s.active ? "Tắt" : "Bật lại"}
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
          {data && (
            <div className="d-flex justify-content-between align-items-center p-3 border-top">
              <span className="text-muted small">
                Trang {data.totalPages === 0 ? 0 : data.page + 1} / {data.totalPages} · {data.totalElements} dịch vụ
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
        title={turningOff ? "Tắt dịch vụ" : "Bật lại dịch vụ"}
        confirmText={turningOff ? "Tắt" : "Bật lại"}
        confirmVariant={turningOff ? "danger" : "primary"}
        loading={toggling}
        onConfirm={confirmToggle}
        onCancel={closeConfirm}
      >
        {turningOff ? (
          <p className="mb-0">
            Tắt <strong>{target?.name}</strong>? Khách sẽ không thấy và không đặt được dịch vụ này nữa.
            Lịch hẹn đã đặt trước đó vẫn giữ nguyên.
          </p>
        ) : (
          <p className="mb-0">
            Bật lại <strong>{target?.name}</strong>? Khách sẽ thấy và đặt được dịch vụ này.
          </p>
        )}
        {toggleError && <div className="alert alert-danger mt-3 mb-0">{toggleError}</div>}
      </ConfirmDialog>
    </>
  );
}

export default ServicesPage;
