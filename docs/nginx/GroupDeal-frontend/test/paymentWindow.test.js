import test from 'node:test'
import assert from 'node:assert/strict'

import {
  extractOutTradeNo,
  openPaymentWindow,
  writePayForm,
} from '../src/components/paymentWindow.js'

function createFakeWindow() {
  const writes = []
  return {
    closed: false,
    writes,
    document: {
      open() {},
      write(html) { writes.push(html) },
      close() {},
    },
  }
}

test('reports a blocked popup instead of claiming that payment opened', () => {
  assert.throws(
    () => openPaymentWindow(() => null),
    /浏览器拦截/,
  )
})

test('preopens a payment window and replaces the loading page with pay form HTML', () => {
  const fakeWindow = createFakeWindow()
  const opened = openPaymentWindow(() => fakeWindow)

  writePayForm(opened, '<form id="alipay-form"></form>')

  assert.match(fakeWindow.writes[0], /正在创建支付订单/)
  assert.equal(fakeWindow.writes[1], '<form id="alipay-form"></form>')
})

test('extracts Alipay out trade number from returned form HTML', () => {
  const html = '<script>var biz = {&quot;out_trade_no&quot;:&quot;93052453701889&quot;}</script>'
  assert.equal(extractOutTradeNo(html), '93052453701889')
  assert.equal(extractOutTradeNo('', 'fallback-order'), 'fallback-order')
})
