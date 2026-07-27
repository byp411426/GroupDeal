#!/usr/bin/env python3
"""
Fix price calculation and redistribute products to empty categories.
Usage: python3 fix_data.py > /tmp/fix.sql && mysql -h127.0.0.1 -uroot -p12345678 group_buy_market < /tmp/fix.sql
"""
import random
random.seed(42)

def esc(s):
    return str(s).replace("\\", "\\\\").replace("'", "\\'")

# ── Category data for empty categories ──────────────────────────────
# Format: cat_id -> (brands[], products[], desc)
EMPTY_CAT = {}

EMPTY_CAT[1003] = (['华为','小米','苹果','三星','佳明','Amazfit'],
 [('智能手表','AMOLED高清屏 血氧心率监测 NFC支付'),
  ('运动手表','GPS定位 100+运动模式 14天续航'),
  ('健康手环','心率血氧监测 睡眠追踪 50米防水'),
  ('儿童手表','4G通话 视频通话 精准定位 AI问答'),
  ('蓝牙耳机','主动降噪 蓝牙5.3 单次续航8小时')],
 '精密传感器实时监测心率血氧睡眠等健康数据，24小时守护您的健康。高清AMOLED屏幕显示细腻，阳光下清晰可见。超长续航无需频繁充电，50米防水满足游泳需求。')

EMPTY_CAT[1102] = (['罗技','雷蛇','樱桃','IKBC','Keychron','达尔优','双飞燕'],
 [('机械键盘','青轴红轴茶轴 RGB背光 PBT键帽'),
  ('游戏鼠标','16000DPI 传感器 可编程按键 轻量化'),
  ('无线鼠标','静音按键 2.4G蓝牙双模 充电续航'),
  ('显示器','27英寸4K IPS Type-C反向充电'),
  ('音箱','2.0声道 蓝牙5.0 木质箱体 HiFi音质'),
  ('摄像头','1080P高清 自动对焦 双麦克风降噪')],
 '采用专业级元器件，手感细腻反馈精准。人体工学设计长时间使用不疲劳，RGB灯效自定义炫酷个性。即插即用免驱设计，兼容Windows/Mac双系统。')

EMPTY_CAT[1103] = (['华为','TP-LINK','小米','群晖','威联通','华硕'],
 [('千兆路由器','WiFi6 3000M穿墙王 Mesh组网'),
  ('NAS网络存储','4盘位 2.5G网口 数据备份'),
  ('交换机','8口千兆 非管理型 即插即用'),
  ('网线','六类千兆 成品跳线 纯铜无氧铜'),
  ('无线网卡','AX3000 WiFi6 PCIe 蓝牙5.2')],
 '采用新一代WiFi6技术，传输速率大幅提升，支持更多设备同时连接。Beamforming信号增强技术，穿墙能力更强覆盖更广。Mesh组网一键扩展，大户型无死角覆盖。')

EMPTY_CAT[1202] = (['美的','九阳','苏泊尔','老板','方太','松下','格兰仕'],
 [('破壁机','加热破壁 八刀头 预约 免洗'),
  ('电饭煲','4L IH加热 柴火饭 智能预约'),
  ('空气炸锅','5L大容量 可视窗口 无油低脂'),
  ('豆浆机','破壁免滤 加热 预约 静音'),
  ('电烤箱','32L 上下管独立控温 旋转烤叉'),
  ('微波炉','变频 微波烤箱一体 智能菜单'),
  ('洗碗机','嵌入式8套 烘干除菌 智能洗'),
  ('电压力锅','5L IH加热 一锅双胆 预约')],
 '食品级304不锈钢内胆，安全健康无异味。智能预设菜单一键操作，厨房小白也能做大餐。大容量设计满足全家需求，可拆卸部件清洗方便。多重安全保护。')

