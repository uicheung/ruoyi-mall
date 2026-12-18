# 宋韵 · 瓷境（Song Porcelain）设计规范

> 适用对象：`ruoyi-vue3/src/views/mall/h5/` 全部 H5 页面 + `src/assets/styles/mall-h5.scss`
> Token 来源：`src/assets/styles/song-porcelain.scss`（`--song-` 前缀，本文档与之完全一致）
> 角色：曹仁（UI/UX 设计）　版本：v1.0　状态：待荀彧业务审查 / 交四大开发实现

---

## 0. 设计定位与红线

**一句话定位**：像一座现代化宋代瓷器珍藏馆——沉静温润的东方器物美学，承载真正可转化的高端电商体验。

| 要做 | 不要做 |
| --- | --- |
| 宋代极简东方、瓷器釉色与天然材质、博物馆陈列感 | 国潮风、古风游戏 UI、传统文化宣传页 |
| 米白/暖灰底 + 深黛青压重 + 天青做识别 | 大量红金、祥云龙凤灯笼、满屏水墨山水 |
| 大面积留白但不空洞，不对称构图有空间层次 | 所有模块统一卡片、轻飘 SaaS 风 |
| 方正/微圆角、弱边框低阴影、细线分隔 | 大圆角胶囊、玻璃拟态、霓虹渐变 |
| 商品摄影陈列感、克制排版建立层次 | 牺牲购物效率、喧宾夺主的装饰 |

---

## 1. 页面清单（14 个 H5 页面，按功能分组）

| 分组 | 页面文件 | 路由 | 职责 |
| --- | --- | --- | --- |
| 框架 | `MallLayout.vue` | — | H5 外壳：navbar / 内容区 / tabbar |
| 框架 | `MallTabIcon.vue` | — | 自定义细线 tab 图标（跟随 currentColor） |
| 浏览发现 | `Home.vue` | `/m/home` | 搜索 + 推荐商品网格 |
| 浏览发现 | `Category.vue` | `/m/category` | 左类目 + 右商品列表 + 关键字过滤 |
| 浏览发现 | `GoodsDetail.vue` | `/m/goods/:id` | 商品大图 + 信息 + 加购/立即购买 |
| 交易 | `Cart.vue` | `/m/cart` | 购物车选择/数量/删除/合计 |
| 交易 | `Checkout.vue` | `/m/checkout` | 收货信息表单 + 清单 + 提交订单 |
| 交易 | `Pay.vue` | `/m/pay/:orderId` | 待支付订单 + 支付结果开关 + 确认支付 |
| 交易 | `PayResult.vue` | `/m/pay-result/:orderId` | 支付成功/失败结果 |
| 订单 | `Orders.vue` | `/m/orders` | 状态筛选 + 订单列表 + 操作 |
| 订单 | `OrderDetail.vue` | `/m/order/:id` | 订单详情 + 时间轴 + 操作 |
| 售后 | `AftersaleApply.vue` | `/m/aftersale/apply/:orderId` | 退货原因表单 + 提交 |
| 会员 | `Profile.vue` | `/m/profile` | 用户信息 + 快捷入口 + 退出登录 |
| 会员 | `Login.vue` | `/m/login` | 手机号密码登录 |
| 会员 | `Register.vue` | `/m/register` | 手机号密码注册 |

> 备注：`mall-constants.js` / `cart-helper.js` 为逻辑文件，无样式，不在改造范围。
> 现状核查：全量 grep 确认 **无任何 `var(--mall-*)` 残留**，全部为浅色硬编码值；映射表基于硬编码值制定。

---

## 2. 完整 Token 表

### 2.1 背景 / 纸张

| 变量 | 值 | 用途 |
| --- | --- | --- |
| `--song-bg-warm-white` | `#EAE5DA` | 温润米白，页面主背景 |
| `--song-bg-paper` | `#F3F0E8` | 宣纸白，卡片/内容面/输入框底 |
| `--song-bg-warm-gray` | `#DCD8CE` | 暖灰白，分区底、陈列台、图片占位 |
| `--song-bg-glass` | `rgba(243,240,232,.86)` | 半透明宣纸，吸顶导航/遮罩（非玻璃拟态） |

