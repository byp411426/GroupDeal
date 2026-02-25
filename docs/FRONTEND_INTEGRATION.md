# 前后端对接测试文档

## 对接完成的功能

### 1. API 接口对接
- 创建了 `src/api/product.js` 文件，封装了三个后端接口：
  - `queryGroupBuyMarketConfig` - 查询拼团营销配置
  - `lockMarketPayOrder` - 锁单接口
  - `settlementMarketPayOrder` - 结算接口

### 2. 数据映射关系

| 前端展示 | 后端字段 | 说明 |
|---------|---------|------|
| 直降金额 | `deductionPrice` | 从 `goods.deductionPrice` 获取 |
| 参与人数 | `allTeamUserCount` | 从 `teamStatistic.allTeamUserCount` 获取 |
| 单独购买金额 | `originalPrice` | 从 `goods.originalPrice` 获取 |
| 开团购买金额 | `payPrice` | 从 `goods.payPrice` 获取 |
| 拼团列表 | `teamList` | 从 `teamList` 数组获取 |
| 剩余人数 | `targetCount - lockCount` | 计算得出 |
| 倒计时 | `validTimeCountdown` | 转换为秒数 |

### 3. 特殊处理

#### 空拼团列表
当 `teamList` 为 `null` 或空数组时，显示提示文案：
```
🎉
小伙伴，赶紧去开团吧，做村里最靓的仔。
```

#### 倒计时转换
后端返回的 `validTimeCountdown` 格式为 "HH:MM:SS"（如 "1:00:00"），前端会自动转换为秒数并进行倒计时。

## 测试步骤

### 1. 启动后端服务
确保后端服务运行在 `http://127.0.0.1:8091`

### 2. 启动前端服务
```bash
cd /Users/linnuo/IdeaProjects/java_project/GroupDeal/docs/nginx/GroupDeal-frontend
npm install  # 如果还没安装依赖
npm run dev
```

### 3. 访问页面
打开浏览器访问 `http://localhost:5173`（或 Vite 提示的端口）

### 4. 测试场景

#### 场景1：正常加载商品数据
1. 页面加载时会自动调用 `query_group_buy_market_config` 接口
2. 检查页面是否正确显示：
   - 直降金额（如：直降¥10）
   - 参与人数（如：76人再抢）
   - 拼团列表（显示用户ID、剩余人数、倒计时）
   - 单独购买金额和开团购买金额

#### 场景2：空拼团列表
1. 如果后端返回的 `teamList` 为空
2. 应该显示提示文案："小伙伴，赶紧去开团吧，做村里最靓的仔。"

#### 场景3：倒计时功能
1. 拼团列表中的倒计时应该每秒递减
2. 倒计时结束后，按钮变为不可点击状态，显示"拼单已结束"

#### 场景4：加载状态
1. 页面首次加载时显示加载动画
2. 加载失败时显示错误信息和重试按钮

## API 请求示例

### 查询商品配置
```javascript
// 请求
POST http://127.0.0.1:8091/api/v1/gbm/index/query_group_buy_market_config
Content-Type: application/json

{
  "userId": "xfg01",
  "source": "s01",
  "channel": "c01",
  "goodsId": "9890001"
}

// 响应
{
  "code": "0000",
  "info": "成功",
  "data": {
    "goods": {
      "goodsId": "9890001",
      "originalPrice": 100.00,
      "deductionPrice": 10.00,
      "payPrice": 90.00
    },
    "teamList": [
      {
        "userId": "xfg06",
        "teamId": "83992827",
        "activityId": 100123,
        "targetCount": 3,
        "completeCount": 0,
        "lockCount": 1,
        "validStartTime": 1738482721000,
        "validEndTime": 1738486321000,
        "validTimeCountdown": "1:00:00",
        "outTradeNo": "541992556240"
      }
    ],
    "teamStatistic": {
      "allTeamCount": 7,
      "allTeamCompleteCount": 1,
      "allTeamUserCount": 9
    }
  }
}
```

## 注意事项

1. **CORS 问题**：如果遇到跨域问题，需要在后端配置 CORS 允许前端域名访问
2. **用户ID**：当前使用的是 Cookie 中的用户ID，如果未登录则使用默认值 "xfg01"
3. **商品ID**：当前固定为 "9890001"，可以根据需要修改
4. **数据刷新**：支付成功后会自动重新加载商品数据

## 文件清单

### 新增文件
- `src/api/product.js` - API 接口封装

### 修改文件
- `src/pages/ProductPage.jsx` - 主页面组件，集成后端数据
- `src/pages/ProductPage.css` - 新增加载和错误状态样式

## 调试技巧

1. 打开浏览器开发者工具（F12）
2. 查看 Network 标签，检查 API 请求和响应
3. 查看 Console 标签，检查是否有错误日志
4. 使用 React DevTools 查看组件状态

## 常见问题

### Q: 页面一直显示加载中
A: 检查后端服务是否正常运行，查看 Network 标签中的请求是否成功

### Q: 显示"非法参数"错误
A: 检查请求参数是否完整，特别是 userId、goodsId 等必填字段

### Q: 倒计时不准确
A: 后端返回的 `validTimeCountdown` 格式必须是 "HH:MM:SS"，如 "1:00:00"

### Q: 拼团列表不显示
A: 检查后端返回的 `teamList` 是否为空，如果为空会显示提示文案
