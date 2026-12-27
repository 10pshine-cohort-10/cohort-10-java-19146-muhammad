const variants = {
  primary: 'bg-accent text-on-accent hover:bg-accent-deep',
  danger: 'bg-danger text-on-accent hover:bg-danger-deep',
  quiet: 'border border-field-rule text-ink hover:bg-paper-deep',
}

export default function Button({ variant = 'primary', type = 'button', className = '', ...props }) {
  return (
    <button
      type={type}
      className={`inline-flex h-11 shrink-0 cursor-pointer items-center justify-center rounded-sm px-5 font-semibold whitespace-nowrap transition-colors duration-150 active:translate-y-px disabled:cursor-not-allowed disabled:opacity-55 ${variants[variant]} ${className}`}
      {...props}
    />
  )
}
