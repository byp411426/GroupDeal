# 责任链模式详解教程

> 本教程将从工程师实际开发的视角,详细讲解项目中两种责任链模式的实现：Model1（单例模式）和Model2（多例模式）

---

## 一、整体概览

在这个项目中，实现了两种不同的责任链模式：

- **Model1（单例模式）**：位于 `GroupDeal-types/src/main/java/cn/byp/types/design/framework/link/model1/` 
- **Model2（多例模式）**：位于 `GroupDeal-types/src/main/java/cn/byp/types/design/framework/link/model2/`

### 1.1 什么是责任链模式？

责任链模式就像工厂流水线一样，一个请求从第一个处理者开始，依次传递给下一个处理者，直到有一个处理者处理完毕或者链条结束。

**简单例子：** 假设你要请假，需要经过组长 → 经理 → 总监的审批流程。每一级都可以决定是否批准，或者传递给下一级。

---

## 二、Model1（单例模式）详解

### 2.1 Model1 模块结构

```
GroupDeal-types/src/main/java/cn/byp/types/design/framework/link/model1/
├── ILogicChainArmory.java      # 责任链装配接口
├── ILogicLink.java             # 责任链节点接口
└── AbstractLogicLink.java       # 抽象责任链节点
```

### 2.2 每个类的详细解析

#### 2.2.1 ILogicChainArmory.java - 责任链装配接口

**作用：** 这是一个装配接口，定义了如何组装责任链。

```java
public interface ILogicChainArmory<T, D, R> {
    ILogicLink<T, D, R> next();                    // 获取下一个节点
    ILogicLink<T, D, R> appendNext(ILogicLink<T, D, R> next);  // 追加下一个节点
}
```

**泛型参数说明：**
- `T`：请求参数类型（比如用户ID、订单号等）
- `D`：动态上下文类型（比如用户年龄、权限等附加信息）
- `R`：返回结果类型（比如审批结果、处理结果等）

**就像搭积木一样：** 这个接口提供了两个方法来"搭建"责任链
- `next()`：查看下一块积木是什么
- `appendNext()`：把下一块积木接上去

#### 2.2.2 ILogicLink.java - 责任链节点接口

**作用：** 继承了装配接口，并增加了业务处理方法。

```java
public interface ILogicLink<T, D, R> extends ILogicChainArmory<T, D, R> {
    R apply(T requestParameter, D dynamicContext) throws Exception;
}
```

**为什么要分两个接口？**
- `ILogicChainArmory`：负责链条结构（怎么连接）
- `ILogicLink`：负责业务逻辑（怎么处理）

**分离职责的好处：** 就像汽车的发动机和变速箱分开，各司其职，维护更方便。

#### 2.2.3 AbstractLogicLink.java - 抽象责任链节点

**作用：** 提供了责任链节点的通用实现，是真正干活的基类。

```java
public abstract class AbstractLogicLink<T, D, R> implements ILogicLink<T, D, R> {
    
    private ILogicLink<T, D, R> next;  // 保存下一个节点
    
    @Override
    public ILogicLink<T, D, R> next() {
        return next;  // 返回下一个节点
    }
    
    @Override
    public ILogicLink<T, D, R> appendNext(ILogicLink<T, D, R> next) {
        this.next = next;  // 设置下一个节点
        return next;       // 返回下一个节点（方便链式调用）
    }
    
    protected R next(T requestParameter, D dynamicContext) throws Exception {
        return next.apply(requestParameter, dynamicContext);  // 调用下一个节点的处理方法
    }
}
```

**核心要点：**
1. **存储下一个节点：** 用 `private ILogicLink<T, D, R> next` 保存
2. **提供next()方法：** 让子类可以调用下一个节点
3. **链式调用：** `appendNext()` 返回下一个节点，可以实现 `.appendNext(a).appendNext(b).appendNext(c)` 这样的写法

### 2.3 Model1 的测试用例

#### 2.3.1 测试模块结构

```
GroupDeal-app/src/test/java/cn/byp/test/types/rule01/
├── factory/
│   └── Rule01TradeRuleFactory.java   # 工厂类，组装责任链
├── logic/
│   ├── RuleLogic101.java             # 第一个处理节点
│   └── RuleLogic102.java             # 第二个处理节点
└── Link01Test.java                   # 测试类
```

