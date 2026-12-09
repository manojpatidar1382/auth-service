const config = require('./config');

const COOKIE_NAME = 'session';

/*
 * The JWT from the API is kept in a signed, httpOnly cookie so that it is
 * never exposed to JavaScript in the browser.
 */

function loadSession(req, res, next) {
  const raw = req.signedCookies[COOKIE_NAME];
  req.user = null;
  if (raw) {
    try {
      req.user = JSON.parse(raw);
    } catch {
      res.clearCookie(COOKIE_NAME);
    }
  }
  res.locals.user = req.user;
  next();
}

function startSession(res, login) {
  const session = { token: login.token, username: login.username, userType: login.userType };
  res.cookie(COOKIE_NAME, JSON.stringify(session), {
    httpOnly: true,
    sameSite: 'strict',
    secure: config.secureCookies,
    signed: true,
    maxAge: login.expiresInSeconds * 1000,
  });
}

function endSession(res) {
  res.clearCookie(COOKIE_NAME);
}

function requireLogin(req, res, next) {
  if (!req.user) {
    res.flash('info', 'Please login to continue');
    return res.redirect('/login');
  }
  next();
}

/** Used when the API rejects the token (expired or logged out elsewhere). */
function sessionExpired(req, res, message) {
  endSession(res);
  res.flash('error', message || 'Your session has expired, please login again');
  res.redirect('/login');
}

module.exports = { loadSession, startSession, endSession, requireLogin, sessionExpired };
