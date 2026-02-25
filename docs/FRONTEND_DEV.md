# GroupDeal 拼团前端开发详解

> 本文档面向只了解 HTML/JS/CSS 的读者，从零讲清楚 React 是什么、为什么这样设计、每个功能是怎么一步步想出来并写出来的。

---

# 第一部分：React 前置知识

> 在看代码之前，你必须先理解 React 的核心思想。这一部分用你已经熟悉的 HTML/JS/CSS 来类比讲解。

## 1.1 React 是什么？和原生 JS 有什么区别？

### 原生 JS 的做法

假设你要做一个计数器，点击按钮数字加 1。用原生 JS 你会这样写：

```html
<!-- HTML -->
<span id="count">0</span>
<button onclick="add()">+1</button>

<script>
  let count = 0;
  function add() {
    count++;
    // 手动找到 DOM 元素，手动更新它的内容
    document.getElementById('count').innerText = count;
  }
</script>
```

这里有一个核心问题：**你需要手动维护"数据"和"界面"的同步**。
数据变了（count++），你必须自己去找到对应的 DOM 元素，手动更新它。
页面越复杂，这种手动同步就越容易出错、越难维护。

### React 的做法

React 的核心思想是：**界面 = f(数据)**。
你只需要描述"当数据是 X 时，界面长什么样"，React 会自动帮你更新 DOM。

```jsx
import { useState } from 'react'

function Counter() {
  const [count, setCount] = useState(0)  // 声明一个"响应式"数据

  return (
    <div>
      <span>{count}</span>
      {/* 只需要改数据，界面自动更新 */}
      <button onClick={() => setCount(count + 1)}>+1</button>
    </div>
  )
}
```

你不需要写 `document.getElementById`，不需要手动更新 DOM。
你只管改数据（`setCount`），React 自动重新渲染界面。

**一句话总结：原生 JS 是"命令式"（告诉浏览器怎么做），React 是"声明式"（告诉 React 界面应该长什么样）。**

---

## 1.2 组件（Component）是什么？

### 原生 JS 的痛点

假设你的页面有 10 个地方都用到了"用户卡片"（头像 + 用户名 + 按钮）。
用原生 HTML，你要复制粘贴 10 次相同的 HTML 结构。
如果要改样式，你要改 10 个地方。

### React 的解法：组件

组件就是**可复用的 UI 单元**，把 HTML 结构、JS 逻辑、CSS 样式打包在一起。

```jsx
// 定义一个"用户卡片"组件
function UserCard({ username, avatar }) {
  return (
    <div className="user-card">
      <img src={avatar} />
      <span>{username}</span>
      <button>关注</button>
    </div>
  )
}

// 使用 10 次，只需要写 10 行
<UserCard username="小傅哥" avatar="/img1.png" />
<UserCard username="李二狗" avatar="/img2.png" />
// ...
```

**类比：组件就像 Java 里的类，你定义一次，可以实例化多次。**

在我们的项目里，每个文件就是一个组件：
- `Carousel.jsx` = 轮播图组件
- `PaymentModal.jsx` = 支付弹窗组件
- `GroupItem`（在 ProductPage.jsx 里）= 单条拼团记录组件

---

## 1.3 JSX 是什么？

JSX 是 React 发明的一种语法，让你可以**在 JavaScript 里直接写 HTML**。

```jsx
// 这是 JSX，看起来像 HTML，但它是 JavaScript
const element = <h1 className="title">你好</h1>
```

**注意几个和 HTML 不同的地方：**

| HTML 写法 | JSX 写法 | 原因 |
|-----------|----------|------|
| `class="box"` | `className="box"` | `class` 是 JS 关键字，所以改名 |
| `onclick="fn()"` | `onClick={fn}` | 事件名用驼峰，值用 `{}` 包裹 |
| `<img src="x">` | `<img src="x" />` | JSX 要求标签必须关闭 |
| `<!-- 注释 -->` | `{/* 注释 */}` | JSX 注释用花括号包裹 |

**花括号 `{}` 的作用：在 JSX 里插入 JavaScript 表达式**