#### 2.3.2 RuleLogic101.java - 第一个处理节点

```java
@Service
public class RuleLogic101 extends AbstractLogicLink<String, Rule02TradeRuleFactory.DynamicContext, String> {
    
    @Override
    public String apply(String requestParameter, Rule02TradeRuleFactory.DynamicContext dynamicContext) throws Exception {
        log.info("link model01 RuleLogic101");
        return next(requestParameter, dynamicContext);  // 调用下一个节点
    }
}
```

**这个类的工作流程：**
1. 打印日志："我是第一个节点，我处理了"
2. 调用 `next()` 方法，把请求传给下一个节点
3. **注意：** 这个节点没有返回自己的结果，而是直接返回下一个节点的结果

#### 2.3.3 RuleLogic102.java - 第二个处理节点

```java
@Service
public class RuleLogic102 extends AbstractLogicLink<String, Rule02TradeRuleFactory.DynamicContext, String> {
    
    @Override
    public String apply(String requestParameter, Rule02TradeRuleFactory.DynamicContext dynamicContext) throws Exception {
        log.info("link model01 RuleLogic102");
        return "link model01 单实例链";  // 直接返回结果，不再往下传递
    }
}
```

**这个类的工作流程：**
1. 打印日志："我是第二个节点，我处理了"
2. **直接返回结果**，链条在这里终止

#### 2.3.4 Rule01TradeRuleFactory.java - 工厂类

**作用：** 负责组装责任链。

```java
@Service
public class Rule01TradeRuleFactory {
    
    @Resource
    private RuleLogic101 ruleLogic101;  // 注入第一个节点
    @Resource
    private RuleLogic102 ruleLogic102;  // 注入第二个节点
    
    public ILogicLink<String, Rule02TradeRuleFactory.DynamicContext, String> openLogicLink() {
        ruleLogic101.appendNext(ruleLogic102);  // 把101和102连起来
        return ruleLogic101;  // 返回链条的头节点
    }
}
```

**关键点 - 为什么叫"单例模式"？**

看这段代码：
```java
@Resource
private RuleLogic101 ruleLogic101;  // Spring容器中的单例Bean
@Resource
private RuleLogic102 ruleLogic102;  // Spring容器中的单例Bean
```

**Spring的@Service默认是单例的！** 这意味着：
- 整个应用只有一个 `RuleLogic101` 实例
- 整个应用只有一个 `RuleLogic102` 实例
- 每次调用 `openLogicLink()`，都会**修改同一个实例**的 `next` 指针

**问题来了：** 如果你调用两次会怎样？

```java
// 第一次调用
ruleLogic101.appendNext(ruleLogic102);  // 101.next = 102

// 第二次调用（如果你想修改链条）
ruleLogic101.appendNext(ruleLogic103);  // 101.next = 103（原来的102被覆盖了！）
```

**所以Model1只能是单例的原因：** 因为 `next` 指针存储在实例中，而实例是单例的，修改会影响全局。

#### 2.3.5 Link01Test.java - 测试类

```java
@SpringBootTest
public class Link01Test {
    
    @Resource
    public Rule01TradeRuleFactory rule01TradeRuleFactory;
    
    @Test
    public void test_model01_01() throws Exception {
        // 1. 获取组装好的责任链
        ILogicLink<String, Rule02TradeRuleFactory.DynamicContext, String> logicLink = rule01TradeRuleFactory.openLogicLink();
        
        // 2. 调用责任链处理
        String logic = logicLink.apply("123", new Rule02TradeRuleFactory.DynamicContext());
        
        // 3. 打印结果
        log.info("测试结果:{}", JSON.toJSONString(logic));
    }
}
```

**执行流程：**
1. `openLogicLink()` → 返回 `ruleLogic101`（已经连接了102）
2. `logicLink.apply("123", context)` → 调用101的apply方法
3. 101打印日志，然后调用 `next()`
4. 进入102的apply方法
5. 102打印日志，返回 `"link model01 单实例链"`
6. 结果一路返回，最终输出

**控制台输出：**
```
link model01 RuleLogic101
link model01 RuleLogic102
测试结果:"link model01 单实例链"
```

---

## 三、Model2（多例模式）详解

### 3.1 Model2 模块结构

