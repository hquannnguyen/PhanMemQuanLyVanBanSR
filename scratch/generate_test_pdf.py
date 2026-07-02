import os
from reportlab.lib.pagesizes import letter
from reportlab.pdfgen import canvas
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont

def generate_pdf():
    # Register DejaVuSans TrueType font to support Vietnamese
    font_path = "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
    if os.path.exists(font_path):
        pdfmetrics.registerFont(TTFont('DejaVuSans', font_path))
        font_name = 'DejaVuSans'
    else:
        font_name = 'Helvetica'
        print("Warning: DejaVuSans font not found, falling back to Helvetica")

    c = canvas.Canvas("test_admin.pdf", pagesize=letter)
    width, height = letter

    lines = [
        "CỘNG HÒA XÃ HỘI CHỦ NGHĨA VIỆT NAM",
        "Độc lập - Tự do - Hạnh phúc",
        "---",
        "Số: 789/QĐ-UBND",
        "Khánh Hòa, ngày 20/06/2026",
        "",
        "QUYẾT ĐỊNH",
        "Về việc ban hành quy chế quản lý lưu trữ tài liệu",
        "",
        "ỦY BAN NHÂN DÂN TỈNH KHÁNH HÒA",
        "Cơ quan ban hành: Ủy ban nhân dân tỉnh Khánh Hòa",
        "Đơn vị soạn thảo: Sở Thông tin và Truyền thông",
        "Ngày ký: 20/06/2026",
        "Có hiệu lực đến ngày: 31/12/2030",
        "",
        "Nội dung quy chế..."
    ]

    y = height - 72
    c.setFont(font_name, 12)
    for line in lines:
        c.drawString(72, y, line)
        y -= 20

    c.showPage()
    c.save()
    print("test_admin.pdf generated successfully.")

if __name__ == '__main__':
    generate_pdf()
