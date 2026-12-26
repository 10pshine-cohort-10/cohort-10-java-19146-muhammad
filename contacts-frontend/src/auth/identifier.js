// people type phone numbers with spaces and dashes, the backend only wants digits and a +
const cleanPhone = (phone) => phone.replace(/[\s().-]/g, '')

/** Returns the error message, or undefined when the value is fine. */
export function validateIdentifier(type, value) {
  if (type === 'email') {
    if (!value.trim()) return 'Enter your email'
    if (!/^[^\s@]+@[^\s@]+$/.test(value.trim())) return "That email doesn't look right"
  } else {
    if (!value.trim()) return 'Enter your phone number'
    if (!/^\+?[0-9]{7,15}$/.test(cleanPhone(value))) return 'A phone number has 7 to 15 digits'
  }
}

/** The backend accepts exactly one of email or phone. */
export const identifierPayload = (type, value) =>
  type === 'email' ? { email: value.trim() } : { phone: cleanPhone(value) }