```jsx
const name = "小傅哥"
const price = 80

// 花括号里可以放变量、运算、函数调用
return (
  <div>
    <p>用户：{name}</p>
    <p>价格：¥{price * 0.8}</p>
    <p>时间：{new Date().toLocaleDateString()}</p>
    {/* 条件渲染：price > 50 才显示这段 */}
    {price > 50 && <span>高价商品</span>}
  </div>
)
```

**JSX 最终会被编译成普通 JS**，你写的 `<div>` 实际上变成了 `React.createElement('div', ...)`。
你不需要理解编译过程，只需要知道：**JSX 就是"更好写的 HTML"，可以直接嵌入 JS 变量和逻辑**。

---

## 1.4 useState —— 让数据变化时界面自动更新

这是 React 最核心的概念，必须彻底理解。

### 为什么不能直接用普通变量？

```jsx
function Counter() {
  let count = 0  // ❌ 普通变量

  return (
    <div>
      <span>{count}</span>
      <button onClick={() => { count++; console.log(count) }}>+1</button>
    </div>
  )
}
```

上面的代码，点击按钮后 `count` 确实变了（console 能看到），但**界面不会更新**。
原因：React 不知道 `count` 变了，它不会重新渲染这个组件。

### useState 的解法

```jsx
import { useState } from 'react'

function Counter() {
  // useState(0) 返回两个东西：
  // 1. count    = 当前值（初始为 0）
  // 2. setCount = 修改函数（调用它才能触发界面更新）
  const [count, setCount] = useState(0)

  return (
    <div>
      <span>{count}</span>
      {/* 调用 setCount 修改值，React 自动重新渲染 */}
      <button onClick={() => setCount(count + 1)}>+1</button>
    </div>
  )
}
```

**类比：`useState` 就像一个"被监视的变量"。**
普通变量变了，没人知道。
`useState` 的变量变了，React 立刻知道，然后重新渲染界面。

### 在我们项目里的应用

`ProductPage.jsx` 里有很多 `useState`，每一个都对应一块会变化的界面：

```jsx
const [modalOpen, setModalOpen]       = useState(false)  // 支付弹窗是否打开
const [currentUser, setCurrentUser]   = useState(...)    // 当前登录用户
const [showConfetti, setShowConfetti] = useState(false)  // 彩带是否显示
const [showUserMenu, setShowUserMenu] = useState(false)  // 下拉菜单是否展开
```

每当这些值变化，对应的界面区域就会自动更新。

---

## 1.5 useEffect —— 处理"副作用"

### 什么是副作用？

在 React 里，"副作用"指的是**组件渲染之外的操作**，比如：
- 启动定时器（`setInterval`）
- 监听事件（`addEventListener`）
- 发起网络请求（`fetch`）

这些操作不能直接写在组件函数体里，因为组件每次渲染都会重新执行函数体，
如果你在函数体里写 `setInterval`，每次渲染都会新建一个定时器，越来越多。

### useEffect 的用法

```jsx
import { useEffect } from 'react'

useEffect(() => {
  // 这里写副作用代码
  // 组件渲染完成后执行

  return () => {
    // 这里写清理代码
    // 组件从页面移除时执行（防止内存泄漏）
  }
}, [依赖项数组])
```

**第二个参数（依赖项数组）控制执行时机：**

| 写法 | 执行时机 |
|------|----------|
| `useEffect(fn, [])` | 只在组件第一次出现时执行一次（类似 `DOMContentLoaded`） |
| `useEffect(fn, [a, b])` | 组件出现时执行一次，之后每当 `a` 或 `b` 变化时再执行 |
| `useEffect(fn)` | 每次渲染后都执行（很少用） |

### 具体例子：倒计时

```jsx
function GroupItem({ group }) {
  const [remain, setRemain] = useState(group.remainSeconds)

  useEffect(() => {
    // 组件出现时，启动一个每秒减 1 的定时器
    const timer = setInterval(() => {
      setRemain(prev => prev - 1)
    }, 1000)

    // 返回清理函数：组件消失时，清除定时器
    // 如果不清除，定时器会一直跑，造成内存泄漏
    return () => clearInterval(timer)
  }, [])  // 空数组 = 只在组件出现时启动一次

  return <span>{remain} 秒</span>
}
```

**类比：`useEffect` 就像 `window.onload` 的升级版，但更精确地控制"什么时候执行、什么时候清理"。**

---

## 1.6 Props —— 父组件向子组件传数据

### 类比：函数参数

