const path = require('path');
const crypto = require('crypto');
const express = require('express');
const cookieParser = require('cookie-parser');

const config = require('./src/config');
const { loadSession } = require('./src/session');
const { flashMiddleware } = require('./src/flash');
const { ApiUnavailableError } = require('./src/api');

const authRoutes = require('./src/routes/auth');
const pageRoutes = require('./src/routes/pages');
const productRoutes = require('./src/routes/products');

const app = express();

app.set('view engine', 'ejs');
app.set('views', path.join(__dirname, 'views'));
app.disable('x-powered-by');

app.use(express.static(path.join(__dirname, 'public')));
app.use(express.urlencoded({ extended: false, limit: '20kb' }));
app.use(cookieParser(config.cookieSecret || crypto.randomBytes(32).toString('hex')));

app.use((req, res, next) => {
  res.set('X-Content-Type-Options', 'nosniff');
  res.set('X-Frame-Options', 'DENY');
  res.set('Referrer-Policy', 'same-origin');
  next();
});

app.use(loadSession);
app.use(flashMiddleware);

app.use(authRoutes);
app.use(pageRoutes);
app.use('/products', productRoutes);

app.use((req, res) => {
  res.status(404).render('error', { title: 'Not Found', message: 'The page you are looking for does not exist.' });
});

// eslint-disable-next-line no-unused-vars
app.use((err, req, res, next) => {
  if (err instanceof ApiUnavailableError) {
    return res.status(503).render('error', {
      title: 'Service Unavailable',
      message: `The backend API is not reachable at ${config.apiUrl}. Make sure the Spring Boot application is running.`,
    });
  }
  console.error(err);
  res.status(500).render('error', { title: 'Error', message: 'Something went wrong, please try again.' });
});

app.listen(config.port, () => {
  console.log(`Frontend running on http://localhost:${config.port} (API: ${config.apiUrl})`);
});