### 2.2 核心品牌色

| 变量 | 值 | 用途 |
| --- | --- | --- |
| `--song-brand-celadon` | `#9BAFA9` | 汝窑天青，品牌识别色 |
| `--song-brand-celadon-deep` | `#758C82` | 青瓷灰绿，加深强调、hover、选中 |
| `--song-ink-dai` | `#263A37` | 深黛青，主按钮、标题、价格、视觉重量 |

### 2.3 辅助色 / 墨色

| 变量 | 值 | 用途 |
| --- | --- | --- |
| `--song-accent-bronze` | `#88745A` | 古铜棕，点缀、英文辅助、铜色按钮 |
| `--song-accent-wood` | `#594638` | 沉香木色，深色材质、页脚 |
| `--song-ink` | `#292925` | 墨色，正文 |
| `--song-ink-soft` | `#5A5A53` | 墨色次级，说明文字 |
| `--song-ink-muted` | `#8C8C82` | 淡墨，辅助信息、占位 |

### 2.4 语义色（低饱和）

| 变量 | 值 | 用途 |
| --- | --- | --- |
| `--song-success` | `#6E8571` | 沉静青绿，成功 |
| `--song-warning` | `#A98A54` | 做旧铜黄，提示 |
| `--song-danger` | `#9A6A5E` | 暗陶红，错误/删除 |
| `--song-danger-soft` | `#EADFD9` | 陶红淡底，错误提示背景 |

### 2.5 边框 / 分割

| 变量 | 值 | 用途 |
| --- | --- | --- |
| `--song-border` | `#CFC9BB` | 常规暖灰描边 |
| `--song-border-strong` | `#B7B0A0` | 强描边 |
| `--song-divider` | `#DED9CD` | 分割线 / 开片线 |

### 2.6 圆角

| 变量 | 值 | 用途 |
| --- | --- | --- |
| `--song-radius-xs` | `2px` | 极小标签 |
| `--song-radius-sm` | `4px` | 按钮、输入框、图片 |
| `--song-radius-md` | `6px` | 卡片、容器 |
| `--song-radius-lg` | `10px` | 极少使用的大容器 |
| `--song-radius-pill` | `999px` | 仅极小徽标，tab/卡片禁用 |

### 2.7 阴影

| 变量 | 值 | 用途 |
| --- | --- | --- |
| `--song-shadow-sm` | `0 1px 3px rgba(38,58,55,.08)` | 弱阴影 |
| `--song-shadow-md` | `0 4px 16px rgba(38,58,55,.10)` | 中阴影、陈列台 |
| `--song-shadow-lg` | `0 12px 32px rgba(38,58,55,.14)` | 强调浮起 |
| `--song-shadow-inset` | `inset 0 1px 0 rgba(255,255,255,.35)` | 釉面高光 |

### 2.8 字体 / 字号 / 字距

| 变量 | 值 | 用途 |
| --- | --- | --- |
| `--song-font-serif` | `Noto Serif SC, Source Han Serif SC, Songti SC, STSong, SimSun, serif` | 品牌名、主标题、商品名 |
| `--song-font-sans` | `PingFang SC, Hiragino Sans GB, Microsoft YaHei, Noto Sans SC, system-ui, sans-serif` | 正文、参数、价格、按钮 |
| `--song-fs-xs` ~ `--song-fs-2xl` | `11 / 12 / 14 / 16 / 20 / 26 / 34px` | 字号梯度 |
| `--song-lh-tight/base/loose` | `1.3 / 1.6 / 1.9` | 行高 |
| `--song-ls-brand` / `--song-ls-wide` | `0.18em` / `0.08em` | 品牌/英文辅助字距 |