EMPTY_CAT[1203] = (['戴森','小米','美的','莱克','舒乐氏','追觅'],
 [('扫地机器人','激光导航 自动集尘 拖地一体'),
  ('吸尘器','无线手持 大吸力 多刷头配置'),
  ('空气净化器','CADR600 甲醛过滤 负离子'),
  ('加湿器','4L大容量 超声波静音 恒湿'),
  ('电风扇','直流变频 静音 自然风模拟'),
  ('挂烫机','手持蒸汽 2档调温 平烫挂烫')],
 '采用无刷电机动力强劲，续航持久噪音低。智能感应系统自动调节功率，高效节能。HEPA滤网有效过滤PM2.5和细菌，守护呼吸健康。人体工学设计轻巧灵活。')

EMPTY_CAT[1303] = (['都市丽人','爱慕','曼妮芬','蕉内','舒雅','南极人','内外'],
 [('无痕内衣','无钢圈 聚拢 舒适无痕 大码可选'),
  ('冰丝内裤','纯棉裆 抗菌 冰丝透气 无痕'),
  ('睡衣套装','纯棉 翻领 长袖长裤 居家'),
  ('运动内衣','高强度防震 透气 背心式'),
  ('保暖内衣','加绒加厚 发热纤维 圆领套头'),
  ('塑身衣','收腹提臀 一体式 无痕 舒适')],
 '采用亲肤面料，柔软透气不刺激皮肤。无钢圈无痕设计，穿着舒适零束缚。3D立体剪裁贴合身形，聚拢效果自然。抗菌里裆健康卫生，抑菌率99%。')

EMPTY_CAT[1602] = (['雀巢','星巴克','农夫山泉','元气森林','喜茶','瑞幸'],
 [('挂耳咖啡','精选阿拉比卡 中度烘焙 10包装'),
  ('冻干咖啡','冷热即溶 0添加 办公便携'),
  ('蜂蜜','洋槐蜜 成熟蜜 结晶'),
  ('红茶','正山小种 武夷山原产 花果香'),
  ('气泡水','0糖0脂 白桃味 整箱24罐'),
  ('麦片','即食 水果坚果 无糖添加'),
  ('奶茶','自热奶茶 随时冲泡 醇香丝滑')],
 '精选原产地优质原料，传统工艺精制。冲泡方便快捷，3秒即溶。0添加蔗糖健康轻负担，适合日常饮用。独立包装锁住新鲜，方便携带。')

EMPTY_CAT[1603] = (['金龙鱼','福临门','十月稻田','康师傅','自嗨锅','海底捞'],
 [('东北大米','五常稻花香 当季新米 真空包装'),
  ('食用油','非转基因 压榨 葵花籽油 5L'),
  ('自热火锅','麻辣牛肉 方便自热 无需明火'),
  ('方便面','整箱装 红烧牛肉 大份量'),
  ('面粉','高筋 包子馒头面条通用 5kg'),
  ('杂粮礼盒','8种杂粮 配料均衡 独立包装'),
  ('螺蛳粉','柳州正宗 浓汤大包 加臭加辣')],
 '精选当季新粮，新鲜脱壳锁住营养。真空包装保鲜防虫蛀，煮饭软糯香甜。正规厂家生产，通过食品安全认证。营养均衡搭配健康膳食。')

EMPTY_CAT[1701] = (['果农直供','产地直发','鲜果园','天天鲜果','田园优选'],
 [('阿克苏苹果','冰糖心 脆甜多汁 5斤装'),
  ('砂糖橘','广西沃柑 皮薄无核 10斤'),
  ('脐橙','赣南脐橙 爆汁纯甜 净重9斤'),
  ('车厘子','智利JJ级 大果 鲜红饱满 2斤'),
  ('蓝莓','云南大果 新鲜采摘 4盒装'),
  ('芒果','海南贵妃芒 香甜细腻 5斤'),
  ('猕猴桃','翠香绿心 软糯香甜 净重3斤'),
  ('草莓','丹东红颜 新鲜现采 2盒装')],
 '产地直发新鲜采摘，从枝头到餐桌最快48小时。自然成熟不催熟不打蜡，保留天然果香和营养。精心挑选大果好果，坏果包赔。')

