const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

export function validateEmail(email: string): string | null {
  const trimmed = email.trim();
  if (!trimmed) return 'Email address is required.';
  if (!EMAIL_REGEX.test(trimmed)) return 'Please enter a valid email address.';
  return null;
}

export function validatePassword(password: string): string | null {
  if (!password) return 'Password is required.';
  if (password.length < 8) return 'Password must be at least 8 characters long.';
  if (password.length > 128) return 'Password must not exceed 128 characters.';
  return null;
}

export function validateFullName(fullName: string): string | null {
  const trimmed = fullName.trim();
  if (!trimmed) return 'Full name is required.';
  if (trimmed.length < 2) return 'Full name must be at least 2 characters.';
  if (trimmed.length > 120) return 'Full name must not exceed 120 characters.';
  return null;
}

export function validateQuestion(question: string): string | null {
  const trimmed = question.trim();
  if (trimmed.length < 3) return 'Please enter at least 3 characters.';
  if (trimmed.length > 2000) return 'Question cannot exceed 2000 characters.';
  return null;
}

export function extractApiErrorMessage(err: unknown, fallback = 'Something went wrong. Please try again.'): string {
  if (typeof err === 'object' && err !== null && 'response' in err) {
    const resp = (err as { response?: { data?: { message?: string; fieldErrors?: Array<{ message: string }> } } }).response;
    const data = resp?.data;
    if (data?.fieldErrors && data.fieldErrors.length > 0) {
      return data.fieldErrors.map((f) => f.message).join(' ');
    }
    if (data?.message) {
      return data.message;
    }
  }
  if (err instanceof Error && err.message) {
    if (err.message.includes('Network Error')) {
      return 'Unable to reach the CyberGuard server. Check your network and API URL.';
    }
    return err.message;
  }
  return fallback;
}
