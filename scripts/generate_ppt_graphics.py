from pathlib import Path

W = 1600
H = 900
OUT = Path("docs/assets/ppt_graphics")


def page(body: str, bg: str = "#F6FAFF") -> str:
    return (
        f'<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}" '
        f'viewBox="0 0 {W} {H}">\n'
        f'<rect width="{W}" height="{H}" fill="{bg}"/>\n'
        f"{body}\n"
        "</svg>\n"
    )


def card(x, y, w, h, title, lines, fill="#FFFFFF", accent="#1F6FB2") -> str:
    text = [
        f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="28" fill="{fill}" stroke="#D8E6F5" stroke-width="3"/>',
        f'<rect x="{x}" y="{y}" width="{w}" height="14" rx="7" fill="{accent}"/>',
        f'<text x="{x + 28}" y="{y + 58}" font-size="34" font-weight="700" '
        'font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#16324F">'
        f"{title}</text>",
    ]
    for i, line in enumerate(lines):
        text.append(
            f'<text x="{x + 28}" y="{y + 108 + i * 42}" font-size="26" '
            'font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#36516B">'
            f"{line}</text>"
        )
    return "\n".join(text)


def pill(x, y, w, h, label, fill="#E8F2FB", color="#1F6FB2") -> str:
    return (
        f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{h/2:.0f}" fill="{fill}"/>'
        f'<text x="{x + w / 2:.0f}" y="{y + h / 2 + 10:.0f}" text-anchor="middle" '
        f'font-size="28" font-weight="700" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="{color}">{label}</text>'
    )


def arrow(x1, y1, x2, y2, color="#5A7FA6", width=8) -> str:
    return (
        f'<path d="M{x1} {y1} L{x2} {y2}" stroke="{color}" stroke-width="{width}" fill="none" '
        'marker-end="url(#arrow)"/>'
    )


def defs() -> str:
    return """
<defs>
  <marker id="arrow" markerWidth="16" markerHeight="16" refX="12" refY="8" orient="auto">
    <path d="M0,0 L16,8 L0,16 z" fill="#5A7FA6"/>
  </marker>
</defs>
"""


def write(name: str, body: str, bg: str = "#F6FAFF") -> None:
    OUT.mkdir(parents=True, exist_ok=True)
    (OUT / name).write_text(page(defs() + body, bg), encoding="utf-8")


def background_pain() -> None:
    body = """
<circle cx="800" cy="430" r="150" fill="#1F6FB2"/>
<text x="800" y="400" text-anchor="middle" font-size="48" font-weight="700" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#FFFFFF">实习管理</text>
<text x="800" y="460" text-anchor="middle" font-size="48" font-weight="700" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#FFFFFF">核心痛点</text>
""" + card(90, 120, 360, 210, "学校侧", ["信息分散，人工汇总成本高", "过程监管难，追踪滞后", "缺少统一数据出口"], accent="#2B8ED6") \
        + card(1150, 120, 360, 210, "学生侧", ["信息填报重复，流程割裂", "岗位检索效率低", "投递后状态不透明"], accent="#43A9E5") \
        + card(620, 620, 360, 210, "企业侧", ["岗位发布与筛选效率低", "沟通记录难沉淀", "缺少统一协同入口"], accent="#76BDEB") \
        + arrow(450, 240, 650, 350) + arrow(1150, 240, 950, 350) + arrow(800, 620, 800, 580)
    write("01_研究背景_痛点.svg", body)


