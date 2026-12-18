#!/usr/bin/env python3
"""Run data-driven Selenium black-box tests from the Bookshop Excel workbook."""

from __future__ import annotations

import argparse
import json
import os
import re
import shutil
import sys
import time
import traceback
from datetime import datetime
from pathlib import Path
from urllib.parse import urlparse

from openpyxl import Workbook, load_workbook
from openpyxl.chart import BarChart, Reference
from openpyxl.formatting.rule import FormulaRule
from openpyxl.styles import Alignment, Font, PatternFill
from openpyxl.worksheet.datavalidation import DataValidation
from selenium import webdriver
from selenium.webdriver.common.by import By
from selenium.webdriver.support import expected_conditions as EC
from selenium.webdriver.support.ui import WebDriverWait


ROOT = Path(__file__).resolve().parents[1]
OUTPUT_DIR = Path(__file__).resolve().parent / "output"
DEFAULT_TEMPLATE = Path(__file__).resolve().parent / "Bookshop_BlackBox_Test_Template.xlsx"
DEFAULT_RESULTS = OUTPUT_DIR / "Bookshop_BlackBox_Test_Results.xlsx"
VISIBLE_HEADERS = ["Input", "Output", "Status", "Ghi chú thực tế"]
METADATA_HEADERS = ["Test ID", "Dữ liệu Selenium (JSON)", "Quy tắc so sánh"]
STATUS_COLUMN = 3
NOTE_COLUMN = 4
METADATA_START_COLUMN = len(VISIBLE_HEADERS) + 1

INPUT_LABELS = {
    "BB-01": "Mở trang chủ",
    "BB-02": "Tìm kiếm sách: Clean Code",
    "BB-03": "Mở chi tiết sách: Clean Code",
    "BB-04": "Đăng nhập bằng tài khoản không tồn tại",
    "BB-05": "Đăng nhập khách hàng: user / 123456",
    "BB-06": "Đăng ký tài khoản khách hàng mới",
    "BB-07": "Thêm sách vào giỏ: Clean Code",
    "BB-08": "Mở trang thanh toán khi chưa đăng nhập",
    "BB-09": "Đăng nhập, thêm sách và đặt hàng",
    "BB-10": "Đăng nhập quản trị viên và mở dashboard",
    "BB-11": "Đăng xuất tài khoản khách hàng",
}

