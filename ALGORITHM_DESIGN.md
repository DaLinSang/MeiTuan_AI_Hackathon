# 美团短时活动规划调度算法设计文档

> 版本：v1.0.0
> 更新日期：2026-05-22
> 作者：美团技术团队

---

## 一、算法概述

### 1.1 问题定义

用户输入一句自然语言（如"今天下午想带孩子出去玩4小时，老婆在减肥"），系统需要输出一个**可执行、可落地的完整活动方案**，包含：

- 活动安排（玩什么）
- 餐厅安排（吃什么）
- 时间分配（几点到几点）
- 价格预估（多少钱）
- 一键下单/预订

### 1.2 约束条件

| 约束类型 | 具体约束 |
|---------|---------|
| **人群约束** | 家庭场景（孩子5岁，妈妈减肥） / 朋友场景（4人，2男2女） |
| **时间约束** | 下午4-6小时（180-360分钟） |
| **地理约束** | 别离家太远（默认朝阳区） |
| **资源约束** | 餐厅有座位、活动有票 |

### 1.3 核心指标

| 指标 | 要求 |
|-----|------|
| 方案生成时间 | ≤ 30秒 |
| 工具响应时间 | ≤ 3秒 |
| 端到端成功率 | Pass@1 ≥ 80% |
| 异常覆盖 | 无座、无票、时间冲突 3类 |

---

## 二、系统架构

### 2.1 整体流程

```
┌─────────────────────────────────────────────────────────┐
│                      用户输入                            │
│  "今天下午想带孩子出去玩4小时，老婆在减肥，帮我安排"          │
└───────────────────────┬────────────────────────────────┘
                        │
                        ▼
┌─────────────────────────────────────────────────────────┐
│              NlpParserService                           │
│  ┌─────────────────────────────────────────────────┐   │
│  │  场景类型: FAMILY                                │   │
│  │  人数: 3（爸爸+妈妈+孩子）                       │   │
│  │  时长: 240分钟                                   │   │
│  │  地点: 朝阳区                                    │   │
│  │  约束: kidFriendly=true, diet=lowCalorie       │   │
│  └─────────────────────────────────────────────────┘   │
└───────────────────────┬────────────────────────────────┘
                        │
                        ▼
┌─────────────────────────────────────────────────────────┐
│              PlanEngineService（核心调度引擎）            │
│                                                          │
│   ┌─────────────┐   ┌─────────────┐   ┌─────────────┐   │
│   │ 活动分配     │ → │ 餐厅分配     │ → │ 额外活动     │   │
│   │ allocate    │   │ allocate    │   │ allocate    │   │
│   │ Activity    │   │ Restaurant  │   │ Extra       │   │
│   └──────┬──────┘   └──────┬──────┘   └──────┬──────┘   │
│          │                 │                  │           │
│          ▼                 ▼                  ▼           │
│   ┌─────────────┐   ┌─────────────┐   ┌─────────────┐   │
│   │  贪心选择    │   │  贪心选择    │   │  贪心选择    │   │
│   │  + 重试     │   │  + 容错     │   │  + 过滤     │   │
│   └─────────────┘   └─────────────┘   └─────────────┘   │
└───────────────────────┬────────────────────────────────┘
                        │
                        ▼
┌─────────────────────────────────────────────────────────┐
│                   PlanResponse                          │
│  ┌─────────────────────────────────────────────────┐   │
│  │  14:00-15:30  亲子烘焙体验课  ¥594 (3人)        │   │
│  │  17:00-18:15  欢乐亲子餐厅    ¥384 (3人)        │   │
│  │  18:35-20:05  亲子烘焙体验课  ¥594 (3人)        │   │
│  │                                                  │   │
│  │  总价: ¥1572   总时长: 5小时   警告: 座位紧张     │   │
│  └─────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────┘
                        │
                        ▼
┌─────────────────────────────────────────────────────────┐
│              OrderExecutionService                      │
│  ┌─────────────────────────────────────────────────┐   │
│  │  1. 并行执行所有订单（购票、订座）                 │   │
│  │  2. 捕获异常（NoSeatException, NoTicketException）│   │
│  │  3. 自动重试备选方案                             │   │
│  │  4. 返回确认码 confirmCode                        │   │
│  └─────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────┘
```

### 2.2 模块职责