Props 就是组件的"参数"。父组件调用子组件时，通过 Props 传入数据。

```jsx
// 子组件：接收 Props
function GroupItem({ username, remainSeconds, onJoin }) {
  //                  ↑ 解构赋值，从 props 对象里取出这三个属性
  return (
    <div>
      <span>{username}</span>
      <span>{remainSeconds} 秒</span>
      <button onClick={onJoin}>加入</button>
    </div>
  )
}

// 父组件：传入 Props
function ProductPage() {
  const handleJoin = () => { alert('加入拼团') }

  return (
    <GroupItem
      username="小傅哥"
      remainSeconds={359}
      onJoin={handleJoin}   // 传函数也可以，子组件调用它通知父组件
    />
  )
}
```

**注意：Props 是单向的，只能从父传子，子组件不能直接修改 Props。**
如果子组件需要通知父组件（比如"我被点击了"），通过传入一个函数 Prop 来实现（如上面的 `onJoin`）。

---

## 1.7 条件渲染 —— 根据数据决定显示什么

原生 JS 里你会用 `if` 判断然后操作 DOM。React 里直接在 JSX 里写条件：

```jsx
// 方式一：三元运算符（有两种情况）
{isLoggedIn ? <span>已登录</span> : <button>登录</button>}

// 方式二：&& 短路（只有一种情况，条件不满足就什么都不显示）
{showConfetti && <Confetti />}

// 方式三：提前 return（组件整体不渲染）
function PaymentModal({ isOpen }) {
  if (!isOpen) return null  // 不渲染任何东西
  return <div>弹窗内容</div>
}
```

在我们项目里，导航栏的登录/退出按钮就用了方式一：
```jsx
{currentUser ? (
  <div>用户名下拉菜单</div>   // 已登录：显示用户名
) : (
  <button>登录</button>       // 未登录：显示登录按钮
)}
```

---

## 1.8 列表渲染 —— 用数组生成多个元素

原生 JS 里你会用 `for` 循环拼接 HTML 字符串。React 里用数组的 `.map()` 方法：

```jsx
const groups = [
  { id: 1, username: '小傅哥' },
  { id: 2, username: '李二狗' },
]

// .map() 把每个数据项转换成一个 JSX 元素
return (
  <div>
    {groups.map(group => (
      // key 是必须的，帮助 React 识别哪个元素变了
      <GroupItem key={group.id} group={group} />
    ))}
  </div>
)
```

**`key` 属性**：React 用它来追踪列表里每个元素的身份。
必须是唯一的，通常用数据的 `id`。不写 `key` 会有警告，且可能出现渲染 bug。

---

## 1.9 useRef —— 不触发渲染的"引用"

有时候你需要保存一个值，但不希望它变化时触发界面重新渲染。这时用 `useRef`。

```jsx
const touchStartX = useRef(0)  // 初始值 0

// 修改 ref 的值：通过 .current 属性
touchStartX.current = 100  // 不会触发重新渲染

// 读取 ref 的值
console.log(touchStartX.current)  // 100
```

**两个典型用途：**

1. **保存不需要触发渲染的中间值**（如触摸起始坐标）
2. **获取 DOM 元素的引用**（类似 `document.getElementById`）

```jsx
const menuRef = useRef(null)

// 绑定到 DOM 元素
<div ref={menuRef}>下拉菜单</div>

// 之后可以访问这个 DOM 元素
menuRef.current  // 就是那个 <div> 的 DOM 节点
menuRef.current.contains(someElement)  // 判断某元素是否在菜单内部
```

---

# 第二部分：项目架构设计思路

## 2.1 为什么要拆分成多个组件？

拿我们的商品详情页来说，如果把所有代码写在一个文件里，这个文件会有 500+ 行，
找一个 bug 要翻很久，改一个功能容易影响其他功能。

**拆分原则：一个组件只做一件事。**

```
ProductPage（商品详情页）
├── Carousel（轮播图）—— 只负责图片切换
├── GroupProgress（进度条）—— 只负责显示拼团进度
├── GroupItem × 3（拼团条目）—— 只负责单条拼团的倒计时和按钮
├── PaymentModal（支付弹窗）—— 只负责支付流程
├── Confetti（彩带）—— 只负责庆祝动画
└── PurchaseTicker（购买通知）—— 只负责滚动通知
```

