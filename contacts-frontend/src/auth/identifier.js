import { cleanPhone, isEmail, isPhone } from '../validation'

/** Returns the error message, or undefined when the value is fine. */
export function validateIdentifier(type, value) {
  if (type === 'email') {
    if (!value.trim()) return 'Enter your email'
    if (!isEmail(value)) return "That email doesn't look right"
  } else {
    if (!value.trim()) return 'Enter your phone number'
    if (!isPhone(value)) return 'A phone number has 7 to 15 digits'
  }
}

/** The backend accepts exactly one of email or phone. */
export const identifierPayload = (type, value) =>
  type === 'email' ? { email: value.trim() } : { phone: cleanPhone(value) }