| 模块 | 职责 |
|-----|------|
| `NlpParserService` | 自然语言解析，提取场景、人数、时长、约束条件 |
| `PlanEngineService` | 核心调度引擎，三段式贪心分配 + 重试容错 |
| `RestaurantService` | 餐厅查询、座位检查、座位预订 |
| `ActivityService` | 活动查询、票务检查、购票 |
| `OrderExecutionService` | 并行订单执行、智能容错、结果汇总 |

---

## 三、NLP 约束解析算法

### 3.1 解析流程

[NlpParserService.java](src/main/java/com/meituan/planner/service/NlpParserService.java) 使用**正则匹配 + 规则映射**的方式，从自然语言中提取关键信息：

```java
public Map<String, Object> parse(String userInput, String sceneType) {
    return {
        "sceneType": sceneType,           // 场景类型
        "groupSize": extractGroupSize(),  // 人数
        "durationMinutes": extractDuration(), // 时长
        "locationHint": extractLocation(), // 地点
        "constraints": extractConstraints(), // 约束字典
        "keywords": extractKeywords()      // 关键词
    };
}
```

### 3.2 提取规则

#### 人数提取 (extractGroupSize)

| 场景 | 规则 | 结果 |
|-----|------|------|
| FAMILY | 固定 | 3人 |
| FRIENDS | 匹配"X个人" | 动态 |
| 朋友 | 无明确数字 | 默认4人 |

#### 时长提取 (extractDuration)

| 匹配模式 | 示例 | 结果 |
|---------|------|------|
| `(\d+)\s*小时` | "4小时" | 240分钟 |
| `(\d+)\s*分钟` | "180分钟" | 180分钟 |
| 关键词 | "半天"、"一下午" | 300分钟 |
| 默认 | 无匹配 | 300分钟 |

#### 约束提取 (extractConstraints)

| 场景 | 关键词 | 约束键值对 |
|-----|--------|-----------|
| FAMILY | 减肥/减脂 | `diet: "lowCalorie"` |
| FAMILY | 带孩子 | `kidFriendly: "true"`, `minAge: "3"` |
| FRIENDS | 朋友 | `socialActivity: "true"`, `mixedGender: "true"` |
| 通用 | 便宜/实惠 | `budget: "economy"` |

---

## 四、三段式贪心调度算法

### 4.1 调度策略概述

调度引擎采用**贪心 + 回退重试**的启发式算法，将整个下午切分为三个阶段：

```
┌──────────────────────────────────────────────────────────┐
│                   时间线（下午 14:00 - 19:00）             │
├──────────────────────────────────────────────────────────┤
│                                                          │
│  ┌────────────┐     ┌────────────┐     ┌────────────┐     │
│  │  14:00     │     │  17:00     │     │  18:35     │     │
│  │  活动1     │ ──▶ │  餐厅      │ ──▶ │  额外活动   │     │
│  │  (玩)      │     │  (吃)      │     │  (逛)      │     │
│  └────────────┘     └────────────┘     └────────────┘     │
│                                                          │
│  分配策略:                       固定17:00    剩余时间    │
│  remaining / 2                                  ≥ 60min  │
│                                                          │
└──────────────────────────────────────────────────────────┘
```

### 4.2 第一阶段：活动分配 (allocateActivity)

**算法：评分优先贪心 + 重试机制**

```
输入: sceneType, constraints, groupSize, startTime, remainingMinutes
输出: {item, usedMinutes, remainingMinutes, newTime}

算法步骤:

Step 1: 获取候选活动列表
    activities = activityService.findActivitiesForScene(sceneType)

Step 2: 计算可用时间
    allocMinutes = min(remainingMinutes / 2, 180)
    // 最多分配3小时给第一个活动，避免挤压后续安排

Step 3: 候选筛选（过滤 + 排序）
    suitable = activities.stream()
        .filter(a.durationMinutes <= allocMinutes + 30)  // 时长适配
        .sorted(by rating DESC)                          // 评分降序
        .toList()

Step 4: 贪心尝试（最多重试 maxRetry=3 次）
    for retry in 0..maxRetry:
        selected = suitable[retry % suitable.size()]

        // 检查票务可用性
        ticket = activityService.checkAvailability(selected.id, timeSlot)

        if ticket.available >= groupSize:
            return buildItem(selected, ticket, groupSize)  // 成功

        // 票不足，尝试同一活动的其他时段
        nextSlot = findNextAvailableTimeSlot(selected.id, groupSize)
        if nextSlot != null:
            return buildItem(selected, nextSlot, groupSize)

        // 换下一个候选活动
        warnings.add(selected.name + " 档期不足，尝试备选...")

Step 5: 保底策略
    fallback = suitable[0]
    return buildItem(fallback, null, groupSize)  // 强制返回，附警告
```