每个组件独立开发、独立测试，互不干扰。

## 2.2 数据流向

React 的数据流是**单向的**：从父组件流向子组件（通过 Props）。

```
ProductPage（持有所有核心状态）
│
├── modalOpen ──────────────→ PaymentModal（isOpen prop）
├── showConfetti ───────────→ Confetti（active prop）
├── currentUser ────────────→ 导航栏（条件渲染）
│
└── 子组件通过回调函数通知父组件：
    GroupItem.onJoin() ──────→ ProductPage.handleJoinGroup()
    PaymentModal.onConfirm() → ProductPage.handlePayConfirm()
```

**为什么状态放在父组件？**
因为多个子组件需要共享同一份数据。比如 `modalOpen` 同时影响"弹窗是否显示"和"支付金额是多少"，
所以放在父组件 `ProductPage` 里统一管理。

## 2.3 路由设计

我们有两个页面：商品详情页（`/`）和登录页（`/login`）。

用 React Router v6 管理，配置在 `App.jsx`：

```jsx
<Routes>
  <Route path="/"      element={<ProductPage />} />
  <Route path="/login" element={<LoginPage />} />
</Routes>
```

**登录跳转的设计思路：**
用户点击购买 → 检查是否登录 → 未登录则跳转到 `/login`，
同时把"来源页"（`/`）通过 `state` 传给登录页，
登录成功后，登录页读取这个 `state`，跳回来源页。

这样用户体验更好：登录后直接回到刚才的页面，不需要重新找商品。

---

# 第三部分：各功能实现思路

> 这一部分讲的是"开发者视角"：面对一个需求，先想什么，再怎么写。

## 3.1 轮播图（Carousel）

**文件：`src/components/Carousel.jsx`**

### 第一步：想清楚要实现什么效果

- 同时只显示一张图片
- 每 3 秒自动切换到下一张
- 用户可以左右滑动手动切换
- 底部有圆点指示当前是第几张

### 第二步：想清楚数据结构

需要知道"当前显示第几张"，这是一个会变化的值，所以用 `useState`：
```jsx
const [currentIndex, setCurrentIndex] = useState(0)  // 0 = 第一张
```

### 第三步：想清楚布局方案

**方案 A（不推荐）**：每次切换时，隐藏当前图片，显示下一张（用 `display: none`）。
缺点：没有滑动动画，体验差。

**方案 B（采用）**：把所有图片横向排成一排，通过移动这一排来实现切换。

```
可视窗口（overflow: hidden，只露出一张图的宽度）
┌──────────────────┐
│    [图片1]       │  ← 用户看到的
└──────────────────┘

图片轨道（宽度 = 3 × 100%，三张图横向排列）
┌──────────┬──────────┬──────────┐
│  [图片1] │  [图片2] │  [图片3] │
└──────────┴──────────┴──────────┘
     ↑
  translateX(0)      → 显示图片1
  translateX(-33.3%) → 显示图片2
  translateX(-66.6%) → 显示图片3
```

CSS 的 `transition` 属性让移动过程有动画效果。

### 第四步：实现自动轮播

用 `useEffect` 启动定时器，每 3 秒把 `currentIndex` 加 1：

```jsx
useEffect(() => {
  const timer = setInterval(() => {
    // (prev + 1) % 3 实现循环：0→1→2→0→1→2...
    setCurrentIndex(prev => (prev + 1) % images.length)
  }, 3000)
  return () => clearInterval(timer)  // 组件消失时清除定时器
}, [])
```

### 第五步：实现触摸滑动

手机触摸事件有三个：`onTouchStart`（手指按下）、`onTouchMove`（移动）、`onTouchEnd`（抬起）。

思路：记录手指按下时的 X 坐标，抬起时计算位移，判断是左滑还是右滑：

```jsx
const touchStartX = useRef(0)  // 用 ref 保存，不需要触发渲染

const handleTouchStart = (e) => {
  touchStartX.current = e.touches[0].clientX  // 记录起始 X
}

const handleTouchEnd = (e) => {
  const deltaX = e.changedTouches[0].clientX - touchStartX.current
  if (deltaX > 50) goPrev()       // 右滑超过 50px → 上一张
  else if (deltaX < -50) goNext() // 左滑超过 50px → 下一张
  // 50px 是阈值，避免轻微抖动误触发
}
```

