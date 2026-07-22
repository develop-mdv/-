#!/usr/bin/env python3
"""Generate identifying materials PDF for Rospatent software registration."""

from __future__ import annotations

import re
from datetime import date
from pathlib import Path
from textwrap import wrap

from reportlab.lib import colors
from reportlab.lib.enums import TA_CENTER, TA_JUSTIFY, TA_LEFT
from reportlab.lib.pagesizes import A4
from reportlab.lib.styles import ParagraphStyle, getSampleStyleSheet
from reportlab.lib.units import mm
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont
from reportlab.platypus import (
    PageBreak,
    Paragraph,
    Preformatted,
    SimpleDocTemplate,
    Spacer,
)

ROOT = Path(__file__).resolve().parents[1]
OUTPUT = Path(__file__).resolve().parent / "ЯйцеТаймер_идентифицирующие_материалы.pdf"

PROGRAM_NAME = "ЯйцеТаймер"
VERSION = "1.2"
LANGUAGE = "Kotlin"
AUTHOR = "Майборода Дмитрий Владимирович, Борисова Екатерина Дмитриевна"
YEAR = "2026"
OS_INFO = "Android 8.0 (API 26) и выше"
VOLUME = "6 Мб"

REFERAT = """Программа предназначена для расчёта времени варки куриных яиц и управления кухонным таймером на мобильных устройствах под управлением ОС Android. Пользователь выбирает степень готовности, категорию размера и температуру яйца, после чего программа определяет время варки.

Программа может использоваться в бытовых условиях при приготовлении яиц, а также в учебных и демонстрационных целях как пример мобильного приложения с фоновым сервисом.

Функциональные возможности программы: расчёт времени варки; запуск, пауза, сброс и корректировка таймера; фоновая работа с уведомлениями; звуковые и вибрационные сигналы; история сессий; настройка темы и звука; выбор пресетов степени варки и категорий яиц."""

SOURCE_FILES = [
    "app/src/main/AndroidManifest.xml",
    "app/src/main/java/ru/eggtimer/app/EggTimerApp.kt",
    "app/src/main/java/ru/eggtimer/app/MainActivity.kt",
    "app/src/main/java/ru/eggtimer/app/di/AppModule.kt",
    "app/src/main/java/ru/eggtimer/app/domain/models/BoilPreset.kt",
    "app/src/main/java/ru/eggtimer/app/domain/models/EggSize.kt",
    "app/src/main/java/ru/eggtimer/app/domain/models/EggTemperature.kt",
    "app/src/main/java/ru/eggtimer/app/domain/models/HistoryItem.kt",
    "app/src/main/java/ru/eggtimer/app/domain/models/TimerState.kt",
    "app/src/main/java/ru/eggtimer/app/domain/repositories/SettingsRepository.kt",
    "app/src/main/java/ru/eggtimer/app/domain/repositories/TimerManager.kt",
    "app/src/main/java/ru/eggtimer/app/domain/usecases/CalculateBoilTimeUseCase.kt",
    "app/src/main/java/ru/eggtimer/app/data/repositories/SettingsRepositoryImpl.kt",
    "app/src/main/java/ru/eggtimer/app/data/repositories/TimerManagerImpl.kt",
    "app/src/main/java/ru/eggtimer/app/presentation/MainViewModel.kt",
    "app/src/main/java/ru/eggtimer/app/presentation/screens/MainScreen.kt",
    "app/src/main/java/ru/eggtimer/app/presentation/screens/HistoryScreen.kt",
    "app/src/main/java/ru/eggtimer/app/services/TimerService.kt",
    "app/src/main/java/ru/eggtimer/app/services/NotificationHelper.kt",
    "app/src/main/java/ru/eggtimer/app/ui/theme/Color.kt",
    "app/src/main/java/ru/eggtimer/app/ui/theme/Theme.kt",
    "app/src/main/java/ru/eggtimer/app/ui/theme/Type.kt",
    "app/src/main/res/values/strings.xml",
    "app/build.gradle.kts",
    "app/proguard-rules.pro",
]