TEST_CASES = [
    (
        "BB-01",
        "Trang chủ",
        "Mở trang chủ và xác nhận sách mới được hiển thị",
        {},
        "Trang chủ hiển thị mục Sách mới nhất",
        "URL_PATH_EXACT=/;TEXT_CONTAINS=Sách mới nhất",
    ),
    (
        "BB-02",
        "Tìm kiếm",
        "Tìm sách Clean Code và kiểm tra kết quả",
        {"keyword": "Clean Code"},
        "Kết quả tìm kiếm chứa sách Clean Code",
        "URL_PATH_EXACT=/search;TEXT_CONTAINS=Clean Code",
    ),
    (
        "BB-03",
        "Chi tiết sách",
        "Mở trang chi tiết sách Clean Code từ kết quả tìm kiếm",
        {"bookTitle": "Clean Code"},
        "Trang chi tiết hiển thị tên sách Clean Code",
        "URL_PATH_CONTAINS=/book/;TEXT_CONTAINS=Clean Code",
    ),
    (
        "BB-04",
        "Đăng nhập",
        "Từ chối đăng nhập với username không tồn tại",
        {"username": "no_such_user_${RUN_ID}", "password": "Wrong123!"},
        "Ở lại trang đăng nhập và hiển thị thông báo thông tin không đúng",
        "URL_PATH_EXACT=/auth/login;TEXT_CONTAINS=Tên đăng nhập hoặc mật khẩu không đúng!",
    ),
    (
        "BB-05",
        "Đăng nhập",
        "Đăng nhập thành công với tài khoản khách hàng mẫu",
        {"username": "user", "password": "123456", "expectedName": "Nguyễn Văn Anh"},
        "Chuyển về trang chủ và hiện tên khách hàng",
        "URL_PATH_EXACT=/;TEXT_CONTAINS=Nguyễn Văn Anh",
    ),
    (
        "BB-06",
        "Đăng ký",
        "Tạo tài khoản mới với username duy nhất",
        {
            "username": "bb_${RUN_ID}",
            "password": "secret123",
            "confirmPassword": "secret123",
            "fullname": "Selenium Tester",
            "email": "bb_${RUN_ID}@example.test",
        },
        "Chuyển đến đăng nhập và hiện thông báo đăng ký thành công",
        "URL_PATH_EXACT=/auth/login;TEXT_CONTAINS=Đăng ký thành công!",
    ),
    (
        "BB-07",
        "Giỏ hàng",
        "Thêm Clean Code vào giỏ hàng",
        {"bookTitle": "Clean Code"},
        "Trang giỏ hàng hiển thị sách Clean Code và tổng cộng",
        "URL_PATH_EXACT=/cart;TEXT_CONTAINS=Clean Code;TEXT_CONTAINS=Tổng cộng",
    ),
    (
        "BB-08",
        "Đặt hàng",
        "Khách chưa đăng nhập truy cập checkout",
        {},
        "Được chuyển đến trang đăng nhập",
        "URL_PATH_EXACT=/auth/login;TEXT_CONTAINS=Đăng nhập",
    ),
    (
        "BB-09",
        "Đặt hàng",
        "Đăng nhập, thêm sách và hoàn tất checkout",
        {
            "username": "user",
            "password": "123456",
            "bookTitle": "Clean Code",
            "fullname": "Selenium Buyer",
            "phone": "0912345678",
            "address": "123 Black Box Test Street, Hanoi",
        },
        "Tạo đơn hàng, mở trang chi tiết đơn và hiển thị sách/người nhận",
        "URL_PATH_CONTAINS=/order/;TEXT_CONTAINS=Chi tiết đơn hàng;TEXT_CONTAINS=Clean Code;TEXT_CONTAINS=Selenium Buyer",
    ),
    (
        "BB-10",
        "Quản trị",
        "Đăng nhập admin và mở dashboard",
        {"username": "admin", "password": "admin123"},
        "Chuyển đến dashboard quản trị",
        "URL_PATH_EXACT=/admin/dashboard;TEXT_CONTAINS=Tổng quan",
    ),
    (
        "BB-11",
        "Đăng xuất",
        "Đăng xuất khỏi tài khoản khách hàng",
        {"username": "user", "password": "123456"},
        "Quay về trang chủ và hiện liên kết đăng nhập",
        "URL_PATH_EXACT=/;TEXT_CONTAINS=Đăng nhập",
    ),
]