---

## 3.2 登录状态管理（Cookie）

**文件：`src/utils/auth.js`**

### 为什么需要登录状态持久化？

用户登录后，如果刷新页面，登录状态不能丢失。
普通的 JS 变量在刷新后会重置，所以需要把登录信息存到浏览器里。

### 存储方案对比

| 方案 | 特点 | 是否采用 |
|------|------|----------|
| Cookie | 可设置过期时间，7天后自动失效 | ✅ 采用 |
| localStorage | 永久存储，不会自动过期 | ❌ |
| sessionStorage | 关闭标签页就清除 | ❌ |

### 实现思路

用 `js-cookie` 库操作 Cookie（比原生 `document.cookie` 更简洁）：

```js
// 登录：把用户信息序列化成 JSON 字符串存入 Cookie
Cookies.set('groupdeal_user',
  JSON.stringify({ username, loginTime: Date.now() }),
  { expires: 7 }  // 7天后自动过期
)

// 读取：解析 JSON 字符串
const raw = Cookies.get('groupdeal_user')
return raw ? JSON.parse(raw) : null

// 退出：删除 Cookie
Cookies.remove('groupdeal_user')
```

### 在页面里的使用

`ProductPage.jsx` 初始化时读取 Cookie，决定显示"登录"还是"用户名"：
```jsx
// useState 的初始值直接调用 getCurrentUser()
const [currentUser, setCurrentUser] = useState(getCurrentUser())
```

---

## 3.3 导航栏登录/退出按钮

**文件：`src/pages/ProductPage.jsx`，导航栏部分**

### 需求分析

- 未登录：右上角显示「登录」按钮，点击跳转登录页
- 已登录：右上角显示「👤 用户名 ▼」，点击展开下拉菜单
- 下拉菜单里有「退出登录」
- 点击菜单外部，下拉菜单自动关闭

### 实现思路

**条件渲染**：根据 `currentUser` 是否为 null 决定显示哪个：
```jsx
{currentUser ? <用户菜单 /> : <登录按钮 />}
```

**下拉菜单的显示/隐藏**：用一个 `boolean` 状态控制：
```jsx
const [showUserMenu, setShowUserMenu] = useState(false)
// 点击用户名按钮时切换
onClick={() => setShowUserMenu(v => !v)}
// 菜单显示时渲染，隐藏时不渲染
{showUserMenu && <div className="nav-dropdown">...</div>}
```

**点击外部关闭**：这是一个经典需求，思路是：
1. 给菜单容器绑定一个 `ref`（获取它的 DOM 节点）
2. 在 `document` 上监听全局点击事件
3. 每次点击时，判断点击位置是否在菜单内部
4. 如果在外部，关闭菜单

```jsx
const menuRef = useRef(null)

useEffect(() => {
  const handleClickOutside = (e) => {
    // menuRef.current.contains(e.target)
    // 意思是：被点击的元素（e.target）是否是菜单的子元素？
    if (menuRef.current && !menuRef.current.contains(e.target)) {
      setShowUserMenu(false)
    }
  }
  document.addEventListener('mousedown', handleClickOutside)
  // 清理：组件消失时移除监听，防止内存泄漏
  return () => document.removeEventListener('mousedown', handleClickOutside)
}, [])
```

**退出登录**：调用 `logout()` 清除 Cookie，然后把 `currentUser` 状态设为 null，
界面自动切换回"登录"按钮：
```jsx
const handleLogout = () => {
  logout()              // 清除 Cookie
  setCurrentUser(null)  // 更新状态，触发界面重新渲染
  setShowUserMenu(false)
}
```

---

## 3.4 拼团进度条（带入场动画）

**文件：`src/pages/ProductPage.jsx`，`GroupProgress` 组件**

### 需求分析

- 显示"已有 76 人参与，目标 100 人"
- 进度条从 0 动画填充到 76%（入场动画，让用户感受到"快满了"的紧迫感）
- 超过 70% 时进度条变红色

### 实现思路

**进度条本身**：一个灰色背景的 div（轨道），里面有一个红色 div（填充），
通过控制填充 div 的 `width` 来表示进度：

```css
.progress-track { width: 100%; background: #f0f0f0; }
.progress-fill  { height: 8px; background: orange; }
```