### 2.9 间距 / 动效 / 宽度

| 变量 | 值 | 用途 |
| --- | --- | --- |
| `--song-space-1` ~ `--song-space-12` | `4 / 8 / 12 / 16 / 20 / 24 / 32 / 40 / 48px` | 8px 基准间距 |
| `--song-ease` | `cubic-bezier(.22,.61,.36,1)` | 统一缓动 |
| `--song-duration-fast/base/slow` | `160 / 280 / 520ms` | 动效时长 |
| `--song-content-max` | `480px` | H5 预览最大宽度 |

### 2.10 材质纹理变量（纯 CSS）

| 变量 | 视觉 | 用途 |
| --- | --- | --- |
| `--song-tex-glaze` | 柔光 + 极淡开片线 | 瓷器釉面，卡片/陶瓷器 |
| `--song-tex-stone` | 浅灰石纹哑光 | 陈列台、大图底 |
| `--song-tex-wood` | 胡桃木/榆木纹 | 页脚、深色区块 |
| `--song-tex-paper` | 轻微纤维 | 页面底、宣纸面 |
| `--song-tex-bronze` | 做旧铜渐变 | 局部点缀、古铜按钮 |
| `--song-tex-dai` | 深黛青釉光 | 主按钮、头部 |

> Token 合计：**62 个**（56 个主题 token + 6 个材质纹理），全部 `--song-` 前缀，SCSS 与文档命名完全一致（已用脚本核对：`:root` 中 `--song-*` 变量定义去重后为 62 个）。

---

## 3. 材质视觉语言

- **瓷器釉面**：径向柔光 + 极淡不规则开片线（122°/58° 两组稀线，避免规则网格感），配 `box-shadow: inset 0 1px 0 rgba(255,255,255,.35)` 高光。
- **石材**：浅灰暖灰哑光石纹，用作商品陈列台与大图背景，营造博物馆展柜感。
- **木材**：深色胡桃木/老榆木自然木纹，用于页脚与深色区块，增加厚重感。
- **纸张**：宣纸/棉纸轻微纤维，用作页面主背景，温润不刺眼。
- **金属**：局部做旧铜色点缀（英文辅助字、古铜按钮），低饱和，禁俗气金色渐变。

全部用 `background-image` CSS 渐变实现，**不加载任何外部图片/字体文件**；字体用系统字体栈。

---

## 4. 排版规范

- 品牌名 / 主标题 / 商品名 → 宋体衬线（`--song-font-serif`），主标题 `1.3` 行高、字距 `0.08em`。
- 价格 / 参数 / 按钮 / 导航 → 现代无衬线（`--song-font-sans`），价格用 `tabular-nums` 对齐。
- 英文辅助（PORCELAIN COLLECTION / ORIENTAL LIVING / SELECTED OBJECTS）→ 古铜棕、字距 `0.18em`、大写，**不堆砌**。
- 层级靠字号（11→34px）、材质、留白、图片比例建立，不靠颜色和阴影堆叠。

---

## 5. 布局构图规范

- **Home**：简洁品牌导航（左 Logo 右分类/搜索/购物袋/用户）+ 大幅沉浸式瓷器 Hero + 精选系列 + 错落式网格 + 品牌故事/匠人模块 + 深黛青/深木色 Footer。不同模块采用不同构图（大图、左文右图、留白陈列），避免统一卡片。
- **Category**：左侧细线类目栏 + 右侧高质量商品网格；干净背景；卡片含图/名/系列/价；hover 显示细节图微放大；筛选排序简洁克制。
- **GoodsDetail**：左大图右信息（H5 上下堆叠）；釉色/工艺/尺寸/产地参数；多角度细节；器物故事；购买按钮深黛青。
- **交易流程**：Cart/Checkout/Pay 延续体系，简洁清晰专业，不牺牲购物效率。

---

## 6. 组件规范