EMPTY_CAT[1702] = (['温氏','圣农','德清源','雨润','双汇','正大'],
 [('土鸡蛋','散养 营养丰富 30枚装'),
  ('鸡胸肉','即食 低脂高蛋白 健身代餐'),
  ('牛肉卷','原切 涮火锅 肥瘦相间 500g'),
  ('牛排','整切原切 西冷眼肉 厚切'),
  ('鸡翅中','新鲜 冷链配送 烤炸炖'),
  ('火腿肠','王中王 经典 整箱40根'),
  ('羊肉卷','内蒙羔羊 原切 涮肉 500g')],
 '源头直供新鲜直达，全程冷链配送锁住新鲜。严格检验检疫，食品安全有保障。精选优质品种科学散养，肉质鲜嫩营养丰富。')

EMPTY_CAT[1703] = (['海鲜直供','渤海湾','远洋捕捞','渔港直发','深海鲜'],
 [('大闸蟹','阳澄湖精品 公4两母3两 8只礼盒'),
  ('对虾','渤海湾 鲜活直发 净重2斤'),
  ('北极甜虾','野生冷鲜 即食 净重1斤'),
  ('三文鱼','挪威进口 刺身级 厚切300g'),
  ('扇贝','鲜活 带黄 净重2斤'),
  ('鲈鱼','鲜活 海钓 清蒸最佳'),
  ('生蚝','乳山鲜蚝 带壳 净重5斤'),
  ('龙虾','波士顿龙虾 鲜活 1.5斤/只')],
 '深海捕捞鲜活直发，全程冷链锁鲜配送。源头直供层层质检，确保鲜活到家。富含优质蛋白和DHA，营养价值高。')

EMPTY_CAT[1801] = (['花王','帮宝适','好奇','大王','妈咪宝贝','babycare'],
 [('纸尿裤','超薄透气 NB/S/M/L/XL 各尺码'),
  ('拉拉裤','学步裤 易穿脱 大码 一箱装'),
  ('婴儿湿巾','加厚80抽 纯水无添加 10包'),
  ('棉柔巾','干湿两用 纯棉 婴儿专用 6包'),
  ('隔尿垫','一次性 防水 便携 50片')],
 '采用日本进口高分子吸水材料，瞬间锁水不反渗。超薄透气设计宝宝屁屁干爽不红。3D立体裁剪贴合宝宝身形，活动自如不侧漏。无荧光剂无香精。')

EMPTY_CAT[1802] = (['飞鹤','伊利','君乐宝','合生元','美素佳儿','亨氏','嘉宝'],
 [('婴儿奶粉','1段2段3段 新国标 900g罐装'),
  ('米粉','高铁 强化铁 大米米粉 225g'),
  ('果泥','多种水果 无添加 4个月+ 3袋'),
  ('磨牙棒','无糖无盐 婴儿饼干 6个月+'),
  ('营养面','宝宝细面 多种蔬菜 6个月+'),
  ('奶酪棒','高钙干酪 儿童零食 独立包装')],
 '精选优质牧场奶源，新鲜生乳一次成粉锁住营养。新国标配方科学配比，添加DHA/ARA/益生元助力宝宝成长。经过严格检测无添加无农残，安全放心。')

EMPTY_CAT[1803] = (['巴拉巴拉','安踏儿童','361°童装','斐乐儿童','笛莎','安奈儿'],
 [('儿童T恤','纯棉 短袖 男女童 100-160cm'),
  ('童装套装','春秋 运动套装 透气 110-150cm'),
  ('儿童羽绒服','白鸭绒 轻薄保暖 连帽 100-160cm'),
  ('童鞋','运动鞋 魔术贴 防滑 26-35码'),
  ('连衣裙','女童 纱裙 公主风 110-150cm'),
  ('校服裤','运动裤 加绒 男女童 120-160cm')],
 '采用A类婴儿级面料，安全无毒无荧光剂。亲肤柔软透气，呵护宝宝娇嫩肌肤。活泼配色和可爱图案，孩子爱穿。宽松版型方便活动，松紧腰穿脱方便。')