```
GroupDeal-types/src/main/java/cn/byp/types/design/framework/link/model2/
├── chain/
│   ├── ILink.java              # 链表操作接口
│   ├── LinkedList.java         # 双向链表实现
│   └── BusinessLinkedList.java # 业务责任链（继承链表）
├── handler/
│   └── ILogicHandler.java      # 逻辑处理器接口
└── LinkArmory.java             # 链路装配器
```

### 3.2 每个类的详细解析

#### 3.2.1 ILink.java - 链表操作接口

**作用：** 定义链表的基本操作。

```java
public interface ILink<E> {
    boolean add(E e);           // 添加元素
    boolean addFirst(E e);      // 添加到头部
    boolean addLast(E e);       // 添加到尾部
    boolean remove(Object o);   // 删除元素
    E get(int index);           // 根据索引获取
    void printLinkList();       // 打印链表
}
```

**为什么需要这个接口？**

Model1是通过 `next` 指针连接节点的，**每个节点只知道下一个节点**。

Model2使用**双向链表**来存储所有节点，**链表知道所有节点**！

**类比：**
- Model1：每个人只有下一个人的电话号码（单向）
- Model2：有一个通讯录，里面存了所有人的信息（集中管理）

#### 3.2.2 LinkedList.java - 双向链表实现

**作用：** 实现标准的双向链表数据结构。

**核心概念 - 双向链表的节点：**

```java
protected static class Node<E> {
    E item;          // 存储的元素
    Node<E> next;    // 下一个节点
    Node<E> prev;    // 上一个节点（这是双向链表的特点！）
    
    public Node(Node<E> prev, E element, Node<E> next) {
        this.item = element;
        this.next = next;
        this.prev = prev;
    }
}
```

**双向链表的成员变量：**

```java
private final String name;  // 链表名称（用于区分不同的责任链）
transient int size = 0;     // 链表大小
transient Node<E> first;    // 头节点
transient Node<E> last;     // 尾节点
```

**关键方法1 - linkLast（添加到尾部）：**

```java
void linkLast(E e) {
    final Node<E> l = last;                      // 1. 获取当前的尾节点
    final Node<E> newNode = new Node<>(l, e, null);  // 2. 创建新节点（prev=原尾节点，next=null）
    last = newNode;                              // 3. 更新尾节点为新节点
    if (l == null) {                             // 4. 如果原来是空链表
        first = newNode;                         //    新节点也是头节点
    } else {
        l.next = newNode;                        // 5. 原尾节点的next指向新节点
    }
    size++;                                      // 6. 大小+1
}
```

**图解添加过程：**

```
添加前：  节点A ←→ 节点B(last)
         ↑
       first

添加E后： 节点A ←→ 节点B ←→ 节点新(last)
         ↑
       first
```

**关键方法2 - remove（删除节点）：**

```java
@Override
public boolean remove(Object o) {
    for (Node<E> x = first; x != null; x = x.next) {  // 遍历链表
        if (o.equals(x.item)) {                        // 找到要删除的元素
            unlink(x);                                 // 删除节点
            return true;
        }
    }
    return false;
}

E unlink(Node<E> x) {
    final E element = x.item;
    final Node<E> next = x.next;
    final Node<E> prev = x.prev;
    
    if (prev == null) {           // 如果删除的是头节点
        first = next;             //   头节点指向下一个
    } else {
        prev.next = next;         // 前一个节点的next跳过当前节点
        x.prev = null;            // 当前节点的prev置空
    }
    
    if (next == null) {           // 如果删除的是尾节点
        last = prev;              //   尾节点指向上一个
    } else {
        next.prev = prev;         // 下一个节点的prev跳过当前节点
        x.next = null;            // 当前节点的next置空
    }
    
    x.item = null;                // 元素置空（帮助GC）
    size--;
    return element;
}
```

**图解删除过程：**

```
删除前：  节点A ←→ 节点B ←→ 节点C
                   ↑
                删除这个

删除后：  节点A ←→ 节点C
```

**为什么需要双向链表？**
- **灵活性：** 可以从头部或尾部添加、删除
- **可维护性：** 可以动态地增加、删除节点
- **多实例：** 每个链表实例都有自己独立的节点集合

#### 3.2.3 ILogicHandler.java - 逻辑处理器接口

**作用：** 定义业务逻辑处理器的接口。

```java
public interface ILogicHandler<T, D, R> {
    
    default R next(T requestParameter, D dynamicContext) {
        return null;  // 默认实现，返回null表示不处理
    }
    
    R apply(T requestParameter, D dynamicContext) throws Exception;
}
```

