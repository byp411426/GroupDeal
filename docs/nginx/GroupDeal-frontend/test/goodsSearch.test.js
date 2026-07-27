import test from 'node:test'
import assert from 'node:assert/strict'

import { buildGoodsSearchUrl, searchGoods } from '../src/api/goods.js'

test('encodes Chinese and reserved characters in the goods search URL', () => {
  const url = buildGoodsSearchUrl(' 女士 & 鞋 ', 2, 10)
  assert.equal(url, '/api/v1/goods/search?keyword=%E5%A5%B3%E5%A3%AB+%26+%E9%9E%8B&page=2&size=10')
})

test('does not send an empty goods search request', async () => {
  const originalFetch = globalThis.fetch
  globalThis.fetch = () => {
    throw new Error('fetch should not be called')
  }
  try {
    assert.deepEqual(await searchGoods('   '), [])
  } finally {
    globalThis.fetch = originalFetch
  }
})
