/** Works with the backend's PageResponse (zero-based page numbers). */
export default function Pagination({ data, onChange }) {
  if (!data || data.totalPages <= 1) return null;
  return (
    <nav className="pager" aria-label="Pagination">
      <button className="btn btn-outline" disabled={data.page === 0} onClick={() => onChange(data.page - 1)}>
        Previous
      </button>
      <span className="pager-info">
        Page {data.page + 1} of {data.totalPages}
      </span>
      <button className="btn btn-outline" disabled={data.last} onClick={() => onChange(data.page + 1)}>
        Next
      </button>
    </nav>
  );
}
