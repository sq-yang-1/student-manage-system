from pathlib import Path
import sys

sys.path.insert(0, "/tmp/pptxenv/lib/python3.8/site-packages")

from PIL import Image
from pptx import Presentation
from pptx.dml.color import RGBColor
from pptx.enum.shapes import MSO_AUTO_SHAPE_TYPE
from pptx.enum.text import MSO_VERTICAL_ANCHOR, PP_ALIGN
from pptx.util import Inches, Pt


ROOT = Path("/Users/yangsq/IdeaProjects/student-manage-system")
IMG_DIR = ROOT / "docs/assets/ppt_graphics_png"
OUT = ROOT / "output/pptx/defense_ppt_mixed_editable.pptx"

SLIDE_W = Inches(13.333)
SLIDE_H = Inches(7.5)

BLUE = RGBColor(22, 95, 160)
BLUE_DARK = RGBColor(22, 50, 79)
BLUE_SOFT = RGBColor(232, 242, 251)
TEXT = RGBColor(54, 81, 107)
BORDER = RGBColor(210, 225, 240)
BG = RGBColor(246, 250, 255)
WHITE = RGBColor(255, 255, 255)


CONTENT_SLIDES = [
    {
        "title": "研究背景与课题意义",
        "image": "01_研究背景_痛点.svg.png",
        "layout": "right",
        "bullets": [
            "学校、学生、企业三方都存在信息分散和协同低效的问题。",
            "传统实习管理更偏“结果登记”，缺少过程追踪和统一平台。",
            "本课题的核心价值是把信息管理升级为全过程精准管理。",
        ],
    },
    {
        "title": "国内外研究现状与本文切入点",
        "image": "02_研究现状_时间轴.svg.png",
        "layout": "right",
        "bullets": [
            "国外研究起步较早，更重视过程协同与平台化管理。",
            "国内研究发展较快，但不少系统仍停留在功能拼接阶段。",
            "本文重点补强流程闭环、角色治理和岗位推荐三项能力。",
        ],
    },
    {
        "title": "研究内容、方法与创新点",
        "image": "03_研究目标_三角图.svg.png",
        "layout": "right",
        "bullets": [
            "研究方法包括文献调研、需求分析、系统设计、编码实现和系统测试。",
            "设计目标是把流程闭环、精准匹配和安全可控统一到一个系统中。",
            "创新点主要体现在混合推荐、岗位生命周期管理和角色互斥控制。",
        ],
    },
    {
        "title": "需求分析与业务流程",
        "image": "04_需求分析_业务流程.svg.png",
        "layout": "bottom",
        "bullets": [
            "业务链路覆盖注册、简历、岗位、投递、面试、日志和评分等关键节点。",
            "系统重点不只在于功能罗列，而在于过程数据的持续沉淀。",
            "这一页体现论文第 3 章中对实习全过程的业务抽象。",
        ],
    },
    {
        "title": "总体架构设计",
        "image": "05_总体设计_系统架构.svg.png",
        "layout": "bottom",
        "bullets": [
            "系统采用 B/S 架构，前端负责展示交互，后端负责统一业务支撑。",
            "Spring Security + JWT 负责身份与权限，MyBatis-Plus + MySQL 负责数据访问。",
            "分层设计的目的在于保证系统可维护、可扩展、便于后续迭代。",
        ],
    },
    {
        "title": "功能模块划分",
        "image": "06_总体设计_功能模块.svg.png",
        "layout": "right",
        "bullets": [
            "学生端围绕信息维护、简历投递、岗位推荐和过程查看展开。",
            "企业端围绕岗位发布、筛选处理、面试安排和评分反馈展开。",
            "管理端承担用户治理、权限控制、数据统计和全局维护。",
        ],
    },
    {
        "title": "安全设计与多角色控制",
        "image": "07_安全设计_权限控制.svg.png",
        "layout": "bottom",
        "bullets": [
            "访问控制链路由认证、角色解析、ACL 校验、归属判断和审计记录组成。",
            "新增角色互斥规则，避免学生和企业等不合理角色组合同时存在。",
            "这样可以把“多角色协同”真正落到后端约束，而不是只停留在前端限制。",
        ],
    },
    {
        "title": "数据库设计与核心实体",
        "image": "08_数据库设计_核心实体.svg.png",
        "layout": "bottom",
        "bullets": [
            "数据模型围绕用户、角色、画像、单位、岗位、投递、面试和通知展开。",
            "主外键关系保证了实习全过程的数据流转和一致性。",
            "这一设计为推荐计算、过程追踪和统计分析提供了稳定数据底座。",
        ],
    },
    {
        "title": "岗位生命周期与同步机制",
        "image": "09_岗位管理_生命周期与同步.svg.png",
        "layout": "right",
        "bullets": [
            "岗位表引入有效期字段，实现发布、有效、下线的完整生命周期管理。",
            "新增定时巡检任务，到期岗位会自动下线，避免无效岗位长期挂载。",
            "同步接口支持按更新时间增量拉取，呼应论文 4.5 的岗位同步能力。",
        ],
    },
    {
        "title": "推荐模型设计",
        "image": "10_推荐模型_混合推荐.svg.png",
        "layout": "right",
        "bullets": [
            "推荐模型融合内容匹配与协同过滤，兼顾冷启动和兴趣相似度。",
            "离线阶段生成推荐快照，在线阶段结合曝光、点击、投递行为修正结果。",
            "最终输出不仅有岗位列表，还给出推荐理由和权重，提升可解释性。",
        ],
    },
    {
        "title": "推荐流程设计",
        "image": "11_推荐模型_处理流程.svg.png",
        "layout": "bottom",
        "bullets": [
            "输入数据包括学生画像、岗位特征以及用户行为数据。",
            "流程分为数据预处理、离线计算、在线反馈修正和结果输出四个阶段。",
            "这样既体现了论文中的算法设计，也对应了项目中的接口实现。",
        ],
    },
    {
        "title": "系统实现与模块落地",
        "image": "12_系统实现_模块落地图.svg.png",
        "layout": "right",
        "bullets": [
            "论文中的用户、岗位、投递、通知、安全治理等模块都已落为可运行代码。",
            "系统实现不是单独页面集合，而是前端、后端和数据模型的整体协同。",
            "因此答辩时可以同时从论文设计和工程落地两个角度说明项目价值。",
        ],
    },
    {
        "title": "项目规模与工程映射",
        "image": "13_工程实现_代码规模.svg.png",
        "layout": "right",
        "bullets": [
            "当前项目包含 20 个 Controller、33 个 Service、28 个 Entity、22 个 Mapper。",
            "另有 10 个页面入口和 18 个前端 JS 文件，形成完整的前后端结构。",
            "这些工程数据可以直接支撑“系统实现”部分的答辩表达。",
        ],
    },
    {
        "title": "测试环境与测试方法",
        "image": "14_系统测试_环境与方法.svg.png",
        "layout": "right",
        "bullets": [
            "测试环境基于 macOS、Chrome 和 MySQL 进行搭建。",
            "测试方法覆盖黑盒测试、接口测试、压力测试和自动化回归。",
            "验证重点集中在权限边界、业务流程、推荐输出和系统稳定性。",
        ],
    },
    {
        "title": "测试结果分析（柱状图）",
        "image": "15_系统测试_结果分析.svg.png",
        "layout": "right",
        "bullets": [
            "柱状图展示了登录、岗位、投递、推荐、通知、面试和审计场景的平均响应时间。",
            "当前最高值为面试场景 1120ms，整体仍控制在 2000ms 以内。",
            "这说明系统已经具备毕业设计要求的完整性，并具备继续演进的基础。",
        ],
    },
    {
        "title": "总结与展望",
        "image": "16_总结展望_路线图.svg.png",
        "layout": "right",
        "bullets": [
            "本项目完成了从需求分析、系统设计到实现测试的完整闭环。",
            "论文价值体现在把流程管理、推荐模型和权限控制统一到一个系统中。",
            "后续可继续加强上传安全、物理分页、推荐策略和数据看板能力。",
        ],
    },
]