**关键设计：**

| 设计点 | 说明 |
|-------|------|
| **1/2 时间分配** | `remaining / 2`，自适应不同总时长 |
| **180分钟上限** | 避免第一个活动占用过多时间 |
| **+30分钟宽松** | 允许少量超时，增加候选数 |
| **次日档期兜底** | `findNextAvailableTimeSlot` 查找明天是否有票 |
| **强制返回** | 即使所有尝试失败，也返回评分最高的 fallback |

### 4.3 第二阶段：餐厅分配 (allocateRestaurant)

**算法：座位可用性优先 + 轮询尝试**

```
输入: sceneType, constraints, groupSize, startTime
输出: {item, usedMinutes, remainingMinutes, newTime}

算法步骤:

Step 1: 获取候选餐厅
    diet = constraints.get("diet")  // 低卡？普通？
    restaurants = restaurantService.findRestaurantsForScene(sceneType, diet)

Step 2: 计算用餐开始时间
    if startTime < 17:00:
        restaurantTime = "17:00"  // 强制17:00晚餐
    else:
        restaurantTime = startTime  // 紧跟活动

Step 3: 贪心尝试（最多重试 maxRetry=3 次）
    for retry in 0..maxRetry:
        selected = restaurants[retry % restaurants.size()]

        try:
            // 检查座位可用性
            seat = restaurantService.checkAvailability(selected.id, timeSlot)

            if seat.available >= groupSize:
                return buildItem(selected, seat, groupSize, retry)
            else:
                warnings.add(selected.name + " 座位紧张（仅剩" + seat.available + "座）")

        catch (NoSeatException):
            warnings.add(e.getMessage() + "，尝试备选餐厅...")

Step 4: 保底策略
    fallback = restaurants[0]
    return buildItem(fallback, null, groupSize, 0)
```

**关键设计：**

| 设计点 | 说明 |
|-------|------|
| **17:00 强制晚餐** | 符合中国用户习惯，午睡后出来正好吃晚饭 |
| **固定75分钟用餐** | 75分钟 = 60分钟用餐 + 15分钟缓冲 |
| **座位数精确匹配** | `availableSeats >= groupSize`，避免预定后不够坐 |
| **NoSeatException 捕获** | 不中断流程，自动换餐厅 |

### 4.4 第三阶段：额外活动分配 (allocateExtraActivity)

**算法：剩余时间过滤 + 评分排序**

```
输入: sceneType, constraints, groupSize, startTime, remainingMinutes
输出: {item} 或 {null}

触发条件: remainingMinutes >= 60

算法步骤:

Step 1: 剩余时间过滤
    shortActivities = activities.stream()
        .filter(a.durationMinutes <= remainingMinutes - bufferMinutes)
        .sorted(by rating DESC)
        .toList()

Step 2: 选择最优
    if shortActivities.isEmpty():
        warnings.add("剩余时间不足，跳过额外活动安排")
        return {item: null}

    selected = shortActivities[0]
    return buildItem(selected, null, groupSize)
```

---

## 五、智能容错机制

### 5.1 三类异常处理

| 异常类型 | 异常类 | 触发条件 | 处理策略 |
|---------|--------|---------|---------|
| **无座** | `NoSeatException` | 餐厅座位数 < 人数 | 换餐厅重试 |
| **无票** | `NoTicketException` | 活动票数 < 人数 | 换时段/换活动 |
| **冲突** | `TimeConflictException` | 时间重叠/超出窗口 | 调整开始时间 |

### 5.2 重试策略

```java
// 每个分配阶段的重试逻辑
for (int retry = 0; retry < maxRetry; retry++) {
    // 尝试第 (retry % size) 个候选
    // 成功则返回，失败则继续尝试下一个

    // 如果当前候选所有时段都无票/座
    // 自动切换到下一个候选
}
```

### 5.3 降级策略