EMPTY_CAT[1902] = (['收纳博士','禧天龙','宜家','禧伴','百露','美丽雅'],
 [('收纳箱','大容量 带盖 码放 66L'),
  ('衣物收纳袋','无纺布 透气 防潮 可折叠'),
  ('真空压缩袋','手动电动泵 衣物被子压缩 省空间'),
  ('抽屉式收纳','透明 分格 化妆品桌面'),
  ('厨房收纳架','多层 台面 碗碟沥水'),
  ('衣架','防滑 无痕 西装大衣 10个装')],
 '采用优质PP材质，坚固耐用不含BPA。透明可视设计一目了然，方便找物。叠加码放设计省空间，整洁有序。防潮防尘密封性好，保护衣物被褥。')

EMPTY_CAT[2001] = (['苏泊尔','爱仕达','双立人','康巴赫','炊大皇','九阳'],
 [('不粘锅','麦饭石 煎锅 28cm 少油烟'),
  ('炒锅','铁锅 无涂层 经开锅 32cm'),
  ('炖锅','陶瓷砂锅 闷煮煲汤 4L'),
  ('奶锅','不锈钢 复合底 18cm 煮奶'),
  ('蒸锅','不锈钢 三层 大容量 28cm'),
  ('高压锅','不锈钢 安全防爆 6L 快速烹饪')],
 '采用食品级不锈钢铝合金材质，安全无毒不含重金属。不粘涂层少油烟健康烹饪，易清洗。复合锅底导热均匀节能省时，适用燃气灶和电磁炉。')

EMPTY_CAT[2002] = (['景德镇','华光','红叶','松发','唯尊','永丰源'],
 [('碗碟套装','骨瓷 家用 6碗6碟 釉下彩'),
  ('玻璃杯','耐高低温 玻璃 水杯 6只装'),
  ('筷子','合金防滑 无漆 10双装'),
  ('刀叉勺','不锈钢 西餐具 三件套 6人份'),
  ('保温杯','316不锈钢 大容量 保温12小时'),
  ('茶具','陶瓷 功夫茶 整套 礼盒装')],
 '采用高温烧制骨质瓷，轻薄通透结实耐用。釉下彩工艺无铅镉安全健康，可直接接触食物。精美花纹装饰提升餐桌格调。耐高温可微波炉和洗碗机使用。')

EMPTY_CAT[2101] = (['舒华','英派斯','诺德士','乔山','必艾奇','迪卡侬'],
 [('跑步机','静音 折叠 减震 电动坡度'),
  ('动感单车','静音飞轮 可调阻力 坐垫减震'),
  ('哑铃','可调节 20kg 电镀 包胶'),
  ('瑜伽垫','加厚 TPE 防滑 加长 183x68cm'),
  ('划船机','实木 水阻 静音 APP连接'),
  ('腹肌轮','加宽 双轮 防滑 回弹'),
  ('拉力器','弹力带 多档调节 门上安装')],
 '采用商用级钢结构，承重稳定安全可靠。静音电机和轴承，不扰邻居家用静音。人体工学设计保护关节，科学锻炼不伤身。折叠收纳省空间。')

EMPTY_CAT[2103] = (['安踏','李宁','耐克','阿迪达斯','斐乐','安德玛'],
 [('运动T恤','速干 透气 网眼 健身跑步'),
  ('运动裤','弹力 修身 侧口袋 跑步训练'),
  ('运动套装','男女同款 速干 短袖+短裤'),
  ('瑜伽裤','高腰 提臀 裸感 无痕 女士'),
  ('运动文胸','高强度防震 透气 背心式'),
  ('运动外套','防风 透气 连帽 轻薄 跑步')],
 '采用速干科技面料，排汗透气运动中保持干爽。四向弹力面料活动自如不紧绷，不限制运动幅度。人体工学剪裁贴合身形，减少风阻提升运动表现。')