| 组件 | 规范 |
| --- | --- |
| 按钮 | 方正或 `4px` 微圆角，禁胶囊；主按钮深黛青釉面，hover 仅提亮 |
| 卡片 | 弱边框 `1px #CFC9BB` + 低阴影 + 重材质留白 + `6px` 圆角 |
| 导航 | 细线分隔，`1px #DED9CD`；选中态天青下划线，不靠大色块 |
| 标签 | 小尺寸 `11px`、低饱和暖灰底、方角 `2px` |
| 输入框 | `1px #CFC9BB` 细边框、宣纸白底、无内阴影 |
| 分割线 | `1px #DED9CD` 浅灰褐 |
| 图标 | 细线型、统一 `currentColor`、线条 1.5/1.9 |
| 商品图 | 统一 `1:1` 陈列比例，object-fit cover，hover 微放大 1.04 |

---

## 7. 页面改造映射表（逐页可操作）

> 通用替换口径（适用于全部页面）：
> - `#f5f5f5` / `#f0f0f0`（占图底色）→ `var(--song-bg-warm-white)`；图片占位改 `var(--song-bg-warm-gray)` + 陈列感
> - `#fff` → `var(--song-bg-paper)`（容器建议加釉面/纸纹：`song-material-paper` 或 `song-card`）
> - `#409eff`（主色/选中/链接）→ `var(--song-ink-dai)`（主按钮/标题）或 `var(--song-brand-celadon-deep)`（选中/链接）
> - `#333` → `var(--song-ink)`；`#666` → `var(--song-ink-soft)`；`#999` → `var(--song-ink-muted)`；`#bbb` → `var(--song-ink-muted)` 或 `var(--song-border-strong)`
> - `#f56c6c`（价格/强调/错误）→ 价格用 `var(--song-ink-dai)`；错误/删除用 `var(--song-danger)`；错误淡底 `#fef0f0` → `var(--song-danger-soft)`
> - `#f7f7f7`（浅底）→ `var(--song-bg-warm-gray)`；`#f2f2f2`（分割线）→ `var(--song-divider)`
> - 圆角 `8px/10px/14px` → `var(--song-radius-md)`（`6px`），胶囊 tab `14px` 改方角
> - Element Plus 默认色覆盖统一通过 `.song-scope` 容器类处理

### 7.1 mall-h5.scss（框架公共样式）

| 选择器 / 样式 | 现值 | 替换为 |
| --- | --- | --- |
| `.mall-h5 background` | `#f5f5f5` | `var(--song-bg-warm-white)` + `var(--song-tex-paper)` |
| `.mall-h5 box-shadow` | `0 0 20px rgba(0,0,0,.05)` | `var(--song-shadow-md)` |
| `.mall-navbar background` | `#fff` | `var(--song-bg-glass)` + `1px solid var(--song-divider)` 底边 |
| `.mall-navbar box-shadow` | `0 1px 4px rgba(0,0,0,.06)` | `var(--song-shadow-sm)` |
| `.mall-navbar-title color` | `#333` | `var(--song-ink-dai)`，宋体 `var(--song-font-serif)` |
| `.mall-tabbar background` | `#fff` | `var(--song-bg-paper)` + 纸纹 |
| `.mall-tabbar border-top` | `1px solid #eee` | `1px solid var(--song-divider)` |
| `.mall-tabbar-item color` | `#999` | `var(--song-ink-muted)` |
| `.mall-tabbar-item.is-active color` | `#409eff` | `var(--song-brand-celadon-deep)` |

### 7.2 Home.vue