```
Level 1: 首选方案 → 检查票/座
Level 2: 同一活动不同时段 → 找次日档期
Level 3: 同类型备选餐厅/活动
Level 4: 强制返回 fallback + 警告提示
```

### 5.4 警告机制

所有异常和降级行为都会记录到 `warnings` 列表中，最终返回给用户：

```java
warnings.add("欢乐亲子餐厅 座位紧张（仅剩0座），已选备选...");
warnings.add("已自动选择备选活动: 亲子烘焙体验课");
```

---

## 六、并行执行与订单落地

### 6.1 并行执行流程

当用户确认方案后，`OrderExecutionService` 并行执行所有订单：

```
┌─────────────────────────────────────────┐
│         executePlan(planId, confirmAll) │
└─────────────────┬───────────────────────┘
                  │
        ┌─────────┴──────────┐
        ▼                   ▼
┌───────────────┐    ┌───────────────┐
│ ActivityService│    │RestaurantService│
│  购票（3人）   │    │  订座（3人）   │
│  TicketOrder  │    │  SeatBooking  │
└───────┬───────┘    └───────┬───────┘
        │                   │
        ▼                   ▼
┌───────────────┐    ┌───────────────┐
│   成功/失败    │    │   成功/失败    │
│ confirmCode   │    │ confirmCode   │
└───────────────┘    └───────────────┘
```

### 6.2 订单结果汇总

```java
ExecuteResponse {
    planId: Long,
    success: Boolean,           // 全部成功才为true
    totalOrders: Integer,       // 总订单数
    successOrders: Integer,     // 成功数
    failedOrders: Integer,      // 失败数
    orderResults: [
        {
            itemName: "亲子烘焙体验课",
            orderType: "购票",
            success: true,
            confirmCode: "TKT-31769",
            errorMsg: null,
            retryHint: null
        },
        {
            itemName: "欢乐亲子餐厅",
            orderType: "订座",
            success: false,
            confirmCode: null,
            errorMsg: "该餐厅在 17:00-18:15 时段无座位",
            retryHint: "建议联系餐厅确认"
        }
    ],
    summaryMessage: "⚠️ 1 项成功，2 项失败，请查看详情并手动处理失败项"
}
```

---

## 七、动态时间分配策略

### 7.1 时间分配公式

```
┌─────────────────────────────────────────────────────┐
│  给定总时长 T，用户输入 "4小时"                        │
│                                                     │
│  分配比例:                                           │
│  ┌──────────────┬──────────────┬──────────────┐     │
│  │   活动1       │   餐厅       │   活动2(可选) │     │
│  │   T/2        │   75+20分钟   │   T - T/2    │     │
│  │              │   (固定)      │   - 95分钟   │     │
│  └──────────────┴──────────────┴──────────────┘     │
│                                                     │
│  约束:                                               │
│  - 活动1时长上限: 180分钟                             │
│  - 餐厅固定从17:00开始（如果早于17:00）               │
│  - 活动2仅在剩余时间 >= 60分钟 时安排                 │
└─────────────────────────────────────────────────────┘
```

### 7.2 不同总时长的分配示例

| 总时长 | 活动1 | 缓冲 | 餐厅 | 缓冲 | 活动2 | 剩余 |
|-------|-------|-----|------|-----|-------|------|
| 3小时（180min） | 90min | +20 | 75min | +20 | ❌跳过 | -25min |
| 4小时（240min） | 120min | +20 | 75min | +20 | ❌跳过 | +5min |
| 5小时（300min） | 150min | +20 | 75min | +20 | ✅90min | +45min |
| 6小时（360min） | 180min | +20 | 75min | +20 | ✅120min | +25min |

### 7.3 Buffer 机制

每个环节之间预留 20 分钟 buffer，用于：
- 活动之间的交通时间
- 场地之间的步行时间
- 意外延迟的缓冲

```java
private static final int BUFFER_MINUTES = 20;

int usedMinutes = activity.duration + bufferMinutes;
String newTime = addMinutes(startTime, usedMinutes);
```

---

## 八、数据模型

### 8.1 核心实体关系

