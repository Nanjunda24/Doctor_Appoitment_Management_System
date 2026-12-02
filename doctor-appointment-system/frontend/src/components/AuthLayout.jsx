/** Two-panel layout shared by the login and sign-up pages. */
export default function AuthLayout({ title, intro, asideHeading, asideText, asideExtra, children }) {
  return (
    <div className="auth">
      <aside className="auth-aside">
        <h2>{asideHeading}</h2>
        <p>{asideText}</p>
        {asideExtra}
      </aside>
      <section className="auth-main">
        <h1>{title}</h1>
        {intro && <p className="lede">{intro}</p>}
        {children}
      </section>
    </div>
  );
}