def build_template(path: Path) -> None:
    """Create the editable input workbook, retaining LapZone's two-sheet layout."""
    path.parent.mkdir(parents=True, exist_ok=True)
    workbook = Workbook()
    tests = workbook.active
    tests.title = "Manual_Test"
    tests.merge_cells("A1:D1")
    tests["A1"] = "BẢNG KIỂM THỬ HỘP ĐEN BẰNG SELENIUM - BOOKSHOP"
    tests.merge_cells("A2:D2")
    tests["A2"] = (
        "Chạy blackbox/run_selenium.py để thực thi Selenium và cập nhật Status, Ghi chú thực tế."
    )
    for column, header in enumerate(VISIBLE_HEADERS, start=1):
        tests.cell(3, column, header)
    for column, header in enumerate(METADATA_HEADERS, start=METADATA_START_COLUMN):
        tests.cell(3, column, header)
        tests.column_dimensions[tests.cell(3, column).column_letter].hidden = True
    for test_id, module, scenario, input_data, expected, matcher in TEST_CASES:
        tests.append(
            [
                INPUT_LABELS[test_id],
                expected,
                "PENDING",
                "",
                test_id,
                json.dumps(input_data, ensure_ascii=False),
                matcher,
            ]
        )

    tests.freeze_panes = "A4"
    tests.auto_filter.ref = f"A3:D{tests.max_row}"
    widths = {
        "A": 48,
        "B": 52,
        "C": 16,
        "D": 72,
    }
    for column, width in widths.items():
        tests.column_dimensions[column].width = width
    for row in tests.iter_rows(min_row=4):
        for cell in row:
            cell.alignment = Alignment(vertical="top", wrap_text=True)
        tests.row_dimensions[row[0].row].height = 48
    tests.row_dimensions[1].height = 30
    tests.row_dimensions[2].height = 36

    header_fill = PatternFill("solid", fgColor="17365D")
    title_fill = PatternFill("solid", fgColor="0F243E")
    for cell in tests[3]:
        cell.fill = header_fill
        cell.font = Font(color="FFFFFF", bold=True)
        cell.alignment = Alignment(horizontal="center", vertical="center", wrap_text=True)
    tests["A1"].fill = title_fill
    tests["A1"].font = Font(color="FFFFFF", bold=True, size=15)
    tests["A1"].alignment = Alignment(horizontal="center", vertical="center")
    tests["A2"].font = Font(italic=True, color="44546A")
    tests["A2"].alignment = Alignment(vertical="center", wrap_text=True)

    status_validation = DataValidation(type="list", formula1='"PENDING,PASS,FAILED"', allow_blank=False)
    status_validation.error = "Status chỉ nhận PENDING, PASS hoặc FAILED."
    status_validation.errorTitle = "Status không hợp lệ"
    tests.add_data_validation(status_validation)
    status_validation.add(f"C4:C{tests.max_row}")
    tests.conditional_formatting.add(
        f"C4:C{tests.max_row}",
        FormulaRule(formula=['C4="PASS"'], fill=PatternFill("solid", fgColor="C6EFCE")),
    )
    tests.conditional_formatting.add(
        f"C4:C{tests.max_row}",
        FormulaRule(formula=['C4="FAILED"'], fill=PatternFill("solid", fgColor="FFC7CE")),
    )
    tests.conditional_formatting.add(
        f"C4:C{tests.max_row}",
        FormulaRule(formula=['C4="PENDING"'], fill=PatternFill("solid", fgColor="FFEB9C")),
    )

    dashboard = workbook.create_sheet("Tong_Quan")
    dashboard.merge_cells("A1:C1")
    dashboard["A1"] = "TỔNG QUAN KIỂM THỬ HỘP ĐEN - BOOKSHOP"
    dashboard.append([])
    dashboard.append(["Trạng thái", "Số lượng", "Tỷ lệ"])
    for index, status in enumerate(("PASS", "FAILED", "PENDING"), start=4):
        dashboard.cell(index, 1, status)
        dashboard.cell(index, 2, f'=COUNTIF(Manual_Test!$C$4:$C${tests.max_row},A{index})')
        dashboard.cell(index, 3, f'=IF(COUNTA(Manual_Test!$A$4:$A${tests.max_row})=0,0,B{index}/COUNTA(Manual_Test!$A$4:$A${tests.max_row}))')
        dashboard.cell(index, 3).number_format = "0%"
    dashboard["A7"] = "TỔNG CỘNG"
    dashboard["B7"] = "=SUM(B4:B6)"
    dashboard["C7"] = "=SUM(C4:C6)"
    dashboard["C7"].number_format = "0%"

    for cell in dashboard[3]:
        cell.fill = header_fill
        cell.font = Font(color="FFFFFF", bold=True)
    dashboard["A1"].fill = title_fill
    dashboard["A1"].font = Font(color="FFFFFF", bold=True, size=15)
    dashboard["A1"].alignment = Alignment(horizontal="center")
    for column, width in {"A": 18, "B": 14, "C": 14}.items():
        dashboard.column_dimensions[column].width = width
    for row in dashboard.iter_rows(min_row=4, max_row=7, min_col=1, max_col=3):
        for cell in row:
            cell.alignment = Alignment(vertical="center", wrap_text=True)
    for cell in dashboard[7]:
        cell.font = Font(bold=True)

    chart = BarChart()
    chart.type = "col"
    chart.style = 10
    chart.title = "Kết quả kiểm thử"
    chart.y_axis.title = "Số lượng"
    chart.x_axis.title = "Trạng thái"
    chart.add_data(Reference(dashboard, min_col=2, min_row=3, max_row=6), titles_from_data=True)
    chart.set_categories(Reference(dashboard, min_col=1, min_row=4, max_row=6))
    chart.height = 7
    chart.width = 14
    dashboard.add_chart(chart, "A9")

    workbook.calculation.fullCalcOnLoad = True
    workbook.calculation.forceFullCalc = True
    workbook.calculation.calcMode = "auto"
    workbook.save(path)


