import {
  extractApiErrorMessage,
  validateEmail,
  validateFullName,
  validatePassword,
  validateQuestion,
} from '../utils/validation';

describe('Mobile Form & Question Validation', () => {
  it('validates email addresses accurately', () => {
    expect(validateEmail('')).not.toBeNull();
    expect(validateEmail('not-an-email')).not.toBeNull();
    expect(validateEmail('student@university.edu')).toBeNull();
  });

  it('enforces minimum password length', () => {
    expect(validatePassword('short')).not.toBeNull();
    expect(validatePassword('StrongPass!2026')).toBeNull();
  });

  it('validates full name boundaries', () => {
    expect(validateFullName('A')).not.toBeNull();
    expect(validateFullName('Amina Benali')).toBeNull();
  });

  it('validates cybersecurity question length', () => {
    expect(validateQuestion('hi')).not.toBeNull();
    expect(validateQuestion('How can I protect myself against phishing?')).toBeNull();
  });

  it('extracts field validation errors from standardized backend ApiErrorResponse', () => {
    const axiosLikeErr = {
      response: {
        data: {
          message: 'Request validation failed',
          fieldErrors: [{ field: 'email', message: 'Valid email is required.' }],
        },
      },
    };
    expect(extractApiErrorMessage(axiosLikeErr)).toBe('Valid email is required.');
  });
});
