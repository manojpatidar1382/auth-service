module.exports = {
  port: Number(process.env.PORT) || 3000,
  apiUrl: (process.env.API_URL || 'http://localhost:8080').replace(/\/$/, ''),
  // used to sign the session cookie; a random one is generated on each start when not set
  cookieSecret: process.env.COOKIE_SECRET,
  secureCookies: process.env.NODE_ENV === 'production',
};