def status_timeline() -> None:
    body = """
<path d="M180 520 L1420 520" stroke="#9EB9D4" stroke-width="12" stroke-linecap="round"/>
<circle cx="280" cy="520" r="32" fill="#1F6FB2"/>
<circle cx="760" cy="520" r="32" fill="#2F8FD6"/>
<circle cx="1240" cy="520" r="32" fill="#43A9E5"/>
<text x="280" y="450" text-anchor="middle" font-size="34" font-weight="700" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#16324F">国外研究</text>
<text x="280" y="580" text-anchor="middle" font-size="24" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#36516B">起步较早</text>
<text x="280" y="616" text-anchor="middle" font-size="24" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#36516B">重过程追踪与协同</text>
<text x="760" y="450" text-anchor="middle" font-size="34" font-weight="700" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#16324F">国内研究</text>
<text x="760" y="580" text-anchor="middle" font-size="24" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#36516B">近年发展较快</text>
<text x="760" y="616" text-anchor="middle" font-size="24" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#36516B">多停留在功能拼接</text>
<text x="1240" y="450" text-anchor="middle" font-size="34" font-weight="700" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#16324F">本文切入点</text>
<text x="1240" y="580" text-anchor="middle" font-size="24" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#36516B">精准管理</text>
<text x="1240" y="616" text-anchor="middle" font-size="24" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#36516B">过程协同 + 推荐能力</text>
""" + card(120, 110, 420, 210, "共性结论", ["流程闭环是成熟平台的核心特征", "多角色协同与过程数据沉淀很关键"], accent="#1F6FB2") \
        + card(1060, 110, 420, 210, "论文定位", ["将“信息管理”升级为“精准管理”", "把设计、实现、测试串成完整链路"], accent="#43A9E5")
    write("02_研究现状_时间轴.svg", body)


def goals_triangle() -> None:
    body = """
<polygon points="800,140 430,690 1170,690" fill="#EAF3FC" stroke="#D6E5F4" stroke-width="4"/>
<circle cx="800" cy="260" r="120" fill="#1F6FB2"/>
<circle cx="560" cy="590" r="120" fill="#2F8FD6"/>
<circle cx="1040" cy="590" r="120" fill="#43A9E5"/>
<text x="800" y="250" text-anchor="middle" font-size="38" font-weight="700" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#FFF">管理目标</text>
<text x="800" y="300" text-anchor="middle" font-size="28" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#FFF">流程闭环</text>
<text x="560" y="580" text-anchor="middle" font-size="38" font-weight="700" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#FFF">研究目标</text>
<text x="560" y="630" text-anchor="middle" font-size="28" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#FFF">精准匹配</text>
<text x="1040" y="580" text-anchor="middle" font-size="38" font-weight="700" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#FFF">工程目标</text>
<text x="1040" y="630" text-anchor="middle" font-size="28" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#FFF">安全可控</text>
""" + pill(640, 440, 320, 68, "研究方法：文献调研 + 需求分析 + 设计实现 + 系统测试", fill="#FFFFFF") \
        + card(120, 120, 260, 150, "创新点1", ["推荐模型融入离线 + 在线修正"], accent="#1F6FB2") \
        + card(1220, 120, 260, 150, "创新点2", ["岗位生命周期与同步机制"], accent="#2F8FD6") \
        + card(650, 640, 300, 130, "创新点3", ["多角色权限与互斥约束"], accent="#43A9E5")
    write("03_研究目标_三角图.svg", body)


def business_flow() -> None:
    nodes = [
        (90, "注册登录"),
        (340, "完善信息\n与简历"),
        (590, "企业发布\n岗位"),
        (840, "学生检索\n并投递"),
        (1090, "企业筛选\n与面试"),
        (1340, "日志评分\n结果沉淀"),
    ]
    body = ""
    for x, label in nodes:
        body += f'<rect x="{x}" y="300" width="170" height="170" rx="30" fill="#FFFFFF" stroke="#D8E6F5" stroke-width="3"/>'
        for idx, line in enumerate(label.split("\\n")):
            body += f'<text x="{x + 85}" y="{360 + idx * 46}" text-anchor="middle" font-size="30" font-weight="700" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#16324F">{line}</text>'
    for idx in range(len(nodes) - 1):
        x = nodes[idx][0]
        body += arrow(x + 170, 385, x + 250, 385)
    body += card(130, 580, 410, 170, "业务闭环要点", ["前端动作进入统一数据链路", "关键节点形成可追踪过程数据"], accent="#1F6FB2")
    body += card(1060, 580, 410, 170, "论文对应价值", ["从“记录结果”转向“管理过程”", "为学校、学生、企业三方协同提供支撑"], accent="#43A9E5")
    write("04_需求分析_业务流程.svg", body)