EMPTY_CAT[2201] = (['人民文学','中信出版','机械工业','电子工业','人民邮电','北京大学'],
 [('活着','余华 经典文学 现当代小说'),
  ('三体','刘慈欣 科幻 全三册 获奖作品'),
  ('认知觉醒','自我管理 个人成长 认知提升'),
  ('孙子兵法','古典军事 国学精粹 注释版'),
  ('Python编程','从入门到实践 编程入门 计算机书'),
  ('明朝那些事儿','历史通俗 当年明月 全集9册'),
  ('非暴力沟通','心理学 人际沟通 情感关系')],
 '正版出版社直供，印刷清晰纸张优良。内容经典广受好评，读者口碑推荐。适合青少年和成人阅读，开拓视野提升认知。平装精装可选。')

EMPTY_CAT[2202] = (['晨光','真彩','得力','斑马','百乐','无印良品'],
 [('中性笔','0.5mm 黑色 12支装 速干顺滑'),
  ('笔记本','A5 线圈本 加厚 80页 可撕'),
  ('文具盒','多功能 大容量 收纳 双层'),
  ('书包','减负护脊 防水 大容量 小学生'),
  ('荧光笔','6色 水性 不透色 标记笔'),
  ('修正带','顺滑不卡纸 65mm 大容量')],
 '采用环保材料通过SGS认证，安全无毒无异味。墨水速干顺滑出水不断墨，书写流畅。耐用材料经久耐用不易损坏。设计人性化细节贴心。')

EMPTY_CAT[2203] = (['得力','齐心','晨光','广博','真彩','Delixi'],
 [('计算器','太阳能 双电源 12位 大屏'),
  ('文件夹','A4 资料册 40页 透明 多色'),
  ('订书机','标准型 中号 不卡钉 省力'),
  ('便利贴','4色 76x76mm 100张/本 5本装'),
  ('剪刀','不锈钢 尖头 办公家用 修眉'),
  ('胶带','透明 宽胶 办公 封箱 大卷')],
 '办公必备用品，品质可靠耐用。人性化设计使用便捷高效。环保材质安全无害。多场景适用：办公学习居家。性价比高。')

EMPTY_CAT[2302] = (['龟牌','3M','车仆','标榜','固特威','保赐利'],
 [('洗车液','中性不伤漆 浓缩 泡沫丰富 5L'),
  ('车蜡','硬蜡 抛光 增亮 防水'),
  ('玻璃水','-25度不冻 去虫胶 去油膜 2L'),
  ('镀膜','纳米镀晶 防水 耐高温 增亮'),
  ('内饰清洁','皮革塑料清洁 深层去污 不伤材质'),
  ('除味炭包','竹炭 活性炭 车用 去甲醛 除味')],
 '专业配方不伤车漆，温和高效去污。深层清洁不留水痕，令漆面光亮如新。纳米技术形成保护膜，持久防尘防雨驱水。安全环保无腐蚀性。')

EMPTY_CAT[2303] = (['海康威视','70迈','盯盯拍','小米','360','华为'],
 [('行车记录仪','4K高清 前后双录 夜视 停车监控'),
  ('车载充电器','PD快充 双口 Type-C+USB'),
  ('车载手机支架','重力感应 无线充电 自动夹紧'),
  ('胎压监测','外置太阳能 实时监测 报警'),
  ('车载吸尘器','无线 大吸力 多吸嘴 便携'),
  ('车载空气净化器','HEPA过滤 负离子 除甲醛')],
 '采用专业影像传感器，4K超清录制日夜清晰。WiFi直连手机APP，实时查看回放下载。循环录制自动覆盖，G-sensor紧急锁定碰撞画面。')