FONT_REGULAR = Path(r"C:\Windows\Fonts\arial.ttf")
FONT_BOLD = Path(r"C:\Windows\Fonts\arialbd.ttf")
FONT_MONO = Path(r"C:\Windows\Fonts\consola.ttf")


def register_fonts() -> None:
    pdfmetrics.registerFont(TTFont("Arial", str(FONT_REGULAR)))
    pdfmetrics.registerFont(TTFont("Arial-Bold", str(FONT_BOLD)))
    pdfmetrics.registerFont(TTFont("Consolas", str(FONT_MONO)))


def sanitize_secrets(text: str, rel_path: str) -> str:
    if rel_path.endswith("build.gradle.kts"):
        text = re.sub(r'storePassword\s*=\s*"[^"]*"', 'storePassword = "***"', text)
        text = re.sub(r'keyPassword\s*=\s*"[^"]*"', 'keyPassword = "***"', text)
    return text


def escape_xml(text: str) -> str:
    return (
        text.replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
    )


def build_styles() -> dict[str, ParagraphStyle]:
    base = getSampleStyleSheet()
    return {
        "title": ParagraphStyle(
            "title",
            parent=base["Title"],
            fontName="Arial-Bold",
            fontSize=16,
            leading=20,
            alignment=TA_CENTER,
            spaceAfter=8,
        ),
        "subtitle": ParagraphStyle(
            "subtitle",
            parent=base["Normal"],
            fontName="Arial",
            fontSize=12,
            leading=16,
            alignment=TA_CENTER,
            spaceAfter=12,
        ),
        "program_name": ParagraphStyle(
            "program_name",
            parent=base["Title"],
            fontName="Arial-Bold",
            fontSize=20,
            leading=24,
            alignment=TA_CENTER,
            spaceAfter=16,
        ),
        "field_label": ParagraphStyle(
            "field_label",
            parent=base["Normal"],
            fontName="Arial-Bold",
            fontSize=12,
            leading=16,
            alignment=TA_LEFT,
        ),
        "field_value": ParagraphStyle(
            "field_value",
            parent=base["Normal"],
            fontName="Arial",
            fontSize=12,
            leading=16,
            alignment=TA_LEFT,
        ),
        "note": ParagraphStyle(
            "note",
            parent=base["Normal"],
            fontName="Arial",
            fontSize=11,
            leading=15,
            alignment=TA_CENTER,
            spaceBefore=12,
        ),
        "section": ParagraphStyle(
            "section",
            parent=base["Heading1"],
            fontName="Arial-Bold",
            fontSize=14,
            leading=18,
            spaceAfter=10,
        ),
        "body": ParagraphStyle(
            "body",
            parent=base["Normal"],
            fontName="Arial",
            fontSize=11,
            leading=16,
            alignment=TA_JUSTIFY,
            spaceAfter=8,
        ),
        "file_header": ParagraphStyle(
            "file_header",
            parent=base["Normal"],
            fontName="Arial-Bold",
            fontSize=10,
            leading=14,
            backColor=colors.HexColor("#F0F0F0"),
            borderPadding=6,
            spaceBefore=8,
            spaceAfter=4,
        ),
        "code": ParagraphStyle(
            "code",
            parent=base["Code"],
            fontName="Consolas",
            fontSize=6.5,
            leading=8,
            alignment=TA_LEFT,
        ),
    }


def add_page_number(canvas, doc) -> None:
    canvas.saveState()
    canvas.setFont("Arial", 9)
    canvas.setFillColor(colors.grey)
    canvas.drawCentredString(A4[0] / 2, 12 * mm, f"Страница {canvas.getPageNumber()}")
    canvas.restoreState()