def architecture() -> None:
    body = """
<rect x="180" y="140" width="1240" height="120" rx="26" fill="#DCEFFF"/>
<text x="800" y="215" text-anchor="middle" font-size="42" font-weight="700" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#16324F">前端展示层：学生端 / 企业端 / 管理员端</text>
<rect x="210" y="310" width="1180" height="120" rx="26" fill="#B9DAF5"/>
<text x="800" y="385" text-anchor="middle" font-size="42" font-weight="700" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#16324F">接口接入层：Spring MVC + Spring Security + JWT</text>
<rect x="240" y="480" width="1120" height="140" rx="26" fill="#8FC4EC"/>
<text x="800" y="555" text-anchor="middle" font-size="42" font-weight="700" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#16324F">业务服务层：用户 / 岗位 / 投递 / 推荐 / 讨论 / 审计 / 通知</text>
<rect x="270" y="670" width="1060" height="110" rx="26" fill="#63ACDD"/>
<text x="800" y="740" text-anchor="middle" font-size="42" font-weight="700" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#FFFFFF">数据层：MyBatis-Plus + MySQL + 文件存储</text>
""" + arrow(800, 260, 800, 310) + arrow(800, 430, 800, 480) + arrow(800, 620, 800, 670)
    write("05_总体设计_系统架构.svg", body)


def module_map() -> None:
    body = card(70, 120, 440, 640, "学生功能", ["注册登录", "个人信息维护", "简历上传导出", "岗位查看与推荐", "简历投递与进度查看", "实习日志与讨论互动"], accent="#1F6FB2")
    body += card(580, 120, 440, 640, "企业功能", ["企业注册与单位绑定", "岗位发布与下线", "投递筛选与面试安排", "消息沟通与状态处理", "评分反馈与通知触达"], accent="#2F8FD6")
    body += card(1090, 120, 440, 640, "管理功能", ["用户与角色管理", "多角色权限控制", "审计日志追踪", "数据治理与统计", "系统配置与全局维护"], accent="#43A9E5")
    body += pill(560, 800, 480, 60, "核心思路：围绕实习全过程形成统一管理闭环", fill="#FFFFFF")
    write("06_总体设计_功能模块.svg", body)


def security_acl() -> None:
    body = """
<rect x="120" y="220" width="220" height="120" rx="24" fill="#FFFFFF" stroke="#D8E6F5" stroke-width="3"/>
<rect x="430" y="220" width="220" height="120" rx="24" fill="#FFFFFF" stroke="#D8E6F5" stroke-width="3"/>
<rect x="740" y="220" width="220" height="120" rx="24" fill="#FFFFFF" stroke="#D8E6F5" stroke-width="3"/>
<rect x="1050" y="220" width="220" height="120" rx="24" fill="#FFFFFF" stroke="#D8E6F5" stroke-width="3"/>
<rect x="1360" y="220" width="120" height="120" rx="24" fill="#FFFFFF" stroke="#D8E6F5" stroke-width="3"/>
<text x="230" y="290" text-anchor="middle" font-size="30" font-weight="700" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#16324F">身份认证</text>
<text x="540" y="290" text-anchor="middle" font-size="30" font-weight="700" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#16324F">JWT解析</text>
<text x="850" y="290" text-anchor="middle" font-size="30" font-weight="700" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#16324F">ACL校验</text>
<text x="1160" y="290" text-anchor="middle" font-size="30" font-weight="700" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#16324F">归属判断</text>
<text x="1420" y="290" text-anchor="middle" font-size="30" font-weight="700" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#16324F">审计</text>
""" + arrow(340, 280, 430, 280) + arrow(650, 280, 740, 280) + arrow(960, 280, 1050, 280) + arrow(1270, 280, 1360, 280) \
        + card(170, 470, 380, 220, "角色互斥约束", ["学生角色独占", "企业角色独占", "管理员与教师允许并存"], accent="#1F6FB2") \
        + card(610, 470, 380, 220, "访问控制", ["统一收敛到 AccessGuard/Acl", "企业只看本单位，学生只看本人", "减少前后端规则不一致"], accent="#2F8FD6") \
        + card(1050, 470, 380, 220, "可追踪性", ["401/403 JSON 统一返回", "traceId 串联请求上下文", "关键动作写入操作审计"], accent="#43A9E5")
    write("07_安全设计_权限控制.svg", body)