```jsx
<div className="progress-track">
  <div className="progress-fill" style={{ width: `${percent}%` }} />
</div>
```

**入场动画的关键技巧**：

直接设置 `width: 76%` 不会有动画，因为元素一出现就是 76%。
要有动画，需要：
1. 元素出现时 `width: 0`
2. 稍后把 `width` 改为 `76%`
3. CSS `transition` 让这个变化有过渡效果

```jsx
const [width, setWidth] = useState(0)  // 初始宽度 0

useEffect(() => {
  // 延迟 300ms，确保 DOM 已渲染，transition 能生效
  // 如果不延迟，React 可能在同一帧内完成 0→76% 的变化，看不到动画
  const t = setTimeout(() => setWidth(percent), 300)
  return () => clearTimeout(t)
}, [])
```

```css
.progress-fill {
  transition: width 1.2s cubic-bezier(0.4, 0, 0.2, 1);
  /* cubic-bezier 是缓动函数，让动画先快后慢，更自然 */
}
```

**超过 70% 变色**：通过条件添加 CSS class：
```jsx
<div className={`progress-fill ${percent >= 70 ? 'urgent' : ''}`} />
```
```css
.progress-fill.urgent { background: linear-gradient(90deg, #e53935, #c62828); }
```

---

## 3.5 倒计时（GroupItem）

**文件：`src/pages/ProductPage.jsx`，`GroupItem` 组件**

### 需求分析

每条拼团记录有独立的倒计时，每秒减 1，减到 0 时按钮变灰禁用。

### 实现思路

每个 `GroupItem` 组件维护自己的倒计时状态：

```jsx
function GroupItem({ group }) {
  const [remain, setRemain] = useState(group.remainSeconds)

  useEffect(() => {
    if (remain <= 0) return  // 已经到 0，不启动定时器

    const timer = setInterval(() => {
      setRemain(prev => {
        if (prev <= 1) {
          clearInterval(timer)  // 到 0 时停止
          return 0
        }
        return prev - 1
      })
    }, 1000)

    return () => clearInterval(timer)
  }, [])
```

**一个重要细节**：为什么用 `setRemain(prev => prev - 1)` 而不是 `setRemain(remain - 1)`？

这是 React 的"闭包陷阱"：
- `setInterval` 的回调函数在创建时"捕获"了 `remain` 的值（比如 359）
- 之后每次执行，它看到的 `remain` 还是 359（因为闭包）
- 所以 `setRemain(remain - 1)` 每次都是 `setRemain(358)`，永远不会减少

用函数式更新 `setRemain(prev => prev - 1)` 可以避免这个问题：
- `prev` 是 React 传入的最新值，不受闭包影响
- 每次执行都能拿到真正的当前值

---

## 3.6 支付弹窗（PaymentModal）

**文件：`src/components/PaymentModal.jsx`**

### 需求分析

- 点击购买按钮后弹出
- 显示支付金额和二维码
- 点击「取消」或遮罩层关闭
- 点击「支付完成」触发结算

### 弹窗的通用设计模式

弹窗是一个非常常见的 UI 模式，React 里的标准做法是：

1. **父组件持有"是否显示"的状态**（`modalOpen`）
2. **父组件把状态和回调传给弹窗组件**（`isOpen`、`onClose`、`onConfirm`）
3. **弹窗组件根据 `isOpen` 决定是否渲染**

```jsx
// 父组件
const [modalOpen, setModalOpen] = useState(false)

<button onClick={() => setModalOpen(true)}>购买</button>
<PaymentModal
  isOpen={modalOpen}
  onClose={() => setModalOpen(false)}
  onConfirm={handlePayConfirm}
/>

// 弹窗组件
function PaymentModal({ isOpen, onClose, onConfirm }) {
  if (!isOpen) return null  // 关键：不显示时直接返回 null，不渲染 DOM
  return <div>弹窗内容</div>
}
```

**为什么不用 CSS `display: none` 来隐藏？**
`return null` 完全不渲染 DOM，性能更好。
`display: none` 只是视觉上隐藏，DOM 还在，占用内存。

### 点击遮罩关闭

遮罩层是弹窗背后的半透明黑色背景。点击它应该关闭弹窗，但点击弹窗内容区域不应该关闭。