def create_input_values(raw_json: str, run_id: str) -> dict:
    values = json.loads(raw_json or "{}")

    def replace(item):
        if isinstance(item, str):
            return item.replace("${RUN_ID}", run_id)
        if isinstance(item, list):
            return [replace(value) for value in item]
        if isinstance(item, dict):
            return {key: replace(value) for key, value in item.items()}
        return item

    return replace(values)


def visible_text(driver) -> str:
    return re.sub(r"\s+", " ", driver.find_element(By.TAG_NAME, "body").text).strip()


def observe(driver) -> str:
    parsed = urlparse(driver.current_url)
    path = parsed.path + (f"?{parsed.query}" if parsed.query else "")
    title = re.sub(r"\s+", " ", driver.title).strip()
    text = visible_text(driver)
    return f"URL={path}; TITLE={title}; TEXT={text[:1200]}"


def assert_match_rules(driver, rules: str) -> None:
    actual_url = urlparse(driver.current_url)
    text = visible_text(driver)
    for rule in (part.strip() for part in rules.split(";") if part.strip()):
        key, separator, value = rule.partition("=")
        if not separator:
            raise ValueError(f"Quy tắc so sánh không hợp lệ: {rule}")
        if key == "URL_PATH_EXACT" and actual_url.path != value:
            raise AssertionError(f"Path mong đợi {value!r}, thực tế {actual_url.path!r}")
        if key == "URL_PATH_CONTAINS" and value not in actual_url.path:
            raise AssertionError(f"Path {actual_url.path!r} không chứa {value!r}")
        if key == "TEXT_CONTAINS" and value not in text:
            raise AssertionError(f"Nội dung trang không chứa {value!r}")
        if key == "TEXT_NOT_CONTAINS" and value in text:
            raise AssertionError(f"Nội dung trang không được chứa {value!r}")
        if key not in {
            "URL_PATH_EXACT",
            "URL_PATH_CONTAINS",
            "TEXT_CONTAINS",
            "TEXT_NOT_CONTAINS",
        }:
            raise ValueError(f"Loại quy tắc so sánh chưa được hỗ trợ: {key}")


def search_for_book(driver, base_url: str, keyword: str) -> None:
    driver.get(base_url)
    field = WebDriverWait(driver, 10).until(
        EC.visibility_of_element_located((By.CSS_SELECTOR, "form.search-form input[name='keyword']"))
    )
    field.clear()
    field.send_keys(keyword)
    field.submit()
    WebDriverWait(driver, 10).until(EC.url_contains("/search"))
    WebDriverWait(driver, 10).until(
        EC.visibility_of_element_located((By.CSS_SELECTOR, "main .book-card"))
    )