def data_model() -> None:
    boxes = [
        (120, 160, 260, 120, "Person", "账户主体"),
        (480, 160, 280, 120, "PersonRoleAssignment", "角色分配"),
        (900, 160, 240, 120, "AccessControlEntry", "ACL覆盖"),
        (120, 390, 260, 120, "StuInfo", "学生基础信息"),
        (480, 390, 280, 120, "GetJobInfo", "求职画像"),
        (900, 390, 240, 120, "Unit", "实习单位"),
        (1240, 390, 240, 120, "JobPost", "岗位信息"),
        (360, 650, 280, 120, "ResumeDelivery", "投递记录"),
        (760, 650, 300, 120, "Interview / Notification", "过程协同"),
    ]
    body = ""
    for x, y, w, h, title, desc in boxes:
        body += f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="26" fill="#FFFFFF" stroke="#D8E6F5" stroke-width="3"/>'
        body += f'<text x="{x + w / 2:.0f}" y="{y + 52}" text-anchor="middle" font-size="30" font-weight="700" font-family="Consolas, Menlo, monospace" fill="#1F6FB2">{title}</text>'
        body += f'<text x="{x + w / 2:.0f}" y="{y + 92}" text-anchor="middle" font-size="24" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#36516B">{desc}</text>'
    body += arrow(380, 220, 480, 220)
    body += arrow(760, 220, 900, 220)
    body += arrow(250, 280, 250, 390)
    body += arrow(620, 280, 620, 390)
    body += arrow(1020, 280, 1020, 390)
    body += arrow(1140, 450, 1240, 450)
    body += arrow(250, 510, 360, 650)
    body += arrow(620, 510, 500, 650)
    body += arrow(1140, 510, 930, 650)
    body += arrow(1480, 450, 930, 650)
    write("08_数据库设计_核心实体.svg", body)


def job_lifecycle_sync() -> None:
    steps = [
        (120, "发布岗位"),
        (380, "有效期管理"),
        (640, "自动巡检"),
        (900, "状态下线"),
        (1160, "增量同步接口"),
    ]
    body = ""
    for x, label in steps:
        body += f'<rect x="{x}" y="250" width="190" height="140" rx="28" fill="#FFFFFF" stroke="#D8E6F5" stroke-width="3"/>'
        body += f'<text x="{x + 95}" y="330" text-anchor="middle" font-size="32" font-weight="700" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#16324F">{label}</text>'
    for i in range(len(steps) - 1):
        body += arrow(steps[i][0] + 190, 320, steps[i + 1][0], 320)
    body += card(150, 500, 410, 220, "岗位生命周期", ["ValidFrom / ValidUntil 控制有效期", "到期岗位由定时任务自动改为下线状态"], accent="#1F6FB2")
    body += card(595, 500, 410, 220, "同步接口", ["支持按 updatedSince 拉取增量变更", "企业账号只能同步所属单位岗位"], accent="#2F8FD6")
    body += card(1040, 500, 410, 220, "论文对应能力", ["岗位有效期自动巡检", "岗位信息同步接口", "删除动作转为可同步的逻辑下线"], accent="#43A9E5")
    write("09_岗位管理_生命周期与同步.svg", body)