```jsx
const handleOverlayClick = (e) => {
  // e.target：实际被点击的元素
  // e.currentTarget：绑定了事件的元素（遮罩层本身）
  // 只有两者相同时（即直接点击了遮罩，而不是点击了遮罩上的子元素），才关闭
  if (e.target === e.currentTarget) onClose()
}

<div className="modal-overlay" onClick={handleOverlayClick}>
  <div className="modal-card">
    {/* 弹窗内容，点击这里不会触发 handleOverlayClick */}
  </div>
</div>
```

---

## 3.7 彩带庆祝动画（Confetti）

**文件：`src/components/Confetti.jsx` + `Confetti.css`**

### 需求分析

支付成功后，屏幕上出现彩带从顶部飘落，4 秒后消失。

### 实现思路

**不用任何第三方库，纯 CSS + React 实现。**

**第一步：想清楚视觉效果**
- 60 个彩色小方块/圆形
- 从屏幕顶部随机位置开始
- 以不同速度、不同角度飘落到底部
- 同时旋转

**第二步：用 CSS keyframe 描述单个彩带的运动**

```css
@keyframes confettiFall {
  0%   { transform: translateY(-20px) rotate(0deg);   opacity: 1; }
  100% { transform: translateY(110vh) rotate(720deg); opacity: 0; }
}
```

**第三步：用 JS 生成 60 个彩带，每个有随机属性**

```jsx
const pieces = Array.from({ length: 60 }, (_, i) => ({
  color: COLORS[i % COLORS.length],  // 颜色循环取
  left: Math.random() * 100,          // 水平位置：0~100%
  delay: Math.random() * 1.5,         // 动画延迟：0~1.5秒（让彩带不同时落下）
  duration: 2 + Math.random() * 2,    // 动画时长：2~4秒
  size: 6 + Math.random() * 8,        // 大小：6~14px
}))
```

**第四步：把随机属性通过 `style` 传给每个彩带**

```jsx
{pieces.map(p => (
  <div
    key={p.id}
    className="confetti-piece"
    style={{
      left: `${p.left}%`,
      backgroundColor: p.color,
      width: `${p.size}px`,
      height: `${p.size}px`,
      animationDelay: `${p.delay}s`,
      animationDuration: `${p.duration}s`,
    }}
  />
))}
```

**第五步：水平漂移效果**

只有垂直下落太单调，加上水平漂移更真实。
用 CSS 自定义属性（CSS Variable）把漂移方向传给 keyframe：

```jsx
// JS 里设置 CSS 变量
style={{ '--drift': Math.random() > 0.5 ? 1 : -1 }}

// CSS keyframe 里使用这个变量
@keyframes confettiFall {
  100% {
    transform: translateY(110vh)
               translateX(calc(var(--drift) * 80px))  /* 向左或向右漂移 80px */
               rotate(720deg);
  }
}
```

**第六步：4 秒后自动清除**

```jsx
useEffect(() => {
  if (active) {
    const t = setTimeout(() => onDone(), 4000)
    return () => clearTimeout(t)
  }
}, [active])
```

---

## 3.8 实时购买通知浮窗（PurchaseTicker）

**文件：`src/components/PurchaseTicker.jsx`**

### 需求分析

左下角每隔 4 秒显示一条"XX 刚刚购买了"的通知，带滑入/滑出动画。

### 实现思路

**第一步：数据**

预设 8 条模拟消息，循环播放：
```js
const MESSAGES = [
  { user: '小明同学', action: '刚刚开团购买了', time: '1秒前' },
  // ...
]
```

**第二步：状态**

需要两个状态：
- `index`：当前显示第几条消息
- `visible`：当前消息是否可见（控制动画）

```jsx
const [index, setIndex] = useState(0)
const [visible, setVisible] = useState(true)
```

**第三步：定时切换逻辑**

切换时不能直接换内容，要先播放"滑出"动画，再换内容，再播放"滑入"动画：

```
当前消息显示中（visible=true）
    ↓ 4秒后
setVisible(false)  → 触发滑出动画（0.4秒）
    ↓ 0.4秒后
setIndex(下一条)   → 换内容
setVisible(true)   → 触发滑入动画
```