**对比Model1的 `ILogicLink`：**

| 特性 | Model1 ILogicLink | Model2 ILogicHandler |
|------|-------------------|----------------------|
| 是否继承装配接口 | 是（继承ILogicChainArmory） | 否 |
| next方法 | 继承来的 | 自己定义的，默认返回null |
| 职责 | 既负责链条结构，又负责业务 | 只负责业务处理 |

**为什么Model2不需要继承装配接口？**

因为**链条结构由LinkedList管理**，处理器只需要关注业务逻辑！

**这就是职责分离：**
- `LinkedList`：管理链条结构（谁先谁后）
- `ILogicHandler`：处理业务逻辑（怎么处理）

#### 3.2.4 BusinessLinkedList.java - 业务责任链

**作用：** 继承LinkedList，实现ILogicHandler，结合链表功能和业务处理。

```java
public class BusinessLinkedList<T, D, R> extends LinkedList<ILogicHandler<T, D, R>> implements ILogicHandler<T, D, R> {
    
    public BusinessLinkedList(String name) {
        super(name);  // 调用父类构造器，设置链表名称
    }
    
    @Override
    public R apply(T requestParameter, D dynamicContext) throws Exception {
        Node<ILogicHandler<T, D, R>> current = this.first;  // 从头节点开始
        do {
            ILogicHandler<T, D, R> item = current.item;     // 获取当前节点的处理器
            R apply = item.apply(requestParameter, dynamicContext);  // 调用处理器
            if (null != apply) return apply;                 // 如果有返回值，直接返回
            
            current = current.next;                          // 移动到下一个节点
        } while (null != current);                           // 直到没有下一个节点
        
        return null;  // 所有处理器都没返回结果
    }
}
```

**执行流程：**

```
请求进入 → 第1个处理器
         ↓
       处理，返回null → 第2个处理器
                      ↓
                    处理，返回结果 → 直接返回结果
                    
（如果返回null，继续下一个；如果有结果，立即返回）
```

**关键设计点：**
1. **泛型参数：** `LinkedList<ILogicHandler<T, D, R>>`  
   - 链表存储的元素类型是 `ILogicHandler`
   - 每个节点都是一个业务处理器

2. **实现ILogicHandler：**  
   - 自己也是一个处理器
   - 可以把整个链条当作一个处理器使用

3. **遍历执行：**  
   - 从头节点开始，逐个调用处理器的 `apply` 方法
   - 如果某个处理器返回结果，立即返回
   - 如果返回null，继续下一个

#### 3.2.5 LinkArmory.java - 链路装配器

**作用：** 负责创建和装配责任链。

```java
public class LinkArmory<T, D, R> {
    
    private final BusinessLinkedList<T, D, R> logicLink;  // 责任链实例
    
    @SafeVarargs
    public LinkArmory(String linkName, ILogicHandler<T, D, R>... logicHandlers) {
        logicLink = new BusinessLinkedList<>(linkName);  // 创建链表
        for (ILogicHandler<T, D, R> logicHandler : logicHandlers) {
            logicLink.add(logicHandler);  // 依次添加处理器
        }
    }
    
    public BusinessLinkedList<T, D, R> getLogicLink() {
        return logicLink;  // 返回组装好的责任链
    }
}
```

**@SafeVarargs 注解：**
- 可变参数 `logicHandlers...` 允许传入任意数量的处理器
- `@SafeVarargs` 表示这个方法不会对可变参数做不安全的操作

**使用方式：**

```java
LinkArmory<String, Context, Response> armory = new LinkArmory<>("链条名", handler1, handler2, handler3);
BusinessLinkedList<String, Context, Response> chain = armory.getLogicLink();
```

**一行代码就能创建多个处理器的责任链！**

### 3.3 Model2 的测试用例

#### 3.3.1 测试模块结构

```
GroupDeal-app/src/test/java/cn/byp/test/types/rule02/
├── factory/
│   └── Rule02TradeRuleFactory.java   # 工厂类，使用@Bean创建多个责任链
├── logic/
│   ├── RuleLogic201.java             # 第一个处理器
│   ├── RuleLogic202.java             # 第二个处理器
│   └── XxxResponse.java              # 响应对象
└── Link02Test.java                   # 测试类
```

