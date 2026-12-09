const express = require('express');
const { callApi, errorMessage } = require('../api');
const { requireLogin, sessionExpired } = require('../session');

const router = express.Router();

router.use(requireLogin);

const SORT_OPTIONS = [
  { value: 'id,asc', label: 'Oldest first' },
  { value: 'id,desc', label: 'Newest first' },
  { value: 'name,asc', label: 'Name (A-Z)' },
  { value: 'name,desc', label: 'Name (Z-A)' },
  { value: 'price,asc', label: 'Price (low to high)' },
  { value: 'price,desc', label: 'Price (high to low)' },
  { value: 'quantity,desc', label: 'Quantity (high to low)' },
];

// ids in the URL must be numeric
router.param('id', (req, res, next, id) => {
  if (!/^\d+$/.test(id)) {
    return res.status(404).render('error', { title: 'Not Found', message: 'Product not found.' });
  }
  next();
});

router.get('/', async (req, res) => {
  const filters = {
    name: req.query.name || '',
    category: req.query.category || '',
    minPrice: req.query.minPrice || '',
    maxPrice: req.query.maxPrice || '',
    sort: req.query.sort || 'id,asc',
    size: req.query.size || '10',
  };
  const page = Math.max(Number.parseInt(req.query.page, 10) || 0, 0);

  const result = await callApi('GET', '/api/products', {
    token: req.user.token,
    query: { ...filters, page },
  });
  if (result.status === 401) return sessionExpired(req, res, errorMessage(result));

  const fieldErrors = (result.data && result.data.fieldErrors) || {};
  res.status(result.status).render('products/list', {
    title: 'Products',
    filters,
    sortOptions: SORT_OPTIONS,
    result: result.ok ? result.data : null,
    error: result.ok ? null : Object.values(fieldErrors)[0] || errorMessage(result, 'Could not load products'),
    queryFor: (newPage) => new URLSearchParams({ ...filters, page: newPage }).toString(),
  });
});

router.get('/new', (req, res) => {
  res.render('products/form', { title: 'Add Product', product: {}, fieldErrors: {}, error: null });
});

router.post('/', async (req, res) => {
  const product = productFromForm(req.body);
  const result = await callApi('POST', '/api/products', { token: req.user.token, body: product });
  if (result.status === 401) return sessionExpired(req, res, errorMessage(result));

  if (result.ok) {
    res.flash('success', `Product "${result.data.name}" created`);
    return res.redirect('/products');
  }
  renderFormError(res, result, 'Add Product', product);
});

router.get('/:id/edit', async (req, res) => {
  const result = await callApi('GET', `/api/products/${req.params.id}`, { token: req.user.token });
  if (result.status === 401) return sessionExpired(req, res, errorMessage(result));

  if (!result.ok) {
    res.flash('error', errorMessage(result, 'Product not found'));
    return res.redirect('/products');
  }
  res.render('products/form', { title: 'Edit Product', product: result.data, fieldErrors: {}, error: null });
});

router.post('/:id', async (req, res) => {
  const product = productFromForm(req.body);
  const result = await callApi('PUT', `/api/products/${req.params.id}`, { token: req.user.token, body: product });
  if (result.status === 401) return sessionExpired(req, res, errorMessage(result));

  if (result.ok) {
    res.flash('success', `Product "${result.data.name}" updated`);
    return res.redirect('/products');
  }
  renderFormError(res, result, 'Edit Product', { ...product, id: req.params.id });
});

router.post('/:id/delete', async (req, res) => {
  const result = await callApi('DELETE', `/api/products/${req.params.id}`, { token: req.user.token });
  if (result.status === 401) return sessionExpired(req, res, errorMessage(result));

  if (result.ok) {
    res.flash('success', 'Product deleted');
  } else {
    res.flash('error', errorMessage(result, 'Could not delete the product'));
  }
  res.redirect('/products');
});

function productFromForm(body) {
  const text = (value) => (typeof value === 'string' && value.trim() !== '' ? value.trim() : null);
  return {
    name: text(body.name) || '',
    description: text(body.description),
    category: text(body.category),
    price: text(body.price),
    quantity: text(body.quantity),
  };
}

function renderFormError(res, result, title, product) {
  res.status(result.status).render('products/form', {
    title,
    product,
    fieldErrors: (result.data && result.data.fieldErrors) || {},
    error: errorMessage(result, 'Could not save the product'),
  });
}

module.exports = router;
