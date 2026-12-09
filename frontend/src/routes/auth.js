const express = require('express');
const { callApi, errorMessage } = require('../api');
const { startSession, endSession, requireLogin } = require('../session');

const router = express.Router();

function redirectIfLoggedIn(req, res, next) {
  if (req.user) return res.redirect('/dashboard');
  next();
}

// ---------- Sign-up ----------

router.get('/signup', redirectIfLoggedIn, (req, res) => {
  res.render('signup', { title: 'Sign Up', values: {}, fieldErrors: {}, error: null });
});

router.post('/signup', redirectIfLoggedIn, async (req, res) => {
  const values = {
    username: (req.body.username || '').trim(),
    email: (req.body.email || '').trim(),
    password: req.body.password || '',
    userType: req.body.userType || '',
  };

  const result = await callApi('POST', '/api/auth/signup', { body: values, clientIp: req.ip });

  if (result.ok) {
    const otpInfo = result.data.otp ? ` Your OTP is ${result.data.otp}.` : '';
    res.flash('success', `${result.data.message}${otpInfo}`);
    return res.redirect(`/verify-otp?username=${encodeURIComponent(values.username)}`);
  }

  // never send the password back to the page
  delete values.password;
  res.status(result.status).render('signup', {
    title: 'Sign Up',
    values,
    fieldErrors: (result.data && result.data.fieldErrors) || {},
    error: errorMessage(result, 'Sign-up failed'),
  });
});

// ---------- OTP verification ----------

router.get('/verify-otp', redirectIfLoggedIn, (req, res) => {
  res.render('verify-otp', { title: 'Verify OTP', username: req.query.username || '', error: null });
});

router.post('/verify-otp', redirectIfLoggedIn, async (req, res) => {
  const username = (req.body.username || '').trim();
  const result = await callApi('POST', '/api/auth/verify-otp', {
    body: { username, otp: (req.body.otp || '').trim() },
  });

  if (result.ok) {
    res.flash('success', result.data.message);
    return res.redirect('/login');
  }

  const fieldErrors = (result.data && result.data.fieldErrors) || {};
  res.status(result.status).render('verify-otp', {
    title: 'Verify OTP',
    username,
    error: fieldErrors.otp || fieldErrors.username || errorMessage(result, 'Verification failed'),
  });
});

router.post('/resend-otp', redirectIfLoggedIn, async (req, res) => {
  const username = (req.body.username || '').trim();
  const result = await callApi('POST', '/api/auth/resend-otp', { body: { username } });

  if (result.ok) {
    const otpInfo = result.data.otp ? ` Your OTP is ${result.data.otp}.` : '';
    res.flash('success', `${result.data.message}.${otpInfo}`);
  } else {
    res.flash('error', errorMessage(result, 'Could not generate a new OTP'));
  }
  res.redirect(`/verify-otp?username=${encodeURIComponent(username)}`);
});

// ---------- Login / Logout ----------

router.get('/login', redirectIfLoggedIn, (req, res) => {
  res.render('login', { title: 'Login', username: '', error: null, unverified: false });
});

router.post('/login', redirectIfLoggedIn, async (req, res) => {
  const username = (req.body.username || '').trim();
  const result = await callApi('POST', '/api/auth/login', {
    body: { username, password: req.body.password || '' },
  });

  if (result.ok) {
    startSession(res, result.data);
    return res.redirect('/dashboard');
  }

  // invalid credentials are shown on the error page
  if (result.status === 401) {
    res.flash('error', errorMessage(result, 'Login Failed'));
    return res.redirect('/error');
  }

  res.status(result.status).render('login', {
    title: 'Login',
    username,
    error: errorMessage(result, 'Login Failed'),
    unverified: result.status === 403,
  });
});

router.post('/logout', requireLogin, async (req, res) => {
  const result = await callApi('POST', '/api/auth/logout', { token: req.user.token });
  endSession(res);

  const message = result.ok ? result.data.message : `${req.user.username} Logged Out`;
  res.flash('success', message);
  res.redirect('/login');
});

// ---------- Error page ----------

router.get('/error', (req, res) => {
  const flash = res.locals.flash;
  res.locals.flash = null;
  res.render('error', {
    title: 'Error',
    message: flash ? flash.message : 'Something went wrong.',
    showLogin: true,
  });
});

module.exports = router;
