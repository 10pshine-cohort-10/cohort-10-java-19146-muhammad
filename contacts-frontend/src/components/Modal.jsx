import { useId, useLayoutEffect, useRef } from 'react'

/** Native dialog, so the focus trap and Escape come from the browser. Render it to open, remove it to close. */
export default function Modal({ title, busy = false, onClose, children }) {
  const titleId = useId()
  const ref = useRef(null)

  useLayoutEffect(() => {
    const dialog = ref.current
    dialog.showModal()
    // closing it before it is removed puts the focus back on the button that opened it
    return () => dialog.close()
  }, [])

  return (
    <dialog
      ref={ref}
      aria-labelledby={titleId}
      closedby={busy ? 'none' : 'closerequest'}
      onCancel={(event) => {
        // for browsers that don't know closedby yet
        if (busy) event.preventDefault()
      }}
      onClose={(event) => {
        // strict mode opens it twice in dev and the first close arrives late, ignore that one
        if (!event.currentTarget.open) onClose()
      }}
      className="m-auto max-h-[90dvh] w-[calc(100%-2rem)] max-w-lg overflow-y-auto rounded-sm border border-ink bg-paper p-5 text-ink backdrop:bg-ink/50 sm:p-8"
    >
      <h2 id={titleId} className="mb-6 text-2xl">
        {title}
      </h2>
      {children}
    </dialog>
  )
}

export function ModalActions({ children }) {
  return <div className="mt-6 flex flex-wrap justify-end gap-3 border-t border-rule pt-5">{children}</div>
}
