const net = require('net');
const config = require('./config');

class ApiUnavailableError extends Error {}

/**
 * Small wrapper around fetch for calling the Spring Boot API.
 * Always resolves with { ok, status, data } so routes can handle API errors themselves.
 */
async function callApi(method, path, { token, body, query, clientIp } = {}) {
  const url = new URL(config.apiUrl + path);
  Object.entries(query || {}).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') {
      url.searchParams.append(key, value);
    }
  });

  const headers = { Accept: 'application/json' };
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  if (token) headers.Authorization = `Bearer ${token}`;
  // pass the real client IP on so the API can check the user's country
  if (clientIp && isPublicIp(clientIp)) headers['X-Forwarded-For'] = clientIp;

  let response;
  try {
    response = await fetch(url, {
      method,
      headers,
      body: body !== undefined ? JSON.stringify(body) : undefined,
      signal: AbortSignal.timeout(10000),
    });
  } catch (err) {
    throw new ApiUnavailableError(err.message);
  }

  let data = null;
  if (response.status !== 204) {
    data = await response.json().catch(() => null);
  }
  return { ok: response.ok, status: response.status, data };
}

function isPublicIp(ip) {
  const address = ip.replace(/^::ffff:/, '');
  if (!net.isIP(address)) return false;
  return !/^(127\.|10\.|192\.168\.|172\.(1[6-9]|2\d|3[01])\.|169\.254\.|::1$|fc|fd|fe80)/i.test(address);
}

function errorMessage(result, fallback = 'Something went wrong') {
  return (result.data && result.data.message) || fallback;
}

module.exports = { callApi, errorMessage, ApiUnavailableError };