EMPTY_CAT[2401] = (['蓝月亮','立白','奥妙','汰渍','碧浪','威露士'],
 [('洗衣液','深层去污 护色亮彩 4kg+1kg'),
  ('洗衣凝珠','8倍洁净 留香珠 30颗装'),
  ('柔顺剂','衣物柔滑 留香 护色 3L'),
  ('内衣洗衣液','抑菌除螨 内衣专用 温和'),
  ('衣领净','预洗 喷雾 强力去渍 不伤衣'),
  ('彩漂液','氧系漂白 增艳 去渍 护色')],
 '采用生物酶配方，深层分解顽固污渍。护色亮彩技术不伤衣物纤维，洗后衣物鲜亮如新。低泡易漂洗省水省时，机洗手洗均可使用。')

EMPTY_CAT[2402] = (['维达','心相印','洁柔','清风','植护','得宝'],
 [('抽纸','3层 120抽 整箱30包 竹纤'),
  ('卷纸','4层 180g 12卷 原木纯品'),
  ('湿厕纸','可冲散 40片 温和清洁 3包'),
  ('厨房纸巾','大卷 加厚 吸油吸水 4卷'),
  ('婴儿湿巾','加厚80抽 纯水无添加 5包'),
  ('洗脸巾','纯棉 一次性 干湿两用 3包')],
 '采用原生木竹纤维，柔软亲肤不掉屑。4层加厚设计，湿水不破韧性好。无荧光剂无漂白剂，安全健康可直接接触食物。环保降解材料。')

EMPTY_CAT[2403] = (['佳洁士','高露洁','黑人','舒客','云南白药','舒适达'],
 [('牙膏','美白 多效 140g 早晚装'),
  ('电动牙刷','声波 5档 USB充电 续航60天'),
  ('牙线棒','超细 顺滑 不伤牙 50支装'),
  ('漱口水','0酒精 抑菌 清新口气 500ml'),
  ('冲牙器','便携 3档 高效清洁 防水'),
  ('牙膏套装','早晚牙膏+牙刷 一家三口装')],
 '含氟配方有效防蛀固齿，美白去渍口气清新。专业临床试验验证，安全无副作用。温和泡沫不刺激口腔，适合日常使用。')

EMPTY_CAT[2501] = (['皇家','雀巢','比瑞吉','耐威克','麦富迪','路斯'],
 [('狗粮','成犬 天然粮 10kg 无谷 高蛋白'),
  ('狗零食','鸡肉条 训练奖励 磨牙洁齿 500g'),
  ('狗窝','可拆洗 四季通用 加厚保暖'),
  ('牵引绳','胸背带 防爆冲 反光 可调节'),
  ('狗笼','折叠 不锈钢 大型犬 加粗'),
  ('磨牙棒','牛皮骨 狗狗洁齿 零食 10根')],
 '精选天然食材科学配方，营养均衡全面。无人工色素香精防腐剂，健康安全。高蛋白低碳水，符合犬类消化需求。添加维生素矿物质。')

EMPTY_CAT[2502] = (['皇家','渴望','爱肯拿','网易严选','卫仕','麦富迪'],
 [('猫粮','成猫 无谷 天然粮 5kg 高蛋白'),
  ('猫砂','豆腐砂 可冲马桶 结团 除臭 6L'),
  ('猫窝','四季通用 可拆洗 温暖舒适'),
  ('猫抓板','瓦楞纸 大号 磨爪 猫窝两用'),
  ('猫罐头','主食罐 金枪鱼 营养 85g*12'),
  ('猫爬架','实木 多层 稳固 大型猫咪')],
 '选用高品质原料，营养全面适口性好。无谷物低敏配方，减少肠胃负担。添加牛磺酸护眼护心，毛发亮泽。99%除臭率猫砂，快速结团不粘底。')

