export default function FormError({ message }) {
  if (!message) return null
  return (
    <p role="alert" className="mb-4 rounded-sm bg-danger-soft px-3 py-2 text-danger">
      {message}
    </p>
  )
}