| 样式 | 现值 | 替换为 |
| --- | --- | --- |
| `.goods-card background` | `#fff` | `var(--song-bg-paper)` + 釉面 → `song-goods-card` |
| `.goods-card border-radius` | `8px` | `var(--song-radius-md)` |
| `.goods-card box-shadow` | `0 1px 4px rgba(0,0,0,.05)` | `var(--song-shadow-sm)` |
| `.goods-img border-radius` | `6px` | `var(--song-radius-sm)` |
| `.img-err color / background` | `#bbb` / `#f7f7f7` | `var(--song-ink-muted)` / `var(--song-bg-warm-gray)` |
| `.goods-price color` | `#f56c6c` | `var(--song-ink-dai)` |
| `.section-title` | `15px/600` | 宋体标题 `song-title` 缩小版 + `var(--song-ink-dai)` |
| 结构升级 | 单一网格 | 增补 Hero（`song-hero`）+ 错落网格 + 品牌故事/匠人模块 + 深木色 Footer |

### 7.3 Category.vue

| 样式 | 现值 | 替换为 |
| --- | --- | --- |
| `.cate-wrap background / radius` | `#fff` / `8px` | `var(--song-bg-paper)` / `var(--song-radius-md)` |
| `.cate-left background` | `#f7f7f7` | `var(--song-bg-warm-gray)` |
| `.cate-item.active background/color` | `#fff` / `#409eff` | `var(--song-bg-paper)` / `var(--song-brand-celadon-deep)`，左侧 `2px` 天青指示线 |
| `.goods-item border-bottom` | `1px solid #f2f2f2` | `1px solid var(--song-divider)` |
| `.goods-img border-radius` | `6px` | `var(--song-radius-sm)` |
| `.img-err` | `#bbb` / `#f7f7f7` | `var(--song-ink-muted)` / `var(--song-bg-warm-gray)` |
| `.goods-desc color` | `#999` | `var(--song-ink-muted)` |
| `.goods-price color` | `#f56c6c` | `var(--song-ink-dai)` |

### 7.4 GoodsDetail.vue

| 样式 | 现值 | 替换为 |
| --- | --- | --- |
| `.detail-img border-radius` | `8px` | `var(--song-radius-md)`，外层改 `song-hero`（陈列感大图） |
| `.img-err` | `#f7f7f7` / `#bbb` | `var(--song-bg-warm-gray)` / `var(--song-ink-muted)` |
| `.detail-name` | `18px/600` | 宋体 `var(--song-font-serif)` + `var(--song-ink-dai)` |
| `.detail-sub color` | `#999` | `var(--song-ink-muted)` |
| `.detail-price color` | `#f56c6c` | `var(--song-ink-dai)` |
| `.detail-desc color/background` | `#666` / `#fff` | `var(--song-ink-soft)` / `var(--song-bg-paper)` + 纸纹 |
| `.detail-actions background/radius` | `#fff` / `8px` | `var(--song-bg-paper)` / `var(--song-radius-md)` + 釉面 |
| 结构升级 | 图+描述 | 增补釉色/工艺/尺寸/产地参数、多角度细节、器物故事 |

### 7.5 Cart.vue

| 样式 | 现值 | 替换为 |
| --- | --- | --- |
| `.cart-item background/radius` | `#fff` / `8px` | `var(--song-bg-paper)` / `var(--song-radius-md)` + `song-card` |
| `.cart-img border-radius` | `6px` | `var(--song-radius-sm)` |
| `.img-err` | `#bbb` / `#f7f7f7` | `var(--song-ink-muted)` / `var(--song-bg-warm-gray)` |
| `.cart-price color` | `#f56c6c` | `var(--song-ink-dai)` |
| `.cart-footer background/radius` | `#fff` / `8px` | `var(--song-bg-paper)` / `var(--song-radius-md)` |
| `.total color` | `#f56c6c` | `var(--song-ink-dai)` |
| `.sub color` | `#999` | `var(--song-ink-muted)` |

### 7.6 Checkout.vue

| 样式 | 现值 | 替换为 |
| --- | --- | --- |
| `.block background/radius` | `#fff` / `8px` | `var(--song-bg-paper)` / `var(--song-radius-md)` + 纸纹 |
| `.tip color` | `#e6a23c` | `var(--song-warning)` |
| `.amount span color` | `#f56c6c` | `var(--song-ink-dai)` |
| `.submit-btn` | `el-button--primary` | `song-btn-primary`（深黛青釉面） |