EMPTY_CAT[2503] = (['怡亲','喵朵','CATLINK','霍曼','小佩'],
 [('宠物沐浴露','猫狗通用 抑菌除味 燕麦温和'),
  ('宠物尿垫','一次性 防漏 加厚 50片'),
  ('除味剂','生物酶分解 安全无毒 喷雾'),
  ('指甲剪','猫狗通用 防断甲 安全挡板'),
  ('智能猫砂盆','自动清理 APP监控 防夹猫'),
  ('梳毛器','去浮毛 按摩 不伤皮毛 自清洁')],
 '温和配方不刺激宠物皮肤，pH值平衡专为宠物设计。天然植物精华去味抑菌不伤毛发。高效酶解技术分解异味分子，非掩盖式除味。')

# ── Generate SQL ────────────────────────────────────────────────────
print("SET NAMES utf8mb4;")
print("SET FOREIGN_KEY_CHECKS=0;")
print("")

# Step 1: Fix prices - use correct calculation (original*7 for original, original*7*0.92 for sale, original*7*0.82 for group)
# We need to reverse the incorrect calculation first, then redo it properly
# Current: original_price = correct (usd*7), but sale/group were computed with updated original_price
# So: actual_original_usd = original_price / 7
# Then: sale = actual_original_usd * 7 * 0.92 = original_price * 0.92
# And: group = actual_original_usd * 7 * 0.82 = original_price * 0.82
print("-- Fix prices: recalculate from original_price")
print("UPDATE goods_sku SET")
print("  sale_price = ROUND(original_price * 0.92, 0),")
print("  group_price = ROUND(original_price * 0.82, 0);")
print("")

# Step 2: Redistribute SPUs to empty categories
# Strategy: Take SPUs from 9901 (other, 34 products) and redistribute to empty categories
# We need to also update goods_sku and legacy sku for these SPUs

# For each empty category, pick some SPUs from 9901 and move them
# We'll use MOD to spread them out

# List of empty categories with their target parent
empty_cats = sorted(EMPTY_CAT.keys())

# How many SPUs to assign to each empty category (roughly equal distribution)
# Total SPUs in 9901: 34. We have 30 empty categories, so ~1 per category
# But some categories need more (like 17xx, 18xx, 22xx, 24xx, 25xx which have no siblings)
# Let's assign more to completely empty level-1 categories

# Completely empty level-1: 17(生鲜), 18(母婴), 22(图书), 24(个护), 25(宠物)
# Partially empty: 1003, 1102, 1103, 1202, 1203, 1303, 1602, 1603, 1902, 2001, 2002, 2101, 2103, 2302, 2303

# For completely empty level-1 categories (each has 3 subcategories):
# 17: 1701, 1702, 1703 -> need ~15 SPUs total
# 18: 1801, 1802, 1803 -> need ~15 SPUs total
# 22: 2201, 2202, 2203 -> need ~15 SPUs total
# 24: 2401, 2402, 2403 -> need ~15 SPUs total
# 25: 2501, 2502, 2503 -> need ~15 SPUs total
# That's 75 SPUs, but we only have 34 in 9901. Not enough!

# Alternative: also take from categories with many products
# 1001 has 54, 1301 has 51, 1601 has 61, 2003 has 57, 1004 has 50
# We can take ~10 from each of these to redistribute

# Simplified approach: assign each empty category a batch of SPUs
# Take SPUs in order from the pool and assign them

# Build a pool of SPUs to redistribute
# From 9901 (34) + from 1001 (10) + from 1301 (10) + from 1601 (10) + from 2003 (10) + from 1004 (10)
# Total pool: 84 SPUs

# Assign SPUs to empty categories
# For each empty category, assign 2-3 SPUs

print("-- Redistribute SPUs to empty categories")
print("")