#### 3.3.2 XxxResponse.java - 响应对象

```java
public class XxxResponse {
    private final String age;
    
    public XxxResponse(String age) {
        this.age = age;
    }
    
    public String getAge() {
        return age;
    }
}
```

**就是一个简单的数据对象，存储返回结果。**

#### 3.3.3 RuleLogic201.java - 第一个处理器

```java
@Service
public class RuleLogic201 implements ILogicHandler<String, Rule02TradeRuleFactory.DynamicContext, XxxResponse> {
    
    public XxxResponse apply(String requestParameter, Rule02TradeRuleFactory.DynamicContext dynamicContext) throws Exception {
        log.info("link model02 RuleLogic201");
        return next(requestParameter, dynamicContext);  // 返回null（默认实现）
    }
}
```

**工作流程：**
1. 打印日志
2. 调用 `next()` 方法，返回null
3. **返回null意味着：** 我不处理，交给链条中的下一个处理器

#### 3.3.4 RuleLogic202.java - 第二个处理器

```java
@Service
public class RuleLogic202 implements ILogicHandler<String, Rule02TradeRuleFactory.DynamicContext, XxxResponse> {
    
    public XxxResponse apply(String requestParameter, Rule02TradeRuleFactory.DynamicContext dynamicContext) throws Exception {
        log.info("link model02 RuleLogic202");
        return new XxxResponse("hi 小傅哥！");  // 返回结果
    }
}
```

**工作流程：**
1. 打印日志
2. **返回具体结果**，链条终止

#### 3.3.5 Rule02TradeRuleFactory.java - 工厂类

```java
@Service
public class Rule02TradeRuleFactory {
    
    @Bean("demo01")
    public BusinessLinkedList<String, DynamicContext, XxxResponse> demo01(RuleLogic201 ruleLogic201, RuleLogic202 ruleLogic202) {
        LinkArmory<String, DynamicContext, XxxResponse> linkArmory = new LinkArmory<>("demo01", ruleLogic201, ruleLogic202);
        return linkArmory.getLogicLink();
    }
    
    @Bean("demo02")
    public BusinessLinkedList<String, DynamicContext, XxxResponse> demo02(RuleLogic202 ruleLogic202) {
        LinkArmory<String, DynamicContext, XxxResponse> linkArmory = new LinkArmory<>("demo02", ruleLogic202);
        return linkArmory.getLogicLink();
    }
    
    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class DynamicContext {
        private String age;
    }
}
```

**关键点 - 为什么Model2可以多例？**

看这两个Bean定义：
```java
@Bean("demo01")  // 创建第1个责任链实例
public BusinessLinkedList<...> demo01(...)

@Bean("demo02")  // 创建第2个责任链实例
public BusinessLinkedList<...> demo02(...)
```

**每次调用都会新建一个 `BusinessLinkedList` 对象！**

```java
new LinkArmory<>("demo01", ruleLogic201, ruleLogic202);  // 新建的对象1
new LinkArmory<>("demo02", ruleLogic202);                // 新建的对象2
```

**对比Model1：**
- Model1：修改的是单例Bean的 `next` 属性（修改全局状态）
- Model2：每次创建新的 `LinkedList` 实例（独立的链表）

**所以Model2可以多例的原因：**
1. **节点存储在链表中：** 每个 `BusinessLinkedList` 都有自己的 `first`、`last` 指针
2. **互不影响：** demo01和demo02是两个完全独立的链表实例
3. **可复用处理器：** `ruleLogic201` 和 `ruleLogic202` 可以被多个链表共享（它们是无状态的）

**图解：**

```
demo01链表实例:
first → Node1(ruleLogic201) → Node2(ruleLogic202) ← last

demo02链表实例:
first → Node1(ruleLogic202) ← last

（两个链表互不影响，各自维护自己的节点）
```

#### 3.3.6 Link02Test.java - 测试类