def recommendation_model() -> None:
    body = """
<circle cx="470" cy="360" r="170" fill="#1F6FB2"/>
<circle cx="1130" cy="360" r="170" fill="#43A9E5"/>
<circle cx="800" cy="520" r="190" fill="#2F8FD6" fill-opacity="0.95"/>
<text x="470" y="345" text-anchor="middle" font-size="36" font-weight="700" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#FFF">内容推荐</text>
<text x="470" y="390" text-anchor="middle" font-size="24" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#FFF">简历画像 × 岗位特征</text>
<text x="1130" y="345" text-anchor="middle" font-size="36" font-weight="700" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#FFF">协同过滤</text>
<text x="1130" y="390" text-anchor="middle" font-size="24" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#FFF">行为相似度 × Item-CF</text>
<text x="800" y="505" text-anchor="middle" font-size="40" font-weight="700" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#FFF">混合推荐</text>
<text x="800" y="555" text-anchor="middle" font-size="26" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#FFF">兼顾冷启动、准确率与可解释性</text>
""" + card(170, 640, 340, 150, "离线侧", ["内容相似度、协同得分", "生成推荐快照"], accent="#1F6FB2") \
        + card(630, 640, 340, 150, "在线侧", ["曝光 / 点击 / 投递", "对结果做动态修正"], accent="#2F8FD6") \
        + card(1090, 640, 340, 150, "输出侧", ["返回理由与权重", "支持 CTR / CVR 统计"], accent="#43A9E5")
    write("10_推荐模型_混合推荐.svg", body)


def recommendation_pipeline() -> None:
    stages = [
        ("学生画像", 120, 240, "#1F6FB2"),
        ("岗位特征", 390, 240, "#2F8FD6"),
        ("离线计算", 660, 240, "#43A9E5"),
        ("在线反馈", 930, 240, "#2F8FD6"),
        ("推荐结果", 1200, 240, "#1F6FB2"),
    ]
    body = ""
    for label, x, y, color in stages:
        body += f'<rect x="{x}" y="{y}" width="210" height="120" rx="28" fill="{color}"/>'
        body += f'<text x="{x + 105}" y="{y + 74}" text-anchor="middle" font-size="34" font-weight="700" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#FFF">{label}</text>'
    for i in range(len(stages) - 1):
        body += arrow(stages[i][1] + 210, 300, stages[i + 1][1], 300, color="#6D8FB2")
    body += card(160, 490, 360, 210, "输入数据", ["学生期望岗位、城市、学历", "岗位标题、类型、描述", "历史投递与沟通记录"], accent="#1F6FB2")
    body += card(620, 490, 360, 210, "处理过程", ["离线阶段生成 snapshot", "在线阶段根据行为即时修正"], accent="#2F8FD6")
    body += card(1080, 490, 360, 210, "结果价值", ["推荐列表可解释", "支持重建与效果分析"], accent="#43A9E5")
    write("11_推荐模型_处理流程.svg", body)