# Create a temp table approach: use spu_id ranges to select SPUs for redistribution
# From 9901: spu_ids are those with category_id=9901
# We need to select actual spu_ids and reassign them

# Generate redistribution: for each empty category, take N SPUs from the pool
# and update them with the new category's product data

# We'll use a simple approach: for each empty category, use MOD on a sequence
# to select SPUs from the source categories

# Source SPUs: category_id IN (9901, 1001, 1301, 1601, 2003, 1004)
# We'll take every Nth SPU from these categories

spu_pool = []
for cat in [9901, 1001, 1301, 1601, 2003, 1004]:
    count = {9901: 34, 1001: 10, 1301: 10, 1601: 10, 2003: 10, 1004: 10}[cat]
    # Generate placeholder spu_ids - actual selection will be done by SQL
    pass

# Simplified: for each empty category, select SPUs from the pool using LIMIT
# and update them

# For each empty category, generate UPDATE statements
# We'll assign SPUs using a round-robin approach with actual spu_id values

# Since we can't easily select specific spu_ids without knowing them,
# let's use a different approach: use subqueries to select SPUs

# For each empty category, assign some SPUs from the pool
# and update their category_id, goods_name, brand_name, sub_title, description

# We'll process each empty category one by one
for cat_id in empty_cats:
    brands, products, desc = EMPTY_CAT[cat_id]
    n = len(products)
    
    # How many SPUs to assign to this category
    if cat_id in [1701, 1702, 1703, 1801, 1802, 1803, 2201, 2202, 2203, 2401, 2402, 2403, 2501, 2502, 2503]:
        # Completely empty level-1 categories: assign 4-5 each
        num_assign = 5
    else:
        # Partially empty categories: assign 2-3 each
        num_assign = 3
    
    print(f"-- Assign SPUs to category {cat_id}")
    
    # Use a subquery to select SPUs from the pool that haven't been reassigned yet
    # We'll track reassigned SPUs using a marker (source_type = 'REASSIGNED')
    
    for j in range(num_assign):
        brand = brands[j % len(brands)]
        pname, psub = products[j % n]
        gname = f"{brand}{pname}"
        gsub = f"{brand} {pname} {psub}"
        
        # Select one SPU from the pool that hasn't been reassigned yet
        # and update it with the new category data
        print(f"""UPDATE goods_spu s
SET s.category_id = {cat_id},
    s.goods_name = '{esc(gname)}',
    s.brand_name = '{esc(brand)}',
    s.sub_title = '{esc(gsub)}',
    s.description = '{esc(desc)}'
WHERE s.spu_id = (
    SELECT spu_id FROM (
        SELECT spu_id FROM goods_spu
        WHERE category_id IN (9901, 1001, 1301, 1601, 2003, 1004)
        AND source_type != 'REASSIGNED'
        ORDER BY spu_id
        LIMIT 1
    ) AS tmp
)
AND s.source_type != 'REASSIGNED';

-- Mark as reassigned
UPDATE goods_spu SET source_type = 'REASSIGNED' WHERE category_id = {cat_id} AND goods_name = '{esc(gname)}' LIMIT 1;
""")
    
    print("")

# Update goods_sku for all reassigned SPUs
print("-- Update goods_sku names for all SPUs")
print("UPDATE goods_sku k JOIN goods_spu s ON k.spu_id=s.spu_id SET k.sku_name=s.goods_name;")
print("")

# Update legacy sku table
print("-- Update legacy sku table")
print("UPDATE sku sk JOIN goods_spu s ON sk.goods_id=s.spu_id SET sk.goods_name=s.goods_name WHERE sk.goods_id BETWEEN 10001 AND 10567;")
print("")

# Reset source_type back to original values
print("-- Reset source_type markers")
print("UPDATE goods_spu SET source_type='CRAWL' WHERE source_type='REASSIGNED';")
print("")

print("SET FOREIGN_KEY_CHECKS=1;")
print("SELECT 'Data fix completed!' AS result;")