### 7.7 Orders.vue

| 样式 | 现值 | 替换为 |
| --- | --- | --- |
| `.tab background/color/radius` | `#fff` / `#666` / `14px` | `var(--song-bg-paper)` / `var(--song-ink-soft)` / `var(--song-radius-sm)`（去胶囊） |
| `.tab.active background/color` | `#409eff` / `#fff` | `var(--song-ink-dai)` / `var(--song-bg-paper)` 或天青下划线 |
| `.order-card background/radius` | `#fff` / `8px` | `var(--song-bg-paper)` / `var(--song-radius-md)` + `song-card` |
| `.order-no color` | `#999` | `var(--song-ink-muted)` |
| `.order-amount color` | `#f56c6c` | `var(--song-ink-dai)` |
| `.order-time color` | `#bbb` | `var(--song-ink-muted)` |
| `.order-ops border-top` | `1px solid #f2f2f2` | `1px solid var(--song-divider)` |

### 7.8 OrderDetail.vue

| 样式 | 现值 | 替换为 |
| --- | --- | --- |
| `.od-head / .od-block background/radius` | `#fff` / `8px` | `var(--song-bg-paper)` / `var(--song-radius-md)` + `song-card` |
| `.od-no color` | `#999` | `var(--song-ink-muted)` |
| `.od-amount span color` | `#f56c6c` | `var(--song-ink-dai)` |
| `.od-line color` | `#666` | `var(--song-ink-soft)` |
| `.od-reason color/background` | `#f56c6c` / `#fef0f0` | `var(--song-danger)` / `var(--song-danger-soft)` |
| 时间轴节点色 `color=` | `#67c23a` / `#409eff` / `#909399` | `var(--song-success)` / `var(--song-brand-celadon-deep)` / `var(--song-ink-muted)` |

### 7.9 Pay.vue

| 样式 | 现值 | 替换为 |
| --- | --- | --- |
| `.pay-card background/radius` | `#fff` / `8px` | `var(--song-bg-paper)` / `var(--song-radius-md)` + `song-card` |
| `.pay-amount color` | `#f56c6c` | `var(--song-ink-dai)` |
| `.switch-tip color` | `#999` | `var(--song-ink-muted)` |
| `.pay-btn` | `el-button--primary` | `song-btn-primary` |
| `.pay-link color` | `#409eff` | `var(--song-brand-celadon-deep)` |

### 7.10 PayResult.vue

| 样式 | 现值 | 替换为 |
| --- | --- | --- |
| `.result-icon.success color` | `#67c23a` | `var(--song-success)` |
| `.result-icon.fail color` | `#f56c6c` | `var(--song-danger)` |
| `.result-title` | `20px/600` | 宋体 `song-title` |
| `.result-msg color` | `#666` | `var(--song-ink-soft)` |
| `.stock-alert color/background` | `#f56c6c` / `#fef0f0` | `var(--song-danger)` / `var(--song-danger-soft)` |
| `.result-status color` | `#999` | `var(--song-ink-muted)` |

### 7.11 AftersaleApply.vue

| 样式 | 现值 | 替换为 |
| --- | --- | --- |
| `.as-block background/radius` | `#fff` / `8px` | `var(--song-bg-paper)` / `var(--song-radius-md)` + `song-card` |
| `.req color` | `#f56c6c` | `var(--song-danger)` |
| `.as-line color` | `#666` | `var(--song-ink-soft)` |
| `.as-submit` | `el-button--primary` | `song-btn-primary` |
| `.as-tip color` | `#999` | `var(--song-ink-muted)` |

### 7.12 Profile.vue