def open_book_from_search(driver, base_url: str, title: str) -> None:
    search_for_book(driver, base_url, title)
    cards = driver.find_elements(By.CSS_SELECTOR, "main .book-card")
    for card in cards:
        title_link = card.find_element(By.CSS_SELECTOR, "a.book-title")
        if title in title_link.text:
            title_link.click()
            WebDriverWait(driver, 10).until(
                EC.visibility_of_element_located((By.CSS_SELECTOR, "main .book-detail h1"))
            )
            return
    raise AssertionError(f"Không tìm thấy sách {title!r} trong kết quả tìm kiếm")


def add_book_to_cart(driver, base_url: str, title: str) -> None:
    search_for_book(driver, base_url, title)
    for card in driver.find_elements(By.CSS_SELECTOR, "main .book-card"):
        if title in card.find_element(By.CSS_SELECTOR, "a.book-title").text:
            button = card.find_element(By.CSS_SELECTOR, "form[action*='/cart/add'] button")
            button.click()
            WebDriverWait(driver, 10).until(EC.url_contains("/cart"))
            return
    raise AssertionError(f"Không tìm thấy nút thêm giỏ cho sách {title!r}")


def login(driver, base_url: str, username: str, password: str) -> None:
    driver.get(f"{base_url}/auth/login")
    driver.find_element(By.NAME, "username").send_keys(username)
    driver.find_element(By.NAME, "password").send_keys(password)
    driver.find_element(By.CSS_SELECTOR, "form[action*='/auth/login'] button[type='submit']").click()
    WebDriverWait(driver, 10).until(
        lambda current: urlparse(current.current_url).path != "/auth/login"
        or bool(current.find_elements(By.CSS_SELECTOR, "p.alert"))
    )


def run_case(driver, base_url: str, test_id: str, data: dict) -> None:
    if test_id == "BB-01":
        driver.get(base_url)
    elif test_id == "BB-02":
        search_for_book(driver, base_url, data["keyword"])
    elif test_id == "BB-03":
        open_book_from_search(driver, base_url, data["bookTitle"])
    elif test_id == "BB-04":
        login(driver, base_url, data["username"], data["password"])
    elif test_id == "BB-05":
        login(driver, base_url, data["username"], data["password"])
    elif test_id == "BB-06":
        driver.get(f"{base_url}/auth/register")
        for field in ("fullname", "username", "password", "confirmPassword", "email"):
            if field in data:
                driver.find_element(By.NAME, field).send_keys(data[field])
        driver.find_element(By.CSS_SELECTOR, "form[action*='/auth/register'] button[type='submit']").click()
        WebDriverWait(driver, 10).until(
            lambda current: urlparse(current.current_url).path == "/auth/login"
            and bool(current.find_elements(By.CSS_SELECTOR, "p.alert.success"))
        )
    elif test_id == "BB-07":
        add_book_to_cart(driver, base_url, data["bookTitle"])
    elif test_id == "BB-08":
        driver.get(f"{base_url}/order/checkout")
        WebDriverWait(driver, 10).until(EC.url_contains("/auth/login"))
    elif test_id == "BB-09":
        login(driver, base_url, data["username"], data["password"])
        if urlparse(driver.current_url).path != "/":
            raise AssertionError("Đăng nhập khách hàng không chuyển đến trang chủ")
        add_book_to_cart(driver, base_url, data["bookTitle"])
        driver.find_element(By.CSS_SELECTOR, "a[href*='/order/checkout']").click()
        WebDriverWait(driver, 10).until(EC.url_contains("/order/checkout"))
        for field in ("fullname", "phone", "address"):
            element = driver.find_element(By.NAME, field)
            element.clear()
            element.send_keys(data[field])
        driver.find_element(By.CSS_SELECTOR, "form[action*='/order/checkout'] button[type='submit']").click()
        WebDriverWait(driver, 10).until(
            lambda current: "/order/" in urlparse(current.current_url).path
            and urlparse(current.current_url).path != "/order/checkout"
        )
    elif test_id == "BB-10":
        login(driver, base_url, data["username"], data["password"])
    elif test_id == "BB-11":
        login(driver, base_url, data["username"], data["password"])
        driver.find_element(By.CSS_SELECTOR, "a[href='/auth/logout']").click()
        WebDriverWait(driver, 10).until(
            lambda current: urlparse(current.current_url).path == "/"
            and bool(current.find_elements(By.LINK_TEXT, "Đăng nhập"))
        )
    else:
        raise ValueError(f"Không có Selenium handler cho Test ID {test_id!r}")