def set_bg(slide):
    fill = slide.background.fill
    fill.solid()
    fill.fore_color.rgb = BG


def header(slide, title, page_no=None):
    band = slide.shapes.add_shape(MSO_AUTO_SHAPE_TYPE.RECTANGLE, Inches(0), Inches(0), SLIDE_W, Inches(0.62))
    band.fill.solid()
    band.fill.fore_color.rgb = BLUE
    band.line.fill.background()

    box = slide.shapes.add_textbox(Inches(0.45), Inches(0.08), Inches(11.2), Inches(0.34))
    tf = box.text_frame
    p = tf.paragraphs[0]
    r = p.add_run()
    r.text = title
    r.font.size = Pt(25)
    r.font.bold = True
    r.font.color.rgb = WHITE

    if page_no is not None:
        num = slide.shapes.add_textbox(Inches(12.2), Inches(0.1), Inches(0.5), Inches(0.28))
        p2 = num.text_frame.paragraphs[0]
        p2.alignment = PP_ALIGN.RIGHT
        r2 = p2.add_run()
        r2.text = str(page_no)
        r2.font.size = Pt(18)
        r2.font.bold = True
        r2.font.color.rgb = WHITE


def rounded_card(slide, left, top, width, height):
    shape = slide.shapes.add_shape(MSO_AUTO_SHAPE_TYPE.ROUNDED_RECTANGLE, left, top, width, height)
    shape.fill.solid()
    shape.fill.fore_color.rgb = WHITE
    shape.line.color.rgb = BORDER
    return shape