| 样式 | 现值 | 替换为 |
| --- | --- | --- |
| `.profile-head background` | `linear-gradient(90deg,#409eff,#79bbff)` | 深黛青/深木材质：`var(--song-tex-dai)` 或 `song-material-wood`（禁蓝色渐变） |
| `.profile-head color` | `#fff` | `var(--song-bg-paper)` |
| `.avatar background` | `rgba(255,255,255,.3)` | `rgba(243,240,232,.25)` + 釉面高光 |
| `.nick` | `18px/600` | 宋体 `var(--song-font-serif)` |
| `.quick-row background/radius` | `#fff` / `8px` | `var(--song-bg-paper)` / `var(--song-radius-md)` |
| `.arrow color` | `#bbb` | `var(--song-ink-muted)` |
| `.logout-btn` | `type="danger" plain` | `song-btn` + `var(--song-danger)` 描边 |

### 7.13 Login.vue / Register.vue（两页样式一致）

| 样式 | 现值 | 替换为 |
| --- | --- | --- |
| `.auth-page background/radius` | `#fff` / `10px` | `var(--song-bg-paper)` / `var(--song-radius-md)` + 釉面 |
| `.auth-title` | `20px/600` | 宋体 `song-title` + `var(--song-ink-dai)` |
| `.auth-link color` | `#666` | `var(--song-ink-soft)` |
| `.auth-link a color` | `#409eff` | `var(--song-brand-celadon-deep)` |
| 登录/注册按钮 | `el-button--primary` | `song-btn-primary` |

### 7.14 MallTabIcon.vue

| 样式 | 现值 | 替换为 |
| --- | --- | --- |
| 图标颜色 | `currentColor`（由父级控制） | 父级 `.is-active` 用 `var(--song-brand-celadon-deep)`，默认 `var(--song-ink-muted)`；线宽保持 1.5/1.9 细线 |

---

## 8. 自检结论

| 检查项 | 结论 |
| --- | --- |
| **页面全集覆盖** | ✅ 14 个页面 + MallLayout + MallTabIcon + mall-h5.scss 全部在映射表中覆盖 |
| **状态覆盖** | ✅ 加载（el-skeleton）、空（el-empty）、错误（el-message / stock-alert / od-reason）、成功/失败支付、库存售罄标签、表单校验、未登录跳转均在改造口径内；初始/加载/成功/失败/空五态色值都有对应 token |
| **字段一致性** | ✅ 不发明后端字段。所有字段沿用现有 `productId/productName/subTitle/price/quantity/image/description`、`orderNo/status/totalAmount/payAmount/items/receiverName/receiverPhone/receiverAddress/createTime/payTime/deliverTime/receiveTime`、`reason`、`phone/password/confirmPassword`；釉色/工艺/尺寸/产地为**展示位建议**，仅用现有 `description/subTitle` 承载，不新增接口字段 |
| **禁止事项核对** | ✅ 无国潮/红金堆砌（红改暗陶红 `#9A6A5E`）；✅ 无祥云龙凤灯笼；✅ 无满屏水墨山水（仅极淡开片/纸纹）；✅ 无古风游戏 UI；✅ 无大圆角（全部 ≤10px，tab 去胶囊）；✅ 无玻璃拟态（`.song-nav` 显式 `backdrop-filter:none`，半透明仅宣纸实色）；✅ 无霓虹渐变（渐变均为低饱和材质模拟）；✅ 非普通白底黑字 SaaS（米白/暖灰底 + 宋体 + 材质 + 深黛青）；✅ 不牺牲购物效率（组件尺寸、交互链路不变，仅换肤）；✅ 传统文化融入设计系统而非套元素 |
| **token 一致性** | ✅ SCSS 与本文档 token 命名完全一致，均 `--song-` 前缀 |
| **边界** | ✅ 仅新建 `song-porcelain.scss` 与本文档；未改任何 `.vue`、`mall-h5.scss`、角色/状态文件 |

> 交接说明：本文件为设计契约，交四大开发按映射表落地；改完后由司马懿按本自检表验收。涉及接口/字段疑问反馈郭嘉，业务一致性由荀彧审查。