def implementation_map() -> None:
    body = """
<rect x="130" y="140" width="1340" height="620" rx="32" fill="#FFFFFF" stroke="#D8E6F5" stroke-width="3"/>
<rect x="180" y="200" width="320" height="160" rx="24" fill="#EAF3FC"/>
<rect x="180" y="420" width="320" height="160" rx="24" fill="#EAF3FC"/>
<rect x="560" y="200" width="480" height="160" rx="24" fill="#D5EAFE"/>
<rect x="560" y="420" width="480" height="160" rx="24" fill="#D5EAFE"/>
<rect x="1100" y="200" width="320" height="160" rx="24" fill="#EAF3FC"/>
<rect x="1100" y="420" width="320" height="160" rx="24" fill="#EAF3FC"/>
<text x="340" y="260" text-anchor="middle" font-size="34" font-weight="700" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#16324F">学生端页面</text>
<text x="340" y="310" text-anchor="middle" font-size="24" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#36516B">register / resume / jobs</text>
<text x="340" y="480" text-anchor="middle" font-size="34" font-weight="700" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#16324F">企业端页面</text>
<text x="340" y="530" text-anchor="middle" font-size="24" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#36516B">units / students / evaluation</text>
<text x="800" y="260" text-anchor="middle" font-size="34" font-weight="700" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#16324F">核心服务</text>
<text x="800" y="310" text-anchor="middle" font-size="24" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#36516B">Auth / Job / Delivery / Interview / Notification</text>
<text x="800" y="480" text-anchor="middle" font-size="34" font-weight="700" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#16324F">治理能力</text>
<text x="800" y="530" text-anchor="middle" font-size="24" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#36516B">ACL / Audit / Role Constraint / Job Lifecycle</text>
<text x="1260" y="260" text-anchor="middle" font-size="34" font-weight="700" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#16324F">数据沉淀</text>
<text x="1260" y="310" text-anchor="middle" font-size="24" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#36516B">MySQL + Files</text>
<text x="1260" y="480" text-anchor="middle" font-size="34" font-weight="700" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#16324F">输出结果</text>
<text x="1260" y="530" text-anchor="middle" font-size="24" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#36516B">推荐 / 审计 / 报表 / 通知</text>
""" + arrow(500, 280, 560, 280) + arrow(500, 500, 560, 500) + arrow(1040, 280, 1100, 280) + arrow(1040, 500, 1100, 500)
    write("12_系统实现_模块落地图.svg", body)


def code_scale() -> None:
    metrics = [
        ("20", "Controller", 150),
        ("33", "Service", 430),
        ("28", "Entity", 710),
        ("22", "Mapper", 990),
        ("10", "页面入口", 1270),
    ]
    body = ""
    for value, label, x in metrics:
        body += f'<rect x="{x}" y="220" width="210" height="240" rx="28" fill="#FFFFFF" stroke="#D8E6F5" stroke-width="3"/>'
        body += f'<text x="{x + 105}" y="330" text-anchor="middle" font-size="76" font-weight="700" font-family="Consolas, Menlo, monospace" fill="#1F6FB2">{value}</text>'
        body += f'<text x="{x + 105}" y="400" text-anchor="middle" font-size="28" font-weight="700" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#16324F">{label}</text>'
    body += card(220, 560, 520, 180, "工程映射", ["论文设计已经在代码中落为可运行模块", "不仅有业务功能，还有安全、审计、推荐等治理能力"], accent="#1F6FB2")
    body += card(860, 560, 520, 180, "项目特征", ["多角色、多模块、多表协同", "适合作为毕业设计“设计 + 实现 + 测试”支撑材料"], accent="#43A9E5")
    write("13_工程实现_代码规模.svg", body)


def test_methods() -> None:
    body = card(120, 160, 360, 540, "测试环境", ["主机：MacBook Pro", "CPU：Apple M1", "内存：16GB", "系统：macOS", "浏览器：Chrome", "数据库：MySQL"], accent="#1F6FB2")
    body += card(620, 160, 360, 540, "测试方法", ["黑盒功能测试", "手工测试 + 自动化测试", "Postman 接口验证", "JMeter 压力测试"], accent="#2F8FD6")
    body += card(1120, 160, 360, 540, "验证重点", ["角色权限边界", "业务流程闭环", "推荐与通知结果", "稳定性与响应时间"], accent="#43A9E5")
    write("14_系统测试_环境与方法.svg", body)


