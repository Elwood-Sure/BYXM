#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
高德坐标批量导入脚本（sql/add-map-fields.sql 的配套数据填充工具）

将 animal 表中 lng/lat 为空的记录，通过高德地理编码 API 将
shelter_location（如"北京市朝阳区"）换算为经纬度，批量 UPDATE 回数据库。

用法：
  # 预览将要更新的记录（不写库）
  python scripts/amap_import.py --key <你的高德key> --dry-run

  # 实际执行：把动物表的空坐标补齐
  python scripts/amap_import.py --key <你的高德key>

  # 从 Excel/CSV 导入 (列: id,address)，address 为空则用表内 shelter_location
  python scripts/amap_import.py --key <key> --excel 数据.xlsx

说明：
  - 不依赖 pymysql，通过 mysql CLI（mysql.exe）执行 SQL
  - 相同地址只调用一次地理编码 API（结果缓存）
  - 地址命中 0 结果时跳过并在日志中提示
  - key 优先取 --key 参数，其次取环境变量 AMAP_KEY
"""
import os
import re
import subprocess
import sys
import time
import urllib.parse
import argparse
import requests

MYSQL_EXE = r"C:\Program Files\MySQL\MySQL Server 8.4\bin\mysql.exe"
DB_HOST = "127.0.0.1"
DB_PORT = "3306"
DB_USER = "root"
DB_PASS = "root123456"
DB_NAME = "stray_animal"
GEOCODE_URL = "https://restapi.amap.com/v3/geocode/geo"


def mysql_query(sql: str) -> list[list[str]]:
    """通过 mysql CLI 执行查询，返回行二维数组（表头除外）。"""
    proc = subprocess.run(
        [MYSQL_EXE, f"-u{DB_USER}", f"-p{DB_PASS}", f"--host={DB_HOST}",
         f"--port={DB_PORT}", f"--database={DB_NAME}",
         "--default-character-set=utf8mb4", "-N", "-e", sql],
        capture_output=True, text=True, encoding="utf-8", errors="replace")
    if proc.returncode != 0:
        raise RuntimeError(f"mysql 查询失败: {proc.stderr}")
    rows = []
    for line in proc.stdout.splitlines():
        if line.strip():
            rows.append(line.split("\t", 1))
    return rows


def geocode(address: str, key: str) -> str | None:
    """调用高德地理编码 API，返回 '经度,纬度'；失败或无结果返回 None。"""
    params = {"address": address, "key": key}
    url = f"{GEOCODE_URL}?{urllib.parse.urlencode(params)}"
    try:
        resp = requests.get(url, timeout=10)
        data = resp.json()
    except Exception as e:
        print(f"  [请求异常] {address}: {e}")
        return None
    if data.get("status") != "1":
        print(f"  [接口失败] {address}: {data.get('info')}")
        return None
    codes = data.get("geocodes") or []
    if not codes or not codes[0].get("location"):
        print(f"  [未解析到坐标] {address}")
        return None
    return codes[0]["location"]


def safe_sql(value: str) -> str:
    """SQL 单引号转义，防止注入。"""
    return value.replace("\\", "\\\\").replace("'", "''")


def collect_from_db() -> list[tuple[int, str]]:
    """从数据库取 lng/lat 为空的记录 (id, shelter_location)。"""
    rows = mysql_query(
        "SELECT id, shelter_location FROM animal "
        "WHERE is_deleted=0 AND (lng IS NULL OR lat IS NULL) AND shelter_location IS NOT NULL "
        "AND TRIM(shelter_location) <> '' ORDER BY id;")
    return [(int(rid), loc) for rid, loc in rows]


def collect_from_excel(path: str) -> list[tuple[int, str]]:
    """从 xlsx/csv 读取 (id, address)。xlsx 优先 openpyxl，缺失则报错。"""
    records = []
    if path.lower().endswith(".xlsx"):
        try:
            from openpyxl import load_workbook
        except ImportError:
            sys.exit("处理 xlsx 需要 openpyxl，请先执行: pip install openpyxl")
        wb = load_workbook(path, read_only=True)
        ws = wb.active
        for i, row in enumerate(ws.iter_rows(values_only=True), start=1):
            if not row or row[0] is None:
                continue
            rid = str(row[0]).strip()
            if not rid.isdigit():
                continue  # 跳过表头/非数字行
            addr = str(row[1]).strip() if len(row) > 1 and row[1] else ""
            if addr:
                records.append((int(rid), addr))
        wb.close()
    else:  # csv
        import csv
        with open(path, newline="", encoding="utf-8-sig") as f:
            for row in csv.reader(f):
                if not row or not row[0].strip():
                    continue
                rid = row[0].strip()
                if not rid.isdigit():
                    continue
                addr = row[1].strip() if len(row) > 1 and row[1] else ""
                if addr:
                    records.append((int(rid), addr))
    return records


def main():
    parser = argparse.ArgumentParser(description="高德坐标批量导入")
    parser.add_argument("--key", default=os.environ.get("AMAP_KEY", ""),
                        help="高德 Web 服务 key（或设置环境变量 AMAP_KEY）")
    parser.add_argument("--dry-run", action="store_true", help="仅预览，不写库")
    parser.add_argument("--excel", default="", help="从 xlsx/csv 导入 (id,address)")
    args = parser.parse_args()

    if not args.key:
        sys.exit("缺少高德 key：请用 --key 传入或设置环境变量 AMAP_KEY")

    # 1. 收集待导入记录
    records = collect_from_excel(args.excel) if args.excel else collect_from_db()
    if not records:
        print("没有需要导入坐标的记录（lng/lat 均已填充或地址为空）。")
        return
    print(f"待导入记录: {len(records)} 条")

    # 2. 地址去重 + 分批调地理编码（QPS 限制保守 1 req/s）
    addr_cache: dict[str, str | None] = {}
    updates: list[tuple[int, str]] = []   # (id, "lng,lat")
    for idx, (rid, addr) in enumerate(records, start=1):
        if addr not in addr_cache:
            loc = geocode(addr, args.key)
            addr_cache[addr] = loc
            time.sleep(1)  # 高德 Web API 单 QPS 限制，避免封 key
        loc = addr_cache[addr]
        if loc is not None:
            updates.append((rid, loc))
        print(f"  [{idx}/{len(records)}] id={rid} {addr} -> {loc or '跳过'}")

    # 3. 生成 UPDATE SQL
    lines = ["SET NAMES utf8mb4;"]
    for rid, loc in updates:
        lng, lat = loc.split(",", 1)
        lines.append(
            f"UPDATE animal SET lng={lng}, lat={lat} WHERE id={rid} AND is_deleted=0;")
    sql = "\n".join(lines)

    if args.dry_run or not updates:
        print(f"\n[dry-run] 将更新 {len(updates)} 条：")
        print(sql)
        return

    # 4. 写临时 SQL 文件并执行
    tmp = os.path.join(os.path.dirname(os.path.abspath(sys.argv[0])), "_import.sql")
    with open(tmp, "w", encoding="utf-8") as f:
        f.write(sql)
    try:
        proc = subprocess.run(
            [MYSQL_EXE, f"-u{DB_USER}", f"-p{DB_PASS}", f"--host={DB_HOST}",
             f"--port={DB_PORT}", f"--database={DB_NAME}",
             "--default-character-set=utf8mb4", "-e", f"source {tmp}"],
            capture_output=True, text=True, encoding="utf-8", errors="replace")
        if proc.returncode != 0:
            sys.exit(f"UPDATE 执行失败: {proc.stderr}")
    finally:
        os.remove(tmp)

    print(f"\n导入完成：成功更新 {len(updates)} 条，跳过 {len(records) - len(updates)} 条。")


if __name__ == "__main__":
    main()
