"""Makes the files of this folder, so nobody has to trust them. Needs python-docx, openpyxl, python-pptx, Pillow and
LibreOffice. Run it in an empty folder: python3 make.py"""

import datetime
import io
import subprocess

from docx import Document
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.opc.constants import RELATIONSHIP_TYPE
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt, RGBColor
from openpyxl import Workbook
from openpyxl.styles import Alignment, Font, PatternFill
from PIL import Image
from pptx import Presentation
from pptx.chart.data import CategoryChartData
from pptx.dml.color import RGBColor as SlideColor
from pptx.enum.chart import XL_CHART_TYPE
from pptx.enum.shapes import MSO_SHAPE
from pptx.util import Inches
from pptx.util import Pt as SlidePt


def picture():
    shot = Image.new("RGB", (160, 80), (11, 61, 184))
    shot.paste((255, 184, 28), (20, 20, 60, 60))
    out = io.BytesIO()
    shot.save(out, "PNG")
    return io.BytesIO(out.getvalue())


def link(line, text, address):
    way = line.part.relate_to(address, RELATIONSHIP_TYPE.HYPERLINK, is_external=True)
    tag = OxmlElement("w:hyperlink")
    tag.set(qn("r:id"), way)
    run = line.add_run(text)
    tag.append(run._r)
    line._p.append(tag)


def rtl(line):
    line._p.get_or_add_pPr().append(OxmlElement("w:bidi"))
    for run in line.runs:
        run._r.get_or_add_rPr().append(OxmlElement("w:rtl"))


def word():
    doc = Document()
    doc.add_heading("Trip to the north", 1)
    line = doc.add_paragraph("We leave on ")
    line.add_run("Friday").bold = True
    line.add_run(" and come back on ")
    line.add_run("Sunday").italic = True
    line.add_run(". All of it costs ")
    red = line.add_run("1,240")
    red.font.color.rgb = RGBColor(0xC0, 0x00, 0x00)
    red.font.underline = True
    line.add_run(".")
    doc.add_heading("What to take", 2)
    for text in ("Water", "Hats"):
        doc.add_paragraph(text, style="List Bullet")
    doc.add_paragraph("Against the sun", style="List Bullet 2")
    for text in ("Pack", "Drive"):
        doc.add_paragraph(text, style="List Number")
    table = doc.add_table(rows=3, cols=3)
    table.style = "Table Grid"
    rows = (("Day", "Place", "Price"), ("1", "Rosh Pina", "400"), ("All", "", "840"))
    for row, cells in enumerate(rows):
        for column, text in enumerate(cells):
            table.cell(row, column).text = text
    table.cell(2, 0).merge(table.cell(2, 1)).text = "All"
    middle = doc.add_paragraph("In the middle")
    middle.alignment = WD_ALIGN_PARAGRAPH.CENTER
    doc.add_picture(picture(), width=Cm(6))
    link(doc.add_paragraph("More at "), "the site", "https://example.com/trip")
    rtl(doc.add_paragraph("שלום לכולם, ניפגש ב-10:00"))
    small = doc.add_paragraph("H")
    low = small.add_run("2")
    low.font.subscript = True
    small.add_run("O is small").font.size = Pt(8)
    doc.save("trip.docx")