def make_driver(headless: bool):
    options = webdriver.ChromeOptions()
    if headless:
        options.add_argument("--headless=new")
    options.add_argument("--window-size=1440,1000")
    options.add_argument("--disable-dev-shm-usage")
    options.add_argument("--no-sandbox")
    options.add_argument("--disable-notifications")
    options.add_argument("--disable-extensions")
    return webdriver.Chrome(options=options)


def update_dashboard(workbook, sheet, rows) -> dict:
    counts = {
        status: sum(sheet.cell(row, STATUS_COLUMN).value == status for row in rows)
        for status in ("PASS", "FAILED", "PENDING")
    }
    if "Tong_Quan" in workbook.sheetnames:
        dashboard = workbook["Tong_Quan"]
        for row, status in enumerate(("PASS", "FAILED", "PENDING"), start=4):
            dashboard.cell(row, 2, counts[status])
            dashboard.cell(row, 3, counts[status] / len(rows) if rows else 0)
            dashboard.cell(row, 3).number_format = "0%"
        dashboard["B7"] = sum(counts.values())
        dashboard["C7"] = sum(counts.values()) / len(rows) if rows else 0
        dashboard["C7"].number_format = "0%"
    return counts


def actual_note(driver) -> str:
    parsed = urlparse(driver.current_url)
    path = parsed.path + (f"?{parsed.query}" if parsed.query else "")
    title = re.sub(r"\s+", " ", driver.title).strip()
    text = visible_text(driver)
    return f"URL={path}; Tiêu đề={title}; Nội dung={text[:300]}"