def test_results() -> None:
    body = """
<line x1="140" y1="670" x2="1390" y2="670" stroke="#9EB9D4" stroke-width="6"/>
<line x1="140" y1="240" x2="140" y2="670" stroke="#9EB9D4" stroke-width="6"/>
<text x="88" y="675" text-anchor="middle" font-size="22" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#36516B">0</text>
<text x="88" y="575" text-anchor="middle" font-size="22" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#36516B">500</text>
<text x="88" y="475" text-anchor="middle" font-size="22" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#36516B">1000</text>
<text x="88" y="375" text-anchor="middle" font-size="22" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#36516B">1500</text>
<text x="88" y="275" text-anchor="middle" font-size="22" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#36516B">2000</text>
<text x="88" y="200" text-anchor="middle" font-size="24" font-weight="700" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#1F6FB2">响应时间/ms</text>
"""
    bars = [
        ("登录", 320, 200),
        ("岗位列表", 860, 360),
        ("投递", 620, 520),
        ("推荐", 980, 680),
        ("通知", 760, 840),
        ("面试", 1120, 1000),
        ("审计", 930, 1160),
    ]
    chart_top = 270
    chart_bottom = 670
    chart_height = chart_bottom - chart_top
    max_value = 2000
    bar_width = 88
    for label, value, x in bars:
        height = int(chart_height * value / max_value)
        y = chart_bottom - height
        body += f'<rect x="{x}" y="{y}" width="{bar_width}" height="{height}" rx="14" fill="#2F8FD6"/>'
        body += f'<text x="{x + bar_width / 2:.0f}" y="{y - 16}" text-anchor="middle" font-size="22" font-weight="700" font-family="Consolas, Menlo, monospace" fill="#1F6FB2">{value}</text>'
        body += f'<text x="{x + bar_width / 2:.0f}" y="720" text-anchor="middle" font-size="24" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#36516B">{label}</text>'
    body += pill(220, 120, 280, 64, "平均响应 < 2000ms".replace("<", "&lt;"))
    body += pill(560, 120, 280, 64, "高频场景运行稳定")
    body += pill(900, 120, 280, 64, "未发现明显死锁阻塞")
    body += card(1090, 470, 360, 150, "测试结论", ["系统具备毕业设计答辩所需的完整性", "也具备继续向试运行版本演进的基础"], accent="#43A9E5")
    write("15_系统测试_结果分析.svg", body)


def roadmap() -> None:
    body = """
<path d="M180 520 C360 360, 520 360, 700 520 S1040 680, 1220 520 S1380 360, 1420 520" fill="none" stroke="#9EB9D4" stroke-width="12"/>
<circle cx="280" cy="470" r="34" fill="#1F6FB2"/>
<circle cx="720" cy="520" r="34" fill="#2F8FD6"/>
<circle cx="1160" cy="470" r="34" fill="#43A9E5"/>
<text x="280" y="420" text-anchor="middle" font-size="32" font-weight="700" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#16324F">近期</text>
<text x="280" y="590" text-anchor="middle" font-size="24" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#36516B">上传安全</text>
<text x="280" y="624" text-anchor="middle" font-size="24" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#36516B">数据库物理分页</text>
<text x="720" y="470" text-anchor="middle" font-size="32" font-weight="700" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#16324F">中期</text>
<text x="720" y="590" text-anchor="middle" font-size="24" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#36516B">推荐策略优化</text>
<text x="720" y="624" text-anchor="middle" font-size="24" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#36516B">数据统计看板</text>
<text x="1160" y="420" text-anchor="middle" font-size="32" font-weight="700" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#16324F">长期</text>
<text x="1160" y="590" text-anchor="middle" font-size="24" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#36516B">校内试运行支撑</text>
<text x="1160" y="624" text-anchor="middle" font-size="24" font-family="PingFang SC, Microsoft YaHei, sans-serif" fill="#36516B">流程平台化升级</text>
"""
    write("16_总结展望_路线图.svg", body)


def main() -> None:
    background_pain()
    status_timeline()
    goals_triangle()
    business_flow()
    architecture()
    module_map()
    security_acl()
    data_model()
    job_lifecycle_sync()
    recommendation_model()
    recommendation_pipeline()
    implementation_map()
    code_scale()
    test_methods()
    test_results()
    roadmap()


if __name__ == "__main__":
    main()
