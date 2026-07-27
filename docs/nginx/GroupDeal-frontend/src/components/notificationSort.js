function toTimestamp(value) {
  const timestamp = value ? new Date(value).getTime() : 0
  return Number.isFinite(timestamp) ? timestamp : 0
}

export function sortNewestFirst(items = []) {
  return [...items].sort((left, right) => {
    const timeDifference = toTimestamp(right.createTime) - toTimestamp(left.createTime)
    if (timeDifference !== 0) return timeDifference

    return String(right.notificationId || right.requestId || '')
      .localeCompare(String(left.notificationId || left.requestId || ''))
  })
}
