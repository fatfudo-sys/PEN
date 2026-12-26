#!/usr/bin/env python3
"""把網頁版 index.html 換成 App 的品牌：左上角改用 logo.svg 的「蘭亭練習帖」，並確認沒有留下網頁版的 logo 和名稱。
用法：brand.py <index.html> <logo.svg> <輸出.html>"""
import re, sys

NAME = '蘭亭練習帖'
src, logo, out = sys.argv[1:4]
s = open(src, encoding='utf-8').read()
svg = open(logo, encoding='utf-8').read()
box = re.search(r'viewBox="0 0 (\d+) (\d+)"', svg)
paths = ''.join(re.findall(r'<path d="[^"]+"/>', svg))
assert box and paths.count('<path') == len(NAME)


def one(pattern, repl):
    global s
    s, n = re.subn(pattern, lambda m: repl(m) if callable(repl) else repl, s, flags=re.S)
    assert n == 1, (n, pattern)


# 圖形：保留金色漸層的顏色，座標改成新的大小
def mark(m):
    g = re.search(r'<linearGradient id="frLgG".*?</linearGradient>', m.group(2), re.S).group(0)
    g = re.sub(r'x1="[^"]*" y1="[^"]*" x2="[^"]*" y2="[^"]*"', f'x1="0" y1="0" x2="{box[1]}" y2="{box[2]}"', g)
    return f'{m.group(1)}<svg viewBox="0 0 {box[1]} {box[2]}" aria-hidden="true"><defs>{g}</defs>{paths}</svg></button>'


one(r'(<button id="frLogo"[^>]*>)(<svg.*?</svg>)</button>', mark)
one(r'<title>蘭亭序 S Pen 臨帖</title>', f'<title>{NAME}</title>')
one(r'點紙左上角的 ProArt 開啟選單', f'點左上角的「{NAME}」開啟選單')
one(r'aria-label="ProArt 選單', f'aria-label="{NAME} 選單')
# 練習頁頁首、設定頁首的同一個圖形
plain = f'<svg viewBox="0 0 {box[1]} {box[2]}" aria-hidden="true">{paths}</svg>'
one(r'<div id="brand" role="img" aria-label="ProArt"><svg.*?</svg>', f'<div id="brand" role="img" aria-label="{NAME}">{plain}')
one(r'<div class="hubH"><svg.*?</svg>', f'<div class="hubH">{plain}')
one(r'\.hubH svg\{width:64px;', '.hubH svg{width:112px;')
one(r'#brand svg\{width:66px;', '#brand svg{width:112px;')
one(r'#brand svg\{width:52px\}', '#brand svg{width:84px}')
s = re.sub(r'/\* ---- ProArt Hub 風格', '/* ---- 介面風格', s)
# 五個字比原來的圖形長，寬度跟著放大
one(r'#frLogo\{--w:88px;', '#frLogo{--w:150px;')
one(r'(@media \(max-width:640px\)\{)#frLogo\{--w:76px\}', lambda m: m.group(1) + '#frLogo{--w:128px}')
one(r'(@media \(max-height:560px\)\{)#frLogo\{--w:76px\}(#frPop\{--l:calc\([^;]*?\+ )112px\)', lambda m: f'{m.group(1)}#frLogo{{--w:128px}}{m.group(2)}164px)')

left = re.findall(r'.{0,30}(?:proart|634\.8).{0,30}', s, re.I)
assert not left, left
open(out, 'w', encoding='utf-8').write(s)
print('brand:', NAME, len(s))
