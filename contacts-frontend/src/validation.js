// people type phone numbers with spaces and dashes, the backend only wants digits and a +
export const cleanPhone = (phone) => phone.replace(/[\s().-]/g, '')

export const isEmail = (value) => /^[^\s@]+@[^\s@]+$/.test(value.trim())
export const isPhone = (value) => /^\+?[0-9]{7,15}$/.test(cleanPhone(value))

/** Same limits as the backend, used for both a new account and a password change. */
export function validateNewPassword(password) {
  if (!password.trim()) return 'Choose a password'
  if (password.length < 8) return 'Too short, use at least 8 characters'
  if (password.length > 128) return 'Too long, 128 characters is the limit'
}
