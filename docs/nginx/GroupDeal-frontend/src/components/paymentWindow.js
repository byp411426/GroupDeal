const POPUP_BLOCKED_MESSAGE = '支付宝收银台被浏览器拦截，请允许本站打开新窗口后重试'

export function openPaymentWindow(openWindow) {
  const payWindow = openWindow()
  if (!payWindow) {
    throw new Error(POPUP_BLOCKED_MESSAGE)
  }

  payWindow.document.open()
  payWindow.document.write(`<!doctype html>
<html lang="zh-CN">
  <head><meta charset="utf-8"><title>正在打开支付宝收银台</title></head>
  <body style="font-family:sans-serif;text-align:center;padding-top:20vh;color:#666">
    正在创建支付订单，请稍候……
  </body>
</html>`)
  payWindow.document.close()
  return payWindow
}

export function writePayForm(payWindow, payFormHtml) {
  if (!payWindow || payWindow.closed) {
    throw new Error(POPUP_BLOCKED_MESSAGE)
  }
  if (typeof payFormHtml !== 'string' || !payFormHtml.trim()) {
    throw new Error('支付服务没有返回支付宝支付表单')
  }

  payWindow.document.open()
  payWindow.document.write(payFormHtml)
  payWindow.document.close()
}

export function closePaymentWindow(payWindow) {
  try {
    if (payWindow && !payWindow.closed) {
      payWindow.close()
    }
  } catch (_) {
    // 支付页跳转至跨域页面后，浏览器可能限制窗口属性访问。
  }
}

export function extractOutTradeNo(payFormHtml, fallback = '') {
  const match = payFormHtml?.match(/out_trade_no(?:&quot;|")\s*:\s*(?:&quot;|")(\d+)/)
  return match?.[1] || fallback
}
