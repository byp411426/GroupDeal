const PAID_STATUS_NAMES = new Set(['COMPLETE', 'GROUPING', 'PAID'])

/**
 * 兼容 GroupDeal 当前订单列表的数字状态，以及旧接口可能返回的枚举名称。
 * PAY_WAIT/CREATE 都表示尚未支付，不能当成支付成功。
 */
export function isOrderPaid(order) {
  if (!order) return false

  if (Number(order.status) === 1 || Number(order.tradeOrderStatus) === 1) {
    return true
  }

  const statusName = String(order.tradeOrderStatus || '').toUpperCase()
  return PAID_STATUS_NAMES.has(statusName)
}
