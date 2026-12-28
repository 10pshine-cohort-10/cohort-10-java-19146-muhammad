const LETTERS = [...'ABCDEFGHIJKLMNOPQRSTUVWXYZ']

/** Page of a directory: letter index on the edge, form in the middle and something to look at on the right. */
export default function AuthLayout({ title, letter, aside, children }) {
  return (
    <div className="flex min-h-dvh">
      <div aria-hidden="true" className="hidden w-10 shrink-0 flex-col border-r border-rule sm:flex">
        {LETTERS.map((item) => (
          <span
            key={item}
            className={`flex flex-1 items-center justify-center border-b border-rule text-xs leading-none font-semibold last:border-b-0 ${
              item === letter ? 'bg-accent text-on-accent' : 'text-ink-soft'
            }`}
          >
            {item}
          </span>
        ))}
      </div>

      <main className="min-w-0 flex-1 px-5 pt-6 pb-12 sm:px-10 lg:max-w-xl lg:px-16">
        <p className="font-display text-lg font-bold">Contacts</p>
        <div className="mt-10 max-w-md">
          <h1 className="mb-8 text-3xl sm:text-4xl">{title}</h1>
          {children}
        </div>
      </main>

      <aside className="hidden min-w-0 flex-1 flex-col justify-end border-l border-rule bg-paper-deep p-12 lg:flex">
        {aside}
      </aside>
    </div>
  )
}
