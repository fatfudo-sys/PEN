#!/usr/bin/env python3
"""把網頁版 index.html 做成 App 的頁面：分頁名稱換成 App 名稱，並確認 logo 是「蘭亭練習帖」、沒有留下舊的 logo。
用法：brand.py <index.html> <logo.svg> <輸出.html>"""
import re, sys

NAME = '蘭亭練習帖'
src, logo, out = sys.argv[1:4]
s = open(src, encoding='utf-8').read()
s, n = re.subn(r'<title>蘭亭序 S Pen 臨帖</title>', f'<title>{NAME}</title>', s)
assert n == 1, n

# App 不連網路：拿掉網頁版的地圖連結
s, n = re.subn(r'<!--near-->.*?<!--/near-->', '', s, flags=re.S)
assert n == 1, n

# 左上角、自由寫、設定頁各一個，都要和 logo.svg 相同
paths = re.findall(r'<path d="[^"]+"/>', open(logo, encoding='utf-8').read())
assert len(paths) == len(NAME)
assert s.count(''.join(paths)) == 3, '網頁的 logo 和 logo.svg 不同'
left = re.findall(r'.{0,30}(?:proart|634\.8).{0,30}', s, re.I)
assert not left, left
open(out, 'w', encoding='utf-8').write(s)
print('brand:', NAME, len(s))
