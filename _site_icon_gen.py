# -*- coding: utf-8 -*-
import io, json, urllib.request, subprocess
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

OUT = Path(r"D:\BYXM\_site_icons")
OUT.mkdir(exist_ok=True)

def font(sz):
    for p in ["C:/Windows/Fonts/msyhbd.ttc","C:/Windows/Fonts/seguisym.ttf","C:/Windows/Fonts/arial.ttf"]:
        try: return ImageFont.truetype(p, sz)
        except: pass
    return ImageFont.load_default()

def make_logo():
    S = 512
    img = Image.new("RGBA", (S, S), (0,0,0,0))
    d = ImageDraw.Draw(img)
    # gradient circle bg
    for i in range(S//2, 0, -1):
        t = i / (S//2)
        col = (int(255*(1-t)+255*t), int(120*(1-t)+180*t), int(80*(1-t)+90*t), 255)
        # simpler two-tone rings
        pass
    # base circle
    d.ellipse([16,16,S-16,S-16], fill=(255,140,90,255))
    d.ellipse([40,40,S-40,S-40], fill=(255,170,110,255))
    # paw
    # main pad
    d.ellipse([150,220,362,400], fill=(255,255,255,255))
    # toes
    for cx, cy, r in [(160,180,52),(256,150,56),(352,180,52),(120,280,42),(392,280,42)]:
        d.ellipse([cx-r,cy-r,cx+r,cy+r], fill=(255,255,255,255))
    # heart on pad
    d.ellipse([230,270,282,322], fill=(255,140,90))
    d.ellipse([270,270,322,322], fill=(255,140,90))
    d.polygon([(226,300),(326,300),(276,360)], fill=(255,140,90))
    return img

def make_favicon(src_logo):
    # 32x32 simplified paw on circle
    S = 64
    img = Image.new("RGBA", (S,S), (0,0,0,0))
    d = ImageDraw.Draw(img)
    d.ellipse([2,2,S-2,S-2], fill=(255,140,90,255))
    d.ellipse([18,28,46,50], fill=(255,255,255,255))
    for cx, cy, r in [(18,22,8),(32,16,9),(46,22,8),(14,36,6),(50,36,6)]:
        d.ellipse([cx-r,cy-r,cx+r,cy+r], fill=(255,255,255,255))
    return img.resize((32,32), Image.Resampling.LANCZOS)

def login():
    with urllib.request.urlopen("http://localhost/api/auth/captcha") as r:
        cap = json.load(r)
    uuid = cap["data"]["uuid"]
    code = subprocess.check_output(["docker","exec","stray_redis","redis-cli","GET",f"captcha:{uuid}"], text=True).strip()
    req = urllib.request.Request(
        "http://localhost/api/auth/login",
        data=json.dumps({"username":"admin","password":"admin123","captchaKey":uuid,"captchaCode":code}).encode(),
        headers={"Content-Type":"application/json"}, method="POST")
    with urllib.request.urlopen(req) as r:
        return json.load(r)["data"]["token"]

def upload(token, path, ctype="image/png"):
    boundary = "----siteIconBnd1"
    data = path.read_bytes()
    body = io.BytesIO()
    body.write(f"--{boundary}\r\n".encode())
    body.write(f'Content-Disposition: form-data; name="file"; filename="{path.name}"\r\n'.encode())
    body.write(f"Content-Type: {ctype}\r\n\r\n".encode())
    body.write(data)
    body.write(f"\r\n--{boundary}--\r\n".encode())
    req = urllib.request.Request(
        "http://localhost/api/user/upload", data=body.getvalue(),
        headers={"Authorization": f"Bearer {token}", "Content-Type": f"multipart/form-data; boundary={boundary}"},
        method="POST")
    with urllib.request.urlopen(req) as r:
        return json.load(r)["data"]

logo = make_logo()
logo_p = OUT / "site_logo.png"
logo.save(logo_p, "PNG")
fav = make_favicon(logo)
fav_p = OUT / "favicon.png"
fav.save(fav_p, "PNG")
# also ico-style png for browsers
print("generated", logo_p.stat().st_size, fav_p.stat().st_size)

token = login()
u1 = upload(token, logo_p)
u2 = upload(token, fav_p)
print("logo", u1)
print("favicon", u2)
(OUT / "urls.txt").write_text(u1 + "\n" + u2, encoding="utf-8")
