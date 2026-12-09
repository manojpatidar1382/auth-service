const COOKIE_NAME = 'flash';

/**
 * One-time messages shown on the next page after a redirect
 * (e.g. "john_smith01 Logged Out" on the login page).
 */
function flashMiddleware(req, res, next) {
  res.locals.flash = null;
  const raw = req.signedCookies[COOKIE_NAME];
  if (raw) {
    try {
      res.locals.flash = JSON.parse(raw);
    } catch {
      // ignore broken cookie
    }
    res.clearCookie(COOKIE_NAME);
  }

  res.flash = (type, message) => {
    res.cookie(COOKIE_NAME, JSON.stringify({ type, message }), {
      httpOnly: true,
      sameSite: 'strict',
      signed: true,
      maxAge: 60 * 1000,
    });
  };
  next();
}

module.exports = { flashMiddleware };