def excel():
    book = Workbook()
    sheet = book.active
    sheet.title = "Budget"
    sheet.append(["Item", "Date", "Price", "Part", "Paid"])
    for row in (
        ["Hotel", datetime.date(2027, 1, 15), 1234.5, 0.25, True],
        ["Food for all of us on the way", datetime.date(2027, 2, 1), 80, 0.5, False],
        ["שמן", datetime.date(2027, 3, 31), -12.25, 1, True],
    ):
        sheet.append(row)
    for cell in sheet[1]:
        cell.font = Font(bold=True, color="FFFFFF")
        cell.fill = PatternFill("solid", fgColor="0B3DB8")
    for row in range(2, 5):
        sheet.cell(row, 2).number_format = "dd/mm/yyyy"
        sheet.cell(row, 3).number_format = '#,##0.00" ₪"'
        sheet.cell(row, 4).number_format = "0%"
    sheet["A6"] = "A long line over three cells"
    sheet["A6"].alignment = Alignment(horizontal="center")
    sheet.merge_cells("A6:C6")
    sheet["A7"] = "One\nbelow the other"
    sheet["A7"].alignment = Alignment(wrap_text=True)
    sheet.column_dimensions["A"].width = 18
    sheet.column_dimensions["B"].width = 12
    sheet.freeze_panes = "B2"
    many = book.create_sheet("Many")
    for row in range(1, 301):
        many.append([row * column for column in range(1, 31)])
    hebrew = book.create_sheet("עברית")
    hebrew.sheet_view.rightToLeft = True
    hebrew.append(["שם", "מחיר"])
    hebrew.append(["לחם", 7.9])
    book.create_sheet("Hidden").sheet_state = "hidden"
    book.save("budget.xlsx")


def slides():
    show = Presentation()
    show.slide_width, show.slide_height = Inches(13.333), Inches(7.5)
    first = show.slides.add_slide(show.slide_layouts[0])
    first.shapes.title.text = "Trip to the north"
    first.placeholders[1].text = "Three days in spring"
    first.background.fill.solid()
    first.background.fill.fore_color.rgb = SlideColor(0xE8, 0xEE, 0xFC)
    second = show.slides.add_slide(show.slide_layouts[1])
    second.shapes.title.text = "What to take"
    frame = second.placeholders[1].text_frame
    frame.text = "Water"
    for text, level in (("Hats", 0), ("Against the sun", 1), ("שמן לדרך", 0)):
        line = frame.add_paragraph()
        line.text, line.level = text, level
    shape = second.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, Inches(9), Inches(5), Inches(3), Inches(1.2))
    shape.text_frame.text = "Do not forget"
    arrow = second.shapes.add_shape(MSO_SHAPE.RIGHT_ARROW, Inches(6), Inches(5), Inches(2.5), Inches(1.2))
    arrow.fill.solid()
    arrow.fill.fore_color.rgb = SlideColor(0xFF, 0xB8, 0x1C)
    arrow.rotation = 15
    third = show.slides.add_slide(show.slide_layouts[5])
    third.shapes.title.text = "The costs"
    data = CategoryChartData()
    data.categories = ["Hotel", "Food", "Fuel"]
    data.add_series("2026", (400, 220, 180))
    data.add_series("2027", (480, 200, 210))
    third.shapes.add_chart(XL_CHART_TYPE.COLUMN_CLUSTERED, Inches(0.7), Inches(1.8), Inches(6), Inches(5), data)
    table = third.shapes.add_table(3, 2, Inches(7.2), Inches(2), Inches(5), Inches(1.5)).table
    for row, cells in enumerate((("Day", "Price"), ("Friday", "400"), ("Sunday", "440"))):
        for column, text in enumerate(cells):
            table.cell(row, column).text = text
    third.shapes.add_picture(picture(), Inches(8), Inches(4.5), width=Inches(3))
    last = show.slides.add_slide(show.slide_layouts[6])
    box = last.shapes.add_textbox(Inches(1), Inches(1), Inches(6), Inches(1)).text_frame
    run = box.paragraphs[0].add_run()
    run.text = "More on the site"
    run.font.size = SlidePt(32)
    run.hyperlink.address = "https://example.com/trip"
    pie = CategoryChartData()
    pie.categories = ["Hotel", "Food", "Fuel"]
    pie.add_series("Costs", (480, 200, 210))
    last.shapes.add_chart(XL_CHART_TYPE.PIE, Inches(6), Inches(2), Inches(6), Inches(5), pie)
    show.save("show.pptx")


def others():
    """What LibreOffice makes of them."""
    for name, endings in (("trip.docx", "doc odt rtf"), ("budget.xlsx", "xls ods"), ("show.pptx", "ppt odp")):
        for ending in endings.split():
            subprocess.run(["soffice", "--headless", "--convert-to", ending, name], check=True, capture_output=True)


if __name__ == "__main__":
    word()
    excel()
    slides()
    others()
