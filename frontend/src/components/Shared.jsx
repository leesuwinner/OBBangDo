export function Heading({ title, english, note, level: Tag = 'h1' }) {
  return <div className="site-heading"><Tag>{title}</Tag><span>{english}</span>{note && <p>{note}</p>}</div>;
}

export function Page({ title, english, note, children }) {
  return <main className="shop-width shop-page"><div className="crumb"><a href="/">홈</a> › <strong>{title}</strong></div><Heading title={title} english={english} note={note} />{children}</main>;
}

export function Art({ tone = 'cream', badge, label = '상품 사진', className = '', children }) {
  return <div className={`stripe-art tint-${tone} ${className}`}>
    {badge && <b className="art-badge">{badge}</b>}
    {children}
    <span className="art-label">[{label}]</span>
  </div>;
}

export function Facts({ rows }) {
  return <dl className="facts">{rows.map(([name, value]) => <div key={name}><dt>{name}</dt><dd>{value}</dd></div>)}</dl>;
}

export function Badge({ children, tone = 'navy' }) {
  return <span className={`tag tag-${tone}`}>{children}</span>;
}

export function Fields({ label, children }) {
  return <label className="field"><span>{label}</span>{children}</label>;
}

export function Table({ caption, headers, children, empty }) {
  return <div className="table-scroll" tabIndex={0} aria-label={caption}>
    <table className="admin-table"><caption className="sr-only">{caption}</caption>
      <thead><tr>{headers.map((title) => <th key={title} scope="col">{title}</th>)}</tr></thead>
      <tbody>{children}{empty && <tr><td colSpan={headers.length} className="muted">표시할 항목이 없습니다.</td></tr>}</tbody>
    </table>
  </div>;
}