def fit_image(slide, img_path, left, top, max_width, max_height):
    with Image.open(img_path) as image:
        width_px, height_px = image.size

    scale = min(max_width / width_px, max_height / height_px)
    width = int(width_px * scale)
    height = int(height_px * scale)
    x = int(left + (max_width - width) / 2)
    y = int(top + (max_height - height) / 2)
    slide.shapes.add_picture(str(img_path), x, y, width=width, height=height)


def add_bullets(box, bullets, title="讲述要点"):
    tf = box.text_frame
    tf.clear()
    tf.word_wrap = True
    tf.vertical_anchor = MSO_VERTICAL_ANCHOR.TOP

    p0 = tf.paragraphs[0]
    r0 = p0.add_run()
    r0.text = title
    r0.font.size = Pt(21)
    r0.font.bold = True
    r0.font.color.rgb = BLUE_DARK
    p0.space_after = Pt(8)

    for bullet in bullets:
        p = tf.add_paragraph()
        p.text = bullet
        p.level = 0
        p.font.size = Pt(17)
        p.font.color.rgb = TEXT
        p.space_after = Pt(8)


def cover(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    set_bg(slide)

    block = rounded_card(slide, Inches(0.9), Inches(1.0), Inches(11.5), Inches(4.8))
    block.fill.fore_color.rgb = WHITE

    accent = slide.shapes.add_shape(MSO_AUTO_SHAPE_TYPE.RECTANGLE, Inches(1.15), Inches(1.35), Inches(0.12), Inches(1.05))
    accent.fill.solid()
    accent.fill.fore_color.rgb = BLUE
    accent.line.fill.background()

    title = slide.shapes.add_textbox(Inches(1.45), Inches(1.22), Inches(9.6), Inches(1.05))
    p = title.text_frame.paragraphs[0]
    r = p.add_run()
    r.text = "学生实习精准信息管理系统设计与实现"
    r.font.size = Pt(29)
    r.font.bold = True
    r.font.color.rgb = BLUE_DARK

    sub = slide.shapes.add_textbox(Inches(1.45), Inches(2.38), Inches(8.5), Inches(0.6))
    p2 = sub.text_frame.paragraphs[0]
    r2 = p2.add_run()
    r2.text = "以论文研究为主线，以项目实现为支撑"
    r2.font.size = Pt(19)
    r2.font.color.rgb = TEXT

    meta = slide.shapes.add_textbox(Inches(1.45), Inches(3.2), Inches(5.2), Inches(1.8))
    tf = meta.text_frame
    tf.clear()
    lines = ["答辩人：杨仕琦", "专业：计算机科学与技术", "指导教师：牛蕊", "学校：哈尔滨工程大学"]
    for idx, line in enumerate(lines):
        p = tf.paragraphs[0] if idx == 0 else tf.add_paragraph()
        p.text = line
        p.font.size = Pt(17)
        p.font.color.rgb = TEXT
        p.space_after = Pt(6)

    badge = slide.shapes.add_shape(MSO_AUTO_SHAPE_TYPE.ROUNDED_RECTANGLE, Inches(8.9), Inches(3.25), Inches(2.6), Inches(1.2))
    badge.fill.solid()
    badge.fill.fore_color.rgb = BLUE_SOFT
    badge.line.fill.background()
    badge_text = slide.shapes.add_textbox(Inches(9.15), Inches(3.55), Inches(2.1), Inches(0.6))
    p3 = badge_text.text_frame.paragraphs[0]
    p3.alignment = PP_ALIGN.CENTER
    r3 = p3.add_run()
    r3.text = "图文结合版"
    r3.font.size = Pt(20)
    r3.font.bold = True
    r3.font.color.rgb = BLUE


def agenda(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    set_bg(slide)
    header(slide, "目录", 2)

    items = [
        "1. 研究背景与意义",
        "2. 研究现状与目标",
        "3. 系统分析与总体设计",
        "4. 关键模块与推荐模型",
        "5. 测试结果与结论",
    ]
    for idx, item in enumerate(items):
        y = 1.15 + idx * 0.95
        card = rounded_card(slide, Inches(1.0), Inches(y), Inches(11.2), Inches(0.62))
        card.fill.fore_color.rgb = WHITE
        marker = slide.shapes.add_shape(MSO_AUTO_SHAPE_TYPE.ROUNDED_RECTANGLE, Inches(1.22), Inches(y + 0.11), Inches(0.34), Inches(0.34))
        marker.fill.solid()
        marker.fill.fore_color.rgb = BLUE
        marker.line.fill.background()
        text = slide.shapes.add_textbox(Inches(1.75), Inches(y + 0.12), Inches(9.8), Inches(0.3))
        p = text.text_frame.paragraphs[0]
        r = p.add_run()
        r.text = item
        r.font.size = Pt(21)
        r.font.bold = True
        r.font.color.rgb = BLUE_DARK


def right_layout(prs, page_no, title, image_name, bullets):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    set_bg(slide)
    header(slide, title, page_no)

    rounded_card(slide, Inches(0.45), Inches(0.9), Inches(7.3), Inches(5.95))
    fit_image(slide, IMG_DIR / image_name, Inches(0.65), Inches(1.05), Inches(6.9), Inches(5.55))

    rounded_card(slide, Inches(7.95), Inches(0.9), Inches(4.9), Inches(5.95))
    box = slide.shapes.add_textbox(Inches(8.2), Inches(1.1), Inches(4.4), Inches(5.45))
    add_bullets(box, bullets)


def bottom_layout(prs, page_no, title, image_name, bullets):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    set_bg(slide)
    header(slide, title, page_no)

    rounded_card(slide, Inches(0.45), Inches(0.9), Inches(12.4), Inches(3.9))
    fit_image(slide, IMG_DIR / image_name, Inches(0.65), Inches(1.05), Inches(12.0), Inches(3.55))

    rounded_card(slide, Inches(0.95), Inches(5.0), Inches(11.4), Inches(1.45))
    box = slide.shapes.add_textbox(Inches(1.2), Inches(5.18), Inches(10.9), Inches(1.05))
    add_bullets(box, bullets, title="本页说明")


def main():
    prs = Presentation()
    prs.slide_width = SLIDE_W
    prs.slide_height = SLIDE_H

    cover(prs)
    agenda(prs)

    page_no = 3
    for item in CONTENT_SLIDES:
        if item["layout"] == "bottom":
            bottom_layout(prs, page_no, item["title"], item["image"], item["bullets"])
        else:
            right_layout(prs, page_no, item["title"], item["image"], item["bullets"])
        page_no += 1

    OUT.parent.mkdir(parents=True, exist_ok=True)
    prs.save(str(OUT))
    print(OUT)


if __name__ == "__main__":
    main()