```jsx
setInterval(() => {
  setVisible(false)                    // 触发滑出
  setTimeout(() => {
    setIndex(prev => (prev + 1) % MESSAGES.length)
    setVisible(true)                   // 触发滑入
  }, 400)                              // 等滑出动画结束（0.4s）
}, 4000)
```

**第四步：CSS 动画**

用 CSS `transition` + 切换 class 实现滑入/滑出：

```css
.purchase-ticker {
  transition: transform 0.4s, opacity 0.4s;
}
.ticker-in  { transform: translateX(0);    opacity: 1; }  /* 正常位置 */
.ticker-out { transform: translateX(-120%); opacity: 0; }  /* 向左移出 */
```

```jsx
<div className={`purchase-ticker ${visible ? 'ticker-in' : 'ticker-out'}`}>
```

---

## 3.9 购买按钮脉冲光晕

**文件：`src/pages/ProductPage.css`**

### 实现思路

这是纯 CSS 实现，不需要 JS。

用 `box-shadow` 从 0 扩散到 10px 再消失，模拟心跳效果：

```css
@keyframes btnPulse {
  0%   { box-shadow: 0 0 0 0px  rgba(229, 57, 53, 0.5); }
  50%  { box-shadow: 0 0 0 10px rgba(229, 57, 53, 0);   }
  100% { box-shadow: 0 0 0 0px  rgba(229, 57, 53, 0);   }
}

.btn-group.pulse {
  animation: btnPulse 2s ease-in-out infinite;
}
```

`box-shadow` 的四个值：`x偏移 y偏移 模糊半径 扩散半径 颜色`。
这里 x/y 都是 0（不偏移），模糊半径是 0（清晰边缘），扩散半径从 0 变到 10px（向外扩散）。

---

# 第四部分：项目文件索引

| 文件 | 作用 |
|------|------|
| `src/main.jsx` | 应用入口，把 React 挂载到 `index.html` 的 `#root` 节点 |
| `src/App.jsx` | 路由配置，定义 `/` 和 `/login` 对应哪个页面组件 |
| `src/index.css` | 全局样式，移动端适配（最大宽度 480px） |
| `src/utils/auth.js` | Cookie 操作工具函数（login/logout/getCurrentUser/isLoggedIn） |
| `src/pages/ProductPage.jsx` | 商品详情页，包含 GroupProgress 和 GroupItem 子组件 |
| `src/pages/ProductPage.css` | 商品详情页样式，包含进度条、价格栏、脉冲按钮动画 |
| `src/pages/LoginPage.jsx` | 登录页，表单处理、Cookie 写入、跳转逻辑 |
| `src/pages/LoginPage.css` | 登录页样式，渐变背景 + 白色卡片 |
| `src/components/Carousel.jsx` | 轮播图组件，自动轮播 + 触摸滑动 |
| `src/components/Carousel.css` | 轮播图样式，overflow:hidden + translateX 布局 |
| `src/components/PaymentModal.jsx` | 支付弹窗，底部滑入动画 + 遮罩关闭 |
| `src/components/PaymentModal.css` | 支付弹窗样式，微信支付风格 |
| `src/components/Confetti.jsx` | 彩带动画，60个随机彩带 + CSS keyframe |
| `src/components/Confetti.css` | 彩带动画样式，confettiFall keyframe |
| `src/components/PurchaseTicker.jsx` | 购买通知浮窗，定时切换 + 滑入滑出 |
| `src/components/PurchaseTicker.css` | 购买通知样式，左下角固定定位 |
| `public/images/` | 商品图片和支付二维码（静态资源） |

---

# 第五部分：启动与部署

```bash
# 进入前端目录
cd docs/nginx/GroupDeal-frontend

# 首次运行：安装依赖（需要 Node.js v18+）
npm install

# 启动开发服务器（自动打开浏览器，访问 http://localhost:3000）
npm run dev

# 构建生产版本（输出到 dist/ 目录）
npm run build
```

**部署到 Nginx**（生产环境）：

```nginx
server {
    listen 80;
    root /path/to/GroupDeal-frontend/dist;
    index index.html;

    # 关键配置：SPA 路由支持
    # 用户直接访问 /login 时，Nginx 找不到这个文件，
    # 需要返回 index.html，让前端 Router 处理路由
    location / {
        try_files $uri $uri/ /index.html;
    }
}
```