```java
@SpringBootTest
public class Link02Test {
    
    @Resource(name = "demo01")
    private BusinessLinkedList<String, Rule02TradeRuleFactory.DynamicContext, XxxResponse> businessLinkedList01;
    
    @Resource(name = "demo02")
    private BusinessLinkedList<String, Rule02TradeRuleFactory.DynamicContext, XxxResponse> businessLinkedList02;
    
    @Test
    public void test_model02_01() throws Exception {
        XxxResponse apply = businessLinkedList01.apply("123", new Rule02TradeRuleFactory.DynamicContext());
        log.info("测试结果:{}", JSON.toJSONString(apply));
    }
    
    @Test
    public void test_model02_02() throws Exception {
        XxxResponse apply = businessLinkedList02.apply("123", new Rule02TradeRuleFactory.DynamicContext());
        log.info("测试结果:{}", JSON.toJSONString(apply));
    }
}
```

**test_model02_01 执行流程：**
1. 注入 `demo01` 责任链（包含201和202两个处理器）
2. 调用 `apply` 方法
3. 进入 `BusinessLinkedList.apply()`：
   - 第1次循环：调用201的apply → 返回null → 继续
   - 第2次循环：调用202的apply → 返回 `XxxResponse("hi 小傅哥！")` → 结束
4. 返回结果

**控制台输出：**
```
link model02 RuleLogic201
link model02 RuleLogic202
测试结果:{"age":"hi 小傅哥！"}
```

**test_model02_02 执行流程：**
1. 注入 `demo02` 责任链（只包含202一个处理器）
2. 调用 `apply` 方法
3. 进入 `BusinessLinkedList.apply()`：
   - 第1次循环：调用202的apply → 返回 `XxxResponse("hi 小傅哥！")` → 结束
4. 返回结果

**控制台输出：**
```
link model02 RuleLogic202
测试结果:{"age":"hi 小傅哥！"}
```

---

## 四、Model1 vs Model2 核心对比

### 4.1 设计思想对比

| 对比维度 | Model1（单例模式） | Model2（多例模式） |
|----------|-------------------|-------------------|
| **链条存储** | 每个节点存储next指针 | 链表统一管理所有节点 |
| **节点连接** | 节点之间直接引用 | 节点存储在链表的Node中 |
| **职责划分** | 节点兼顾结构和业务 | 链表管理结构，处理器负责业务 |
| **扩展性** | 添加节点需要修改next | 可动态添加、删除节点 |

### 4.2 为什么Model1只能单例？

**根本原因：状态存储在单例Bean中**

```java
// AbstractLogicLink.java
public abstract class AbstractLogicLink<T, D, R> implements ILogicLink<T, D, R> {
    private ILogicLink<T, D, R> next;  // ← 这个变量存储在实例中！
    
    public ILogicLink<T, D, R> appendNext(ILogicLink<T, D, R> next) {
        this.next = next;  // ← 修改实例的状态
        return next;
    }
}
```

**如果是Spring单例Bean：**

```java
@Service  // ← 默认单例
public class RuleLogic101 extends AbstractLogicLink<...> {
    // 整个应用只有一个RuleLogic101实例
    // 这个实例的next属性会被全局共享
}
```

**问题演示：**

```java
// 第一次组装
ruleLogic101.appendNext(ruleLogic102);  // 101.next = 102

// 第二次组装（假设想创建不同的链条）
ruleLogic101.appendNext(ruleLogic103);  // 101.next = 103（覆盖了！）

// 此时，之前的链条也被影响了！
```

**结论：** Model1的节点是单例Bean，修改next会影响全局，所以只能有一条责任链。

### 4.3 为什么Model2可以多例？

**根本原因：状态存储在独立的链表实例中**

```java
// BusinessLinkedList.java
public class BusinessLinkedList<T, D, R> extends LinkedList<ILogicHandler<T, D, R>> {
    transient Node<ILogicHandler<T, D, R>> first;  // ← 每个链表实例都有自己的first
    transient Node<ILogicHandler<T, D, R>> last;   // ← 每个链表实例都有自己的last
}
```

**创建多个责任链：**

```java
@Bean("demo01")
public BusinessLinkedList<...> demo01(...) {
    return new LinkArmory<>("demo01", handler1, handler2).getLogicLink();  // ← 新实例1
}

@Bean("demo02")
public BusinessLinkedList<...> demo02(...) {
    return new LinkArmory<>("demo02", handler2).getLogicLink();  // ← 新实例2
}
```

**每个实例都是独立的：**

```
实例1：
  first → Node(handler1) → Node(handler2) ← last

实例2：
  first → Node(handler2) ← last
  
（两个链表完全独立，互不影响）
```

**处理器可以共享：**

