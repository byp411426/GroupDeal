import assert from 'node:assert/strict'
import test from 'node:test'

import { reconcilePayment } from '../src/components/paymentReconcile.js'

test('支付结果必须由支付服务主动核验', async () => {
  const originalFetch = global.fetch
  global.fetch = async (url) => {
    assert.match(String(url), /query_pay_result\?outTradeNo=ORDER-1$/)
    return {
      json: async () => ({
        code: '0000',
        data: { paid: true, status: 'TRADE_SUCCESS' },
      }),
    }
  }

  try {
    assert.deepEqual(await reconcilePayment('ORDER-1'), {
      paid: true,
      status: 'TRADE_SUCCESS',
    })
  } finally {
    global.fetch = originalFetch
  }
})
