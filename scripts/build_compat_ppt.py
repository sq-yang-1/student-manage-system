from pathlib import Path
import sys

sys.path.insert(0, "/tmp/pptxenv/lib/python3.8/site-packages")

from pptx import Presentation
from pptx.dml.color import RGBColor
from pptx.enum.shapes import MSO_AUTO_SHAPE_TYPE
from pptx.enum.text import PP_ALIGN
from pptx.util import Inches, Pt
from PIL import Image


ROOT = Path("/Users/yangsq/IdeaProjects/student-manage-system")
IMG_DIR = ROOT / "docs/assets/ppt_graphics_png"
OUT = ROOT / "output/pptx/defense_ppt_visual_compat.pptx"
SLIDE_WIDTH = Inches(13.333)
SLIDE_HEIGHT = Inches(7.5)


SLIDES = [
    ("研究背景与课题意义", "01_研究背景_痛点.svg.png"),
    ("国内外研究现状与本文切入点", "02_研究现状_时间轴.svg.png"),
    ("研究内容、方法与创新点", "03_研究目标_三角图.svg.png"),
    ("需求分析与业务流程", "04_需求分析_业务流程.svg.png"),
    ("总体架构设计", "05_总体设计_系统架构.svg.png"),
    ("功能模块划分", "06_总体设计_功能模块.svg.png"),
    ("安全设计与多角色控制", "07_安全设计_权限控制.svg.png"),
    ("数据库设计与核心实体", "08_数据库设计_核心实体.svg.png"),
    ("岗位生命周期与同步机制", "09_岗位管理_生命周期与同步.svg.png"),
    ("推荐模型设计", "10_推荐模型_混合推荐.svg.png"),
    ("推荐流程设计", "11_推荐模型_处理流程.svg.png"),
    ("系统实现与模块落地", "12_系统实现_模块落地图.svg.png"),
    ("项目规模与工程映射", "13_工程实现_代码规模.svg.png"),
    ("测试环境与测试方法", "14_系统测试_环境与方法.svg.png"),
    ("测试结果分析", "15_系统测试_结果分析.svg.png"),
    ("总结与展望", "16_总结展望_路线图.svg.png"),
]


def add_bg(slide):
    fill = slide.background.fill
    fill.solid()
    fill.fore_color.rgb = RGBColor(246, 250, 255)


def add_title(slide, title, page_no=None):
    bar = slide.shapes.add_shape(MSO_AUTO_SHAPE_TYPE.RECTANGLE, Inches(0), Inches(0), Inches(13.333), Inches(0.6))
    bar.fill.solid()
    bar.fill.fore_color.rgb = RGBColor(22, 95, 160)
    bar.line.fill.background()

    tx = slide.shapes.add_textbox(Inches(0.5), Inches(0.08), Inches(10.5), Inches(0.35))
    p = tx.text_frame.paragraphs[0]
    r = p.add_run()
    r.text = title
    r.font.size = Pt(26)
    r.font.bold = True
    r.font.color.rgb = RGBColor(255, 255, 255)

    if page_no is not None:
        page = slide.shapes.add_textbox(Inches(12.2), Inches(0.08), Inches(0.6), Inches(0.35))
        p2 = page.text_frame.paragraphs[0]
        p2.alignment = PP_ALIGN.RIGHT
        r2 = p2.add_run()
        r2.text = str(page_no)
        r2.font.size = Pt(18)
        r2.font.bold = True
        r2.font.color.rgb = RGBColor(255, 255, 255)