```java
@Service
public class RuleLogic201 implements ILogicHandler<...> {
    // 处理器是无状态的，可以被多个链表共享
    public XxxResponse apply(...) {
        // 只进行计算，不存储状态
        return next(...);
    }
}
```

**关键点：**
- **链表是有状态的：** 每个实例维护自己的节点集合
- **处理器是无状态的：** 只负责业务逻辑，不存储数据

**结论：** Model2的状态存储在独立的 `BusinessLinkedList` 实例中，每个实例互不影响，所以可以创建多个责任链。

### 4.4 代码对比总结

#### Model1 的工作方式（链式结构）

```
请求 → 节点1.apply()
        ↓
      调用next() → 节点2.apply()
                    ↓
                  调用next() → 节点3.apply()
                                ↓
                              返回结果
                              
（每个节点通过next指针找到下一个节点）
```

#### Model2 的工作方式（链表遍历）

```
请求 → BusinessLinkedList.apply()
        ↓
      遍历链表：
        节点1.apply() → 返回null → 继续
        节点2.apply() → 返回null → 继续
        节点3.apply() → 返回结果 → 结束
        
（链表控制遍历，节点只负责处理）
```

---

## 五、类之间的协作关系

### 5.1 Model1 的类协作关系

```mermaid
classDiagram
    class ILogicChainArmory {
        <<interface>>
        +next() ILogicLink
        +appendNext(ILogicLink) ILogicLink
    }
    
    class ILogicLink {
        <<interface>>
        +apply(T, D) R
    }
    
    class AbstractLogicLink {
        -ILogicLink next
        +next() ILogicLink
        +appendNext(ILogicLink) ILogicLink
        #next(T, D) R
    }
    
    class RuleLogic101 {
        +apply(T, D) R
    }
    
    class RuleLogic102 {
        +apply(T, D) R
    }
    
    class Rule01TradeRuleFactory {
        -RuleLogic101 ruleLogic101
        -RuleLogic102 ruleLogic102
        +openLogicLink() ILogicLink
    }
    
    ILogicLink --|> ILogicChainArmory
    AbstractLogicLink ..|> ILogicLink
    RuleLogic101 --|> AbstractLogicLink
    RuleLogic102 --|> AbstractLogicLink
    Rule01TradeRuleFactory ..> RuleLogic101
    Rule01TradeRuleFactory ..> RuleLogic102
    AbstractLogicLink --> ILogicLink : next
```

**关系说明：**
1. `ILogicLink` 继承 `ILogicChainArmory`，拥有装配能力
2. `AbstractLogicLink` 实现 `ILogicLink`，提供通用实现
3. `RuleLogic101/102` 继承 `AbstractLogicLink`，实现具体业务
4. `Rule01TradeRuleFactory` 组装链条

### 5.2 Model2 的类协作关系

```mermaid
classDiagram
    class ILink {
        <<interface>>
        +add(E) boolean
        +addFirst(E) boolean
        +addLast(E) boolean
        +remove(Object) boolean
        +get(int) E
        +printLinkList()
    }
    
    class LinkedList {
        -String name
        -int size
        -Node first
        -Node last
        +linkFirst(E)
        +linkLast(E)
        +unlink(Node) E
        +node(int) Node
    }
    
    class Node {
        E item
        Node next
        Node prev
    }
    
    class ILogicHandler {
        <<interface>>
        +next(T, D) R
        +apply(T, D) R
    }
    
    class BusinessLinkedList {
        +apply(T, D) R
    }
    
    class LinkArmory {
        -BusinessLinkedList logicLink
        +LinkArmory(String, ILogicHandler...)
        +getLogicLink() BusinessLinkedList
    }
    
    class RuleLogic201 {
        +apply(T, D) R
    }
    
    class RuleLogic202 {
        +apply(T, D) R
    }
    
    class Rule02TradeRuleFactory {
        +demo01(RuleLogic201, RuleLogic202) BusinessLinkedList
        +demo02(RuleLogic202) BusinessLinkedList
    }
    
    LinkedList ..|> ILink
    LinkedList *-- Node
    BusinessLinkedList --|> LinkedList
    BusinessLinkedList ..|> ILogicHandler
    LinkArmory --> BusinessLinkedList
    RuleLogic201 ..|> ILogicHandler
    RuleLogic202 ..|> ILogicHandler
    Rule02TradeRuleFactory ..> LinkArmory
    Rule02TradeRuleFactory ..> RuleLogic201
    Rule02TradeRuleFactory ..> RuleLogic202
```

