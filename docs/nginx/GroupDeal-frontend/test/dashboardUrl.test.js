import test from 'node:test'
import assert from 'node:assert/strict'

import { buildDashboardUrl } from '../src/api/dashboard.js'

test('dashboard request always includes the current user for backend role scoping', () => {
  assert.equal(
    buildDashboardUrl('merchant01', '20260727'),
    '/api/v1/gbm/dashboard/query_realtime_data?userId=merchant01&statDate=20260727',
  )
})