def run_workbook(input_path: Path, output_path: Path, base_url: str, headless: bool) -> int:
    if not input_path.is_file():
        raise FileNotFoundError(f"Không tìm thấy workbook đầu vào: {input_path}")
    output_path.parent.mkdir(parents=True, exist_ok=True)
    shutil.copy2(input_path, output_path)

    workbook = load_workbook(output_path)
    if "Manual_Test" not in workbook.sheetnames:
        raise ValueError("Workbook phải có sheet Manual_Test")
    sheet = workbook["Manual_Test"]
    header_map = {cell.value: cell.column for cell in sheet[3] if cell.value}
    required_headers = VISIBLE_HEADERS + METADATA_HEADERS
    missing = [header for header in required_headers if header not in header_map]
    if missing:
        raise ValueError(f"Thiếu cột bắt buộc trong Manual_Test: {', '.join(missing)}")

    run_id = datetime.now().strftime("%Y%m%d%H%M%S")
    rows = [
        row
        for row in range(4, sheet.max_row + 1)
        if sheet.cell(row, header_map["Test ID"]).value
    ]
    if not rows:
        raise ValueError("Sheet Manual_Test không có test case.")

    driver = None
    try:
        driver = make_driver(headless)
        driver.set_page_load_timeout(20)
        driver.get(base_url)
        WebDriverWait(driver, 10).until(
            EC.presence_of_element_located((By.CSS_SELECTOR, "body"))
        )

        for row in rows:
            test_id = str(sheet.cell(row, header_map["Test ID"]).value).strip()
            started = time.monotonic()
            note = ""
            try:
                driver.get(base_url)
                driver.delete_all_cookies()
                data = create_input_values(
                    str(sheet.cell(row, header_map["Dữ liệu Selenium (JSON)"]).value or "{}"),
                    run_id,
                )
                run_case(driver, base_url, test_id, data)
                rules = str(sheet.cell(row, header_map["Quy tắc so sánh"]).value or "")
                assert_match_rules(driver, rules)
                status = "PASS"
                note = actual_note(driver)
            except Exception as exc:
                status = "FAILED"
                try:
                    note = actual_note(driver) if driver else "Selenium browser chưa khởi động"
                except Exception:
                    note = "Không đọc được trang hiện tại"
                error = str(exc).splitlines()[0]
                note = f"FAILED: {type(exc).__name__}: {error}; {note}"
                if driver:
                    screenshot_dir = output_path.parent / "screenshots"
                    screenshot_dir.mkdir(parents=True, exist_ok=True)
                    screenshot = screenshot_dir / f"{test_id}.png"
                    try:
                        driver.save_screenshot(str(screenshot))
                        note += f" | Screenshot: {screenshot.name}"
                    except Exception:
                        pass
                print(f"{test_id}: FAILED — {note[:300]}")
            else:
                print(f"{test_id}: PASS — {note[:180]}")
            finally:
                sheet.cell(row, STATUS_COLUMN, status)
                sheet.cell(row, NOTE_COLUMN, note)
                sheet.cell(row, NOTE_COLUMN).alignment = Alignment(vertical="top", wrap_text=True)
                elapsed = time.monotonic() - started
                print(f"    Thời gian: {elapsed:.2f}s")
    except Exception as exc:
        error = str(exc).splitlines()[0]
        details = f"FAILED: {type(exc).__name__}: {error}"
        for row in rows:
            test_id = sheet.cell(row, header_map["Test ID"]).value
            sheet.cell(row, STATUS_COLUMN, "FAILED")
            sheet.cell(row, NOTE_COLUMN, details)
            print(f"{test_id}: FAILED — {details}")

        update_dashboard(workbook, sheet, rows)
        workbook.save(output_path)
        print(f"\nKết quả: 0 PASS, {len(rows)} FAILED")
        print(f"Workbook kết quả: {output_path}")
        raise
    finally:
        if driver:
            driver.quit()

    counts = update_dashboard(workbook, sheet, rows)
    workbook.save(output_path)

    print(f"\nKết quả: {counts['PASS']} PASS, {counts['FAILED']} FAILED")
    print(f"Workbook kết quả: {output_path}")
    return 0 if counts["FAILED"] == 0 else 1


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--workbook", type=Path, default=DEFAULT_TEMPLATE, help="Workbook mẫu đầu vào")
    parser.add_argument("--output", type=Path, default=DEFAULT_RESULTS, help="Workbook kết quả Selenium")
    parser.add_argument(
        "--base-url",
        default=os.environ.get("BOOKSHOP_BASE_URL", "http://localhost:8081"),
        help="URL gốc của ứng dụng",
    )
    parser.add_argument("--headed", action="store_true", help="Hiển thị cửa sổ Chrome")
    parser.add_argument("--init-only", action="store_true", help="Tạo workbook mẫu và thoát, không chạy Selenium")
    parser.add_argument("--rebuild-template", action="store_true", help="Tạo lại workbook mẫu, ghi đè template hiện có")
    args = parser.parse_args()

    if args.rebuild_template or not args.workbook.exists():
        build_template(args.workbook)
        print(f"Đã tạo workbook mẫu: {args.workbook}")
    if args.init_only:
        DEFAULT_RESULTS.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(args.workbook, DEFAULT_RESULTS)
        print(f"Đã tạo workbook kết quả ban đầu: {DEFAULT_RESULTS}")
        return 0

    try:
        return run_workbook(args.workbook, args.output, args.base_url.rstrip("/"), not args.headed)
    except Exception:
        traceback.print_exc()
        return 2


if __name__ == "__main__":
    sys.exit(main())
