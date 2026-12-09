const express = require('express');
const { callApi, errorMessage } = require('../api');
const { requireLogin, sessionExpired } = require('../session');

const router = express.Router();

router.get('/', (req, res) => {
  res.redirect(req.user ? '/dashboard' : '/login');
});

router.get('/dashboard', requireLogin, async (req, res) => {
  const result = await callApi('GET', '/api/dashboard', { token: req.user.token });
  if (result.status === 401) return sessionExpired(req, res, errorMessage(result));

  res.render('dashboard', { title: 'Dashboard', message: result.data.message });
});

// only Administrators get a 200 from the API, everyone else gets 403
router.get('/settings', requireLogin, async (req, res) => {
  const result = await callApi('GET', '/api/settings', { token: req.user.token });
  if (result.status === 401) return sessionExpired(req, res, errorMessage(result));

  res.status(result.status).render('settings', {
    title: 'Settings',
    allowed: result.ok,
    message: errorMessage(result, 'Access denied'),
  });
});

module.exports = router;