def add_cover(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    add_bg(slide)

    block = slide.shapes.add_shape(MSO_AUTO_SHAPE_TYPE.ROUNDED_RECTANGLE, Inches(0.7), Inches(1.0), Inches(11.9), Inches(5.0))
    block.fill.solid()
    block.fill.fore_color.rgb = RGBColor(255, 255, 255)
    block.line.color.rgb = RGBColor(205, 223, 240)

    accent = slide.shapes.add_shape(MSO_AUTO_SHAPE_TYPE.RECTANGLE, Inches(0.9), Inches(1.4), Inches(0.14), Inches(1.0))
    accent.fill.solid()
    accent.fill.fore_color.rgb = RGBColor(22, 95, 160)
    accent.line.fill.background()

    title = slide.shapes.add_textbox(Inches(1.2), Inches(1.25), Inches(10.5), Inches(1.2))
    p = title.text_frame.paragraphs[0]
    r = p.add_run()
    r.text = "学生实习精准信息管理系统设计与实现"
    r.font.size = Pt(30)
    r.font.bold = True
    r.font.color.rgb = RGBColor(22, 50, 79)

    subtitle = slide.shapes.add_textbox(Inches(1.2), Inches(2.45), Inches(8.5), Inches(0.8))
    p2 = subtitle.text_frame.paragraphs[0]
    r2 = p2.add_run()
    r2.text = "以论文研究为主线，以项目实现为支撑"
    r2.font.size = Pt(20)
    r2.font.color.rgb = RGBColor(54, 81, 107)

    meta = [
        "答辩人：杨仕琦",
        "专业：计算机科学与技术",
        "指导教师：牛蕊",
        "学校：哈尔滨工程大学",
    ]
    box = slide.shapes.add_textbox(Inches(1.2), Inches(3.4), Inches(5.0), Inches(1.9))
    tf = box.text_frame
    tf.clear()
    for idx, line in enumerate(meta):
        p = tf.paragraphs[0] if idx == 0 else tf.add_paragraph()
        p.text = line
        p.font.size = Pt(18)
        p.font.color.rgb = RGBColor(54, 81, 107)


def add_agenda(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    add_bg(slide)
    add_title(slide, "目录", 2)

    sections = [
        "1. 研究背景与意义",
        "2. 研究现状与目标",
        "3. 系统分析与总体设计",
        "4. 关键模块与推荐模型",
        "5. 测试结果与结论",
    ]
    for idx, sec in enumerate(sections):
        y = 1.2 + idx * 1.0
        pill = slide.shapes.add_shape(MSO_AUTO_SHAPE_TYPE.ROUNDED_RECTANGLE, Inches(1.2), Inches(y), Inches(10.6), Inches(0.65))
        pill.fill.solid()
        pill.fill.fore_color.rgb = RGBColor(255, 255, 255)
        pill.line.color.rgb = RGBColor(205, 223, 240)
        tx = slide.shapes.add_textbox(Inches(1.6), Inches(y + 0.12), Inches(9.0), Inches(0.3))
        p = tx.text_frame.paragraphs[0]
        r = p.add_run()
        r.text = sec
        r.font.size = Pt(22)
        r.font.bold = True
        r.font.color.rgb = RGBColor(22, 50, 79)


def add_image_slide(prs, page_no, title, image_name):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    add_bg(slide)
    add_title(slide, title, page_no)

    img_path = IMG_DIR / image_name
    place_image(slide, img_path)


def place_image(slide, img_path):
    left_margin = Inches(0.6)
    top = Inches(0.9)
    max_width = Inches(12.1)
    max_height = Inches(6.0)

    with Image.open(img_path) as image:
        width_px, height_px = image.size

    width_scale = max_width / width_px
    height_scale = max_height / height_px
    scale = min(width_scale, height_scale)

    width = int(width_px * scale)
    height = int(height_px * scale)
    left = int((SLIDE_WIDTH - width) / 2)
    adjusted_top = int(top + (max_height - height) / 2)
    slide.shapes.add_picture(str(img_path), left, adjusted_top, width=width, height=height)


def main():
    prs = Presentation()
    prs.slide_width = SLIDE_WIDTH
    prs.slide_height = SLIDE_HEIGHT
    add_cover(prs)
    add_agenda(prs)
    page_no = 3
    for title, image_name in SLIDES:
        add_image_slide(prs, page_no, title, image_name)
        page_no += 1
    OUT.parent.mkdir(parents=True, exist_ok=True)
    prs.save(str(OUT))
    print(OUT)


if __name__ == "__main__":
    main()