def wrap_code_for_pdf(text: str, width: int = 110) -> str:
    lines: list[str] = []
    for raw_line in text.splitlines():
        line = raw_line.replace("\t", "    ")
        if len(line) <= width:
            lines.append(line)
        else:
            lines.extend(wrap(line, width=width, replace_whitespace=False, drop_whitespace=False))
    return "\n".join(lines)


def build_title_page(styles: dict[str, ParagraphStyle]) -> list:
    story: list = []
    story.append(Spacer(1, 35 * mm))
    story.append(Paragraph("ИДЕНТИФИЦИРУЮЩИЕ МАТЕРИАЛЫ", styles["title"]))
    story.append(Paragraph("программы для ЭВМ", styles["subtitle"]))
    story.append(Spacer(1, 12 * mm))
    story.append(Paragraph(PROGRAM_NAME, styles["program_name"]))
    story.append(Spacer(1, 8 * mm))

    fields = [
        ("Версия:", VERSION),
        ("Язык программирования:", LANGUAGE),
        ("Операционная система:", OS_INFO),
        ("Объём:", VOLUME),
        ("Авторы:", AUTHOR),
        ("Год создания:", YEAR),
        ("Дата формирования материалов:", date.today().strftime("%d.%m.%Y")),
    ]

    for label, value in fields:
        story.append(
            Paragraph(
                f"<b>{escape_xml(label)}</b>&nbsp;&nbsp;{escape_xml(value)}",
                styles["field_value"],
            )
        )

    story.append(Spacer(1, 12 * mm))
    story.append(
        Paragraph(
            "Настоящий документ содержит титульный лист, реферат и исходный текст "
            "программы для ЭВМ «ЯйцеТаймер», предназначенный для государственной "
            "регистрации в Роспатенте.",
            styles["note"],
        )
    )
    story.append(PageBreak())
    return story


def build_referat(styles: dict[str, ParagraphStyle]) -> list:
    story = [Paragraph("РЕФЕРАТ", styles["section"])]
    for paragraph in REFERAT.split("\n\n"):
        story.append(Paragraph(escape_xml(paragraph), styles["body"]))
    story.append(PageBreak())
    return story


def build_code_listing(styles: dict[str, ParagraphStyle]) -> list:
    story = [
        Paragraph("ИСХОДНЫЙ КОД ПРОГРАММЫ", styles["section"]),
        Paragraph(
            "Ниже приведён полный исходный текст основных модулей программы "
            "(исполняемый код приложения, без тестовых файлов).",
            styles["body"],
        ),
    ]

    for rel_path in SOURCE_FILES:
        file_path = ROOT / rel_path
        if not file_path.exists():
            continue

        content = sanitize_secrets(file_path.read_text(encoding="utf-8"), rel_path)
        wrapped = wrap_code_for_pdf(content)

        story.append(Paragraph(f"Файл: {escape_xml(rel_path)}", styles["file_header"]))
        story.append(Preformatted(wrapped, styles["code"]))
        story.append(Spacer(1, 4))

    return story


def main() -> None:
    for font in (FONT_REGULAR, FONT_BOLD, FONT_MONO):
        if not font.exists():
            raise FileNotFoundError(f"Required font not found: {font}")

    register_fonts()
    styles = build_styles()

    doc = SimpleDocTemplate(
        str(OUTPUT),
        pagesize=A4,
        leftMargin=15 * mm,
        rightMargin=15 * mm,
        topMargin=15 * mm,
        bottomMargin=18 * mm,
        title=f"Идентифицирующие материалы — {PROGRAM_NAME}",
        author=AUTHOR,
    )

    story: list = []
    story.extend(build_title_page(styles))
    story.extend(build_referat(styles))
    story.extend(build_code_listing(styles))

    doc.build(story, onFirstPage=add_page_number, onLaterPages=add_page_number)

    print(f"Created: {OUTPUT}")
    print(f"Size: {OUTPUT.stat().st_size / 1024:.1f} KB")


if __name__ == "__main__":
    main()