**关系说明：**
1. `LinkedList` 实现 `ILink`，提供链表数据结构
2. `LinkedList` 内部使用 `Node` 存储元素
3. `BusinessLinkedList` 继承 `LinkedList`，实现 `ILogicHandler`
4. `RuleLogic201/202` 实现 `ILogicHandler`，提供具体业务
5. `LinkArmory` 组装责任链
6. `Rule02TradeRuleFactory` 创建多个责任链实例

---

## 六、实际应用场景

### 6.1 Model1 适用场景

**优势：**
- 代码简单，易于理解
- 适合固定不变的处理流程
- 性能好（直接引用，没有遍历）

**适用场景：**
- 订单审批流程（固定的审批层级）
- 数据校验流程（固定的校验规则）
- 日志处理流程（固定的过滤器）

**示例：订单审批**

```java
// 金额校验 → 库存校验 → 风控校验 → 审批通过
amountValidator.appendNext(stockValidator)
              .appendNext(riskValidator)
              .appendNext(approvalHandler);
```

### 6.2 Model2 适用场景

**优势：**
- 动态可配置（可以增删节点）
- 支持多实例（可以创建多条责任链）
- 灵活性强（可以根据业务动态组装）

**适用场景：**
- 不同用户等级的处理流程（VIP用户和普通用户走不同的链条）
- 不同商品类型的处理流程（实物商品和虚拟商品走不同的链条）
- A/B测试场景（需要同时运行多套处理逻辑）

**示例：不同用户等级的优惠计算**

```java
// VIP用户责任链
@Bean("vipDiscountChain")
public BusinessLinkedList<...> vipChain(...) {
    return new LinkArmory<>("vip", 
        vipDiscountHandler,      // VIP专属折扣
        couponHandler,           // 优惠券
        integralHandler          // 积分抵扣
    ).getLogicLink();
}

// 普通用户责任链
@Bean("normalDiscountChain")
public BusinessLinkedList<...> normalChain(...) {
    return new LinkArmory<>("normal",
        couponHandler            // 只能用优惠券
    ).getLogicLink();
}
```

---

## 七、总结

### 7.1 核心差异总结

| 特性 | Model1（单例模式） | Model2（多例模式） |
|------|-------------------|-------------------|
| **数据结构** | next指针链 | 双向链表 |
| **状态存储** | 存储在节点实例的next属性 | 存储在链表的first/last |
| **实例数量** | 只能有一个责任链 | 可以创建多个责任链 |
| **节点复用** | 不能（节点是单例） | 可以（处理器无状态） |
| **扩展性** | 低（固定链条） | 高（动态增删） |
| **性能** | 略高（直接引用） | 略低（需要遍历） |
| **复杂度** | 低 | 中等 |

### 7.2 为何单例vs多例？

**Model1只能单例：**
```java
@Service  // Spring单例Bean
public class RuleLogic101 extends AbstractLogicLink<...> {
    private ILogicLink next;  // ← 状态存储在单例Bean中，修改会影响全局
}
```

**Model2可以多例：**
```java
@Bean("demo01")
public BusinessLinkedList<...> demo01(...) {
    return new LinkArmory<>(...).getLogicLink();  // ← 每次都创建新实例
}

@Bean("demo02")
public BusinessLinkedList<...> demo02(...) {
    return new LinkArmory<>(...).getLogicLink();  // ← 又一个新实例
}
```

### 7.3 学习建议

1. **从Model1开始理解：** 概念简单，适合入门
2. **对比理解Model2：** 看看为了支持多例，设计上做了哪些改进
3. **动手实践：** 运行测试用例，观察日志输出
4. **尝试扩展：** 
   - Model1：添加一个新的RuleLogic103
   - Model2：创建一个新的demo03责任链

### 7.4 关键要点

**Model1的精髓：**
- 简单直接的链式调用
- 适合固定流程
- 要注意单例带来的限制

**Model2的精髓：**
- 职责分离（链表管结构，处理器管业务）
- 灵活可配置
- 支持多实例并存

**两者的共同点：**
- 都实现了责任链模式
- 都支持链式处理
- 都可以在某个节点终止链条

希望这个教程能帮助你彻底理解这两种责任链实现！🎉