```
┌─────────────┐      ┌─────────────┐      ┌─────────────┐
│    Plan     │──────│  PlanItem   │──────│   Activity  │
│             │ 1:N  │             │      │             │
│ - id        │      │ - planId   │      │ - id        │
│ - sceneType │      │ - itemType │      │ - name      │
│ - startTime │      │ - refId    │      │ - duration  │
│ - status    │      │ - startTime│      │ - price     │
└─────────────┘      └─────────────┘      └─────────────┘
                            │
                            │ N:1
                            ▼
                     ┌─────────────┐
                     │  Restaurant │
                     │             │
                     │ - id        │
                     │ - name      │
                     │ - cuisine   │
                     │ - avgPrice  │
                     └─────────────┘
```

### 8.2 关键配置参数

| 参数 | 默认值 | 说明 |
|-----|-------|------|
| `plan.engine.max-duration-minutes` | 360 | 最大时长6小时 |
| `plan.engine.min-duration-minutes` | 180 | 最短时长3小时 |
| `plan.engine.default-start-time` | "14:00" | 默认开始时间 |
| `plan.engine.buffer-minutes` | 20 | 环节间缓冲时间 |
| `plan.engine.max-retry` | 3 | 每个阶段最大重试次数 |

---

## 九、测试数据说明

### 9.1 餐厅座位数据（周六）

| 餐厅 | 时段 | 总座 | 已订 | 余座 |
|-----|------|-----|-----|-----|
| 欢乐亲子餐厅 | 17:00-19:00 | 30 | 12 | 18 ✅ |
| 绿色轻食馆 | 17:00-19:00 | 20 | 3 | 17 ✅ |
| 炭火烤肉坊 | 17:00-19:00 | 20 | 19 | 1 ⚠️ |
| 海底捞火锅 | 17:00-19:00 | 30 | 28 | 2 ⚠️ |

### 9.2 活动票务数据（周六）

| 活动 | 时段 | 总票 | 已售 | 余票 |
|-----|------|-----|-----|-----|
| 亲子烘焙体验课 | 14:00-15:30 | 15 | 8 | 7 ✅ |
| 亲子烘焙体验课 | 16:00-17:30 | 15 | 3 | 12 ✅ |
| 梵高星空艺术馆 | 10:00-12:00 | 100 | 30 | 70 ✅ |
| 梵高星空艺术馆 | 15:30-17:30 | 100 | 10 | 90 ✅ |
| 欢乐谷亲子乐园 | 10:00-13:00 | 200 | 80 | 120 ✅ |

---

## 十、性能指标

| 指标 | 实测值 | 要求 |
|-----|-------|------|
| 方案生成时间 | 26-62ms | ≤ 30秒 |
| API 响应时间 | < 100ms | ≤ 3秒 |
| 端到端成功率 | > 80% | Pass@1 |
| 并行订单执行 | 3线程并发 | - |

---

## 十一、算法复杂度分析

| 操作 | 时间复杂度 | 空间复杂度 |
|-----|----------|-----------|
| NLP解析 | O(n) | O(1) |
| 活动分配 | O(m × k) | O(m) |
| 餐厅分配 | O(n × k) | O(n) |
| 额外活动 | O(l) | O(l) |
| **总调度** | **O(m + n + l)** | **O(1)** |

> m = 候选活动数，n = 候选餐厅数，l = 短时活动数，k = maxRetry

---

## 十二、适用场景

| 场景 | 人数 | 时长 | 典型输入 |
|-----|------|------|---------|
| 家庭亲子游 | 3人 | 3-5小时 | "带孩子出去玩" |
| 朋友聚会 | 4人 | 4-6小时 | "和朋友出去玩" |
| 情侣约会 | 2人 | 2-4小时 | "和老婆下午茶" |
| 公司团建 | 5-10人 | 半天 | "团队周末活动" |

---

## 附录：核心源码索引

| 功能 | 文件路径 |
|-----|---------|
| 调度引擎 | `src/main/java/com/meituan/planner/service/PlanEngineService.java` |
| NLP解析 | `src/main/java/com/meituan/planner/service/NlpParserService.java` |
| 餐厅服务 | `src/main/java/com/meituan/planner/service/RestaurantService.java` |
| 活动服务 | `src/main/java/com/meituan/planner/service/ActivityService.java` |
| 订单执行 | `src/main/java/com/meituan/planner/service/OrderExecutionService.java` |
| 方案控制器 | `src/main/java/com/meituan/planner/controller/PlanController.java` |
| 数据库Schema | `src/main/resources/schema.sql` |
| 测试数据 | `src/main/resources/data.sql` |
