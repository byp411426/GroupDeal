import assert from 'node:assert/strict'
import test from 'node:test'

import { sortNewestFirst } from '../src/components/notificationSort.js'

test('消息中心始终按时间从新到旧排列且不修改原数组', () => {
  const notifications = [
    { notificationId: 'n1', createTime: '2026-07-27T18:52:00+08:00' },
    { notificationId: 'n3', createTime: '2026-07-27T22:47:00+08:00' },
    { notificationId: 'n2', createTime: '2026-07-27T21:50:00+08:00' },
  ]

  assert.deepEqual(
    sortNewestFirst(notifications).map(item => item.notificationId),
    ['n3', 'n2', 'n1'],
  )
  assert.equal(notifications[0].notificationId, 'n1')
})

test('相同时间使用通知编号稳定倒序', () => {
  const notifications = [
    { notificationId: '100', createTime: '2026-07-27T22:47:00+08:00' },
    { notificationId: '102', createTime: '2026-07-27T22:47:00+08:00' },
    { notificationId: '101', createTime: '2026-07-27T22:47:00+08:00' },
  ]

  assert.deepEqual(
    sortNewestFirst(notifications).map(item => item.notificationId),
    ['102', '101', '100'],
  )
})
