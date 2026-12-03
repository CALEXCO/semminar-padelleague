export class ApiError extends Error {
  constructor(message, status = 0, details = []) {
    super(message);
    this.status = status;
    this.details = details;
  }
}

async function request(method, path, body) {
  let response;
  try {
    response = await fetch(`/api/${path}`, {
      method,
      headers: body ? { 'Content-Type': 'application/json' } : {},
      body: body ? JSON.stringify(body) : undefined,
    });
  } catch {
    throw new ApiError('The server cannot be reached. Try again later.');
  }
  if (response.status === 204) {
    return null;
  }
  let data;
  try {
    data = await response.json();
  } catch {
    throw new ApiError('The server is not available. Try again later.', response.status);
  }
  if (!response.ok) {
    throw new ApiError(data?.message || 'The request failed.', response.status, data?.details ?? []);
  }
  return data;
}

/** CRUD calls for one collection: 'users' or 'matches'. */
export function collection(name) {
  return {
    list: () => request('GET', name),
    get: (id) => request('GET', `${name}/${id}`),
    save: (id, body) => (id ? request('PUT', `${name}/${id}`, body) : request('POST', name, body)),
    remove: (id) => request('DELETE', `${name}/${id}`),
  };
}
