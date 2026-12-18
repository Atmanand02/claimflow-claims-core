export interface ClaimSummary {
  claimNumber: string;
  policyNumber: string;
  dateOfLoss: string;
  stage: string;
}

function isClaimSummary(value: unknown): value is ClaimSummary {
  if (typeof value !== 'object' || value === null) {
    return false;
  }

  const claim = value as Record<string, unknown>;
  return (
    typeof claim.claimNumber === 'string' &&
    typeof claim.policyNumber === 'string' &&
    typeof claim.dateOfLoss === 'string' &&
    typeof claim.stage === 'string'
  );
}

const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080').replace(/\/$/, '');

export class ClaimsApiError extends Error {
  constructor(
    message: string,
    readonly status?: number,
  ) {
    super(message);
    this.name = 'ClaimsApiError';
  }
}

export function toBasicAuthorization(username: string, password: string): string {
  const bytes = new TextEncoder().encode(`${username}:${password}`);
  let binary = '';
  bytes.forEach((byte) => {
    binary += String.fromCharCode(byte);
  });

  return `Basic ${btoa(binary)}`;
}

export async function fetchClaims(authorization: string): Promise<ClaimSummary[]> {
  let response: Response;

  try {
    response = await fetch(`${API_BASE_URL}/api/v1/claims`, {
      method: 'GET',
      headers: {
        Accept: 'application/json',
        Authorization: authorization,
      },
    });
  } catch {
    throw new ClaimsApiError(
      `Cannot reach the claims service at ${API_BASE_URL}. Check that the backend is running and CORS allows this frontend.`,
    );
  }

  if (response.status === 401) {
    throw new ClaimsApiError('The username or password is incorrect.', response.status);
  }

  if (response.status === 403) {
    throw new ClaimsApiError('Your account is not allowed to view claims.', response.status);
  }

  if (response.status === 404) {
    throw new ClaimsApiError('The backend claims endpoint is not available yet.', response.status);
  }

  if (!response.ok) {
    throw new ClaimsApiError(`The claims service returned an error (${response.status}).`, response.status);
  }

  if (response.status === 204) {
    return [];
  }

  const payload: unknown = await response.json();
  if (!Array.isArray(payload)) {
    throw new ClaimsApiError('The claims service must return a JSON array.');
  }

  if (!payload.every(isClaimSummary)) {
    throw new ClaimsApiError('The claims service returned an unexpected claim format.');
  }

  return payload;
}
