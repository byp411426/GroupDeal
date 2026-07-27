import test from 'node:test'
import assert from 'node:assert/strict'

import { isOrderPaid } from '../src/components/paymentStatus.js'

test('recognizes the numeric paid status returned by GroupDeal', () => {
  assert.equal(isOrderPaid({ status: 1 }), true)
})

test('does not treat an unpaid order as paid', () => {
  assert.equal(isOrderPaid({ status: 0 }), false)
  assert.equal(isOrderPaid({ tradeOrderStatus: 'PAY_WAIT' }), false)
})

test('keeps compatibility with legacy paid status names', () => {
  assert.equal(isOrderPaid({ tradeOrderStatus: 'COMPLETE' }), true)
  assert.equal(isOrderPaid({ tradeOrderStatus: 'GROUPING' }), true)
})
