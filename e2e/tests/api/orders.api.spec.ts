import { test, expect } from '@playwright/test';

const STUDENT_ID = '202310201';

test.describe(`orders API [${STUDENT_ID}]`, () => {
  test('valid request returns 201 with id, status and total', async ({ request }) => {
    const res = await request.post('/api/orders', {
      data: { customerId: 'C-1', quantity: 2, unitPrice: 30 },
    });
    expect(res.status()).toBe(201);
    const body = await res.json();
    expect(body.id).toBeTruthy();
    expect(body.status).toBe('PAID');
    expect(body.total).toBeCloseTo(60, 2);
  });

  test('total follows the discount rule at the boundary', async ({ request }) => {
    const exact = await request.post('/api/orders', {
      data: { customerId: 'C-1', quantity: 4, unitPrice: 25 },
    });
    expect((await exact.json()).total).toBeCloseTo(100, 2);

    const above = await request.post('/api/orders', {
      data: { customerId: 'C-1', quantity: 1, unitPrice: 101 },
    });
    expect((await above.json()).total).toBeCloseTo(90.9, 2);
  });

  test('empty customer id returns 400', async ({ request }) => {
    const res = await request.post('/api/orders', {
      data: { customerId: '', quantity: 1, unitPrice: 10 },
    });
    expect(res.status()).toBe(400);
    expect(await res.text()).toContain('Customer id');
  });

  test('quantity zero returns 400', async ({ request }) => {
    const res = await request.post('/api/orders', {
      data: { customerId: 'C-1', quantity: 0, unitPrice: 10 },
    });
    expect(res.status()).toBe(400);
  });

  test('unknown order id returns 404', async ({ request }) => {
    const res = await request.get('/api/orders/does-not-exist');
    expect(res.status()).toBe(404);
  });

  test('created order can be read back', async ({ request }) => {
    const created = await request.post('/api/orders', {
      data: { customerId: 'C-9', quantity: 3, unitPrice: 10 },
    });
    const order = await created.json();

    const res = await request.get(`/api/orders/${order.id}`);
    expect(res.status()).toBe(200);
    const read = await res.json();
    expect(read.id).toBe(order.id);
    expect(read.customerId).toBe('C-9');
    expect(read.total).toBeCloseTo(30, 2);
  });
});
