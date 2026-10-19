# -*- coding: utf-8 -*-
"""Generate simple flowchart PNGs for admin/user operation flows."""
from PIL import Image, ImageDraw, ImageFont
from pathlib import Path

OUT = Path(r"D:\BYXM\_flow_imgs")
OUT.mkdir(exist_ok=True)

def font(sz):
    for p in [
        "C:/Windows/Fonts/msyhbd.ttc",
        "C:/Windows/Fonts/msyh.ttc",
        "C:/Windows/Fonts/simhei.ttf",
    ]:
        try:
            return ImageFont.truetype(p, sz)
        except Exception:
            pass
    return ImageFont.load_default()

# colors
USER = (70, 140, 255)
ADMIN = (255, 120, 80)
GATE = (240, 180, 60)
END = (100, 190, 130)
BG = (250, 250, 252)
LINE = (80, 80, 90)

def rounded_box(d, xy, text, fill, fnt, outline=(255,255,255)):
    d.rounded_rectangle(xy, radius=14, fill=fill, outline=outline, width=3)
    x0,y0,x1,y1 = xy
    # center text (wrap)
    lines = text.split("\n")
    th = sum(fnt.getbbox(l)[3]-fnt.getbbox(l)[1]+6 for l in lines)
    y = (y0+y1)//2 - th//2
    for l in lines:
        w = d.textlength(l, font=fnt)
        d.text(((x0+x1)//2 - w//2, y), l, font=fnt, fill=(255,255,255))
        y += fnt.getbbox(l)[3]-fnt.getbbox(l)[1]+6

def diamond(d, cx, cy, w, h, text, fill, fnt):
    pts = [(cx, cy-h//2),(cx+w//2,cy),(cx,cy+h//2),(cx-w//2,cy)]
    d.polygon(pts, fill=fill, outline=(255,255,255))
    wdt = d.textlength(text, font=fnt)
    d.text((cx-wdt//2, cy-10), text, font=fnt, fill=(255,255,255))

def arrow(d, x1, y1, x2, y2, label=None, fnt=None):
    d.line([(x1,y1),(x2,y2)], fill=LINE, width=3)
    # arrow head
    if y2 > y1:
        d.polygon([(x2,y2),(x2-8,y2-12),(x2+8,y2-12)], fill=LINE)
    elif y2 < y1:
        d.polygon([(x2,y2),(x2-8,y2+12),(x2+8,y2+12)], fill=LINE)
    elif x2 > x1:
        d.polygon([(x2,y2),(x2-12,y2-8),(x2-12,y2+8)], fill=LINE)
    else:
        d.polygon([(x2,y2),(x2+12,y2-8),(x2+12,y2+8)], fill=LINE)
    if label and fnt:
        mx, my = (x1+x2)//2, (y1+y2)//2
        tw = d.textlength(label, font=fnt)
        d.rectangle([mx-tw//2-4, my-12, mx+tw//2+4, my+10], fill=BG)
        d.text((mx-tw//2, my-10), label, font=fnt, fill=LINE)

def new_img(w, h):
    img = Image.new("RGB", (w, h), BG)
    return img, ImageDraw.Draw(img)

def title(d, text, W, fnt):
    w = d.textlength(text, font=fnt)
    d.text(((W-w)//2, 18), text, font=fnt, fill=(40,40,50))

# ---- Flow 1: User main path (vertical) ----
def flow_user_main():
    W, H = 900, 1100
    img, d = new_img(W, H)
    f = font(22); fs = font(18)
    title(d, "普通用户主流程（H5 / PC）", W, font(28))
    cx = W//2
    steps = [
        ("注册 / 登录", USER, 80),
        ("浏览动物（列表 / 地图 / 筛选）", USER, 180),
        ("动物详情", USER, 280),
    ]
    for t,c,y in steps:
        rounded_box(d, (cx-220,y-35,cx+220,y+35), t, c, f)
    diamond(d, cx, 420, 280, 90, "申请领养？", GATE, fs)
    rounded_box(d, (cx-220,520-35,cx+220,520+35), "填写并提交领养申请", USER, f)
    rounded_box(d, (cx-220,620-35,cx+220,620+35), "等待管理员审核", USER, f)
    diamond(d, cx, 760, 300, 90, "审核结果？", GATE, fs)
    rounded_box(d, (cx-380,880-35,cx-80,880+35), "通过 → 签署协议", END, f)
    rounded_box(d, (cx+80,880-35,cx+380,880+35), "拒绝 → 查看原因", ADMIN, f)
    rounded_box(d, (cx-220,990-35,cx+220,990+35), "领养成功 / 可再申请其他动物", END, f)
    # arrows
    arrow(d, cx, 115, cx, 145)
    arrow(d, cx, 215, cx, 245)
    arrow(d, cx, 315, cx, 375)
    arrow(d, cx, 465, cx, 485)
    arrow(d, cx, 555, cx, 585)
    arrow(d, cx, 655, cx, 715)
    arrow(d, cx, 805, cx-230, 845, "通过", fs)
    arrow(d, cx, 805, cx+230, 845, "拒绝", fs)
    arrow(d, cx-230, 915, cx, 955)
    arrow(d, cx+230, 915, cx, 955)
    # side: rescue
    rounded_box(d, (20,160,280,220), "救助上报（并行）", (120,180,220), fs)
    img.save(OUT/"user_main.png")
    print("user_main", W, H)

# ---- Flow 2: User register/login ----
def flow_user_auth():
    W, H = 900, 700
    img, d = new_img(W, H)
    f = font(22); fs = font(18)
    title(d, "普通用户 · 注册 / 登录", W, font(28))
    rounded_box(d, (320,90,580,150), "进入登录页", USER, f)
    diamond(d, 450, 250, 260, 80, "已有账号？", GATE, fs)
    rounded_box(d, (120,350,340,430), "注册：图形验证码\n短信验证码 账号密码", USER, fs)
    rounded_box(d, (560,350,780,430), "登录：图形验证码\n+ 账号密码", USER, fs)
    diamond(d, 230, 530, 220, 70, "成功？", GATE, fs)
    rounded_box(d, (560,520,780,590), "忘记密码 → 手机短信\n→ 重置后登录", (160,120,200), fs)
    rounded_box(d, (280,630,620,690), "进入首页", END, f)
    arrow(d, 450, 150, 450, 210)
    arrow(d, 320, 290, 230, 350, "否", fs)
    arrow(d, 580, 290, 670, 350, "是", fs)
    arrow(d, 230, 430, 230, 495)
    arrow(d, 230, 565, 450, 650)
    img.save(OUT/"user_auth.png")
    print("user_auth")

# ---- Flow 3: User rescue ----
def flow_user_rescue():
    W, H = 900, 720
    img, d = new_img(W, H)
    f = font(22); fs = font(18)
    title(d, "普通用户 · 救助上报流程", W, font(28))
    rounded_box(d, (300,80,600,145), "救助上报入口", (120,180,220), f)
    rounded_box(d, (280,190,620,260), "地图选点 / 填写地址\n描述·图片·数量", USER, f)
    rounded_box(d, (300,310,600,375), "提交上报", USER, f)
    rounded_box(d, (280,425,620,490), "我的救助列表", USER, f)
    diamond(d, 450, 580, 320, 80, "管理员处理状态？", GATE, fs)
    rounded_box(d, (40,650,280,710), "待处理→处理中", (180,180,200), fs)
    rounded_box(d, (320,650,580,710), "已救助 / 已结案", END, fs)
    rounded_box(d, (620,650,860,710), "无法处理（附原因）", ADMIN, fs)
    arrow(d, 450, 145, 450, 190)
    arrow(d, 450, 260, 450, 310)
    arrow(d, 450, 375, 450, 425)
    arrow(d, 450, 490, 450, 540)
    arrow(d, 450, 620, 160, 650, "", fs)
    arrow(d, 450, 620, 450, 650)
    arrow(d, 450, 620, 740, 650)
    img.save(OUT/"user_rescue.png")
    print("user_rescue")

# ---- Flow 4: Admin main ----
def flow_admin_main():
    W, H = 1000, 1150
    img, d = new_img(W, H)
    f = font(22); fs = font(18)
    title(d, "管理员主流程（Admin 后台）", W, font(28))
    rounded_box(d, (320,80,680,145), "管理员登录（ADMIN/SUPER）", ADMIN, f)
    rounded_box(d, (300,195,700,260), "数据看板总览", ADMIN, f)
    # three columns
    cols = [(180,"领养审核"),(500,"救助处理"),(820,"动物管理")]
    for x,t in cols:
        rounded_box(d, (x-150,320,x+150,385), t, USER, f)
    arrow(d, 500, 260, 180, 320)
    arrow(d, 500, 260, 500, 320)
    arrow(d, 500, 260, 820, 320)
    # adoptions
    rounded_box(d, (30,440,330,510), "通过 / 拒绝 / 签署协议", END, fs)
    rounded_box(d, (30,540,330,610), "动物自动=已领养\n通知用户", END, fs)
    # rescues
    rounded_box(d, (350,440,650,510), "接单 → 处理中", USER, fs)
    rounded_box(d, (350,540,650,610), "结案：已救助/无法处理\n已结案", END, fs)
    # animals
    rounded_box(d, (670,440,970,510), "新增 / 编辑 / 状态", USER, fs)
    rounded_box(d, (670,540,970,610), "用户端展示同步", END, fs)
    for x in (180,500,820):
        arrow(d, x, 385, x, 440)
        arrow(d, x, 510, x, 540)
    # bottom modules
    rounded_box(d, (100,700,900,780), "用户管理 · 资讯 · 轮播 · 消息通知\n操作/登录日志 · 网站设置（Logo/协议）", ADMIN, f)
    arrow(d, 500, 260, 500, 700)
    rounded_box(d, (280,850,720,930), "SUPER_ADMIN 专属：\n新增管理员 / 删除用户 / 重置密码", (200,90,70), f)
    img.save(OUT/"admin_main.png")
    print("admin_main")

# ---- Flow 5: Admin adoption review ----
def flow_admin_adoption():
    W, H = 950, 820
    img, d = new_img(W, H)
    f = font(22); fs = font(18)
    title(d, "管理员 · 领养审核流程", W, font(28))
    rounded_box(d, (300,80,650,145), "领养审核列表（筛选）", ADMIN, f)
    rounded_box(d, (320,195,630,260), "查看申请详情", USER, f)
    diamond(d, 475, 370, 300, 90, "审核决定？", GATE, fs)
    rounded_box(d, (150,480,420,560), "通过\n状态=审核通过", END, f)
    rounded_box(d, (530,480,800,560), "拒绝（必填原因）\n状态=已拒绝", ADMIN, f)
    rounded_box(d, (150,610,420,690), "签署协议\n状态=已签署协议", END, f)
    rounded_box(d, (500,610,850,690), "动物状态=已领养\n发送通知给用户", END, f)
    rounded_box(d, (250,740,700,800), "支持批量通过 / 批量拒绝 / 导出", ADMIN, fs)
    arrow(d, 475, 145, 475, 195)
    arrow(d, 475, 260, 475, 325)
    arrow(d, 475, 415, 285, 480, "通过", fs)
    arrow(d, 475, 415, 665, 480, "拒绝", fs)
    arrow(d, 285, 560, 285, 610)
    arrow(d, 475, 650, 675, 650, "联动", fs)
    img.save(OUT/"admin_adoption.png")
    print("admin_adoption")

# ---- Flow 6: Admin rescue ----
def flow_admin_rescue():
    W, H = 950, 820
    img, d = new_img(W, H)
    f = font(22); fs = font(18)
    title(d, "管理员 · 救助处理流程", W, font(28))
    rounded_box(d, (300,80,650,145), "救助管理列表 / 地图", ADMIN, f)
    rounded_box(d, (320,195,630,260), "查看上报详情", USER, f)
    rounded_box(d, (300,310,650,380), "接单处理\n状态=处理中", USER, f)
    diamond(d, 475, 500, 320, 90, "结案类型？", GATE, fs)
    rounded_box(d, (80,610,320,690), "已救助\n+跟进说明", END, f)
    rounded_box(d, (360,610,600,690), "无法处理\n+原因说明", ADMIN, f)
    rounded_box(d, (640,610,880,690), "已结案", END, f)
    rounded_box(d, (250,740,700,800), "批量结案 / 导出 · 通知用户", ADMIN, fs)
    arrow(d, 475, 145, 475, 195)
    arrow(d, 475, 260, 475, 310)
    arrow(d, 475, 380, 475, 455)
    arrow(d, 475, 545, 200, 610)
    arrow(d, 475, 545, 480, 610)
    arrow(d, 475, 545, 760, 610)
    img.save(OUT/"admin_rescue.png")
    print("admin_rescue")

# ---- Flow 7: Sequence style adoption (horizontal boxes) ----
def flow_collab():
    W, H = 1000, 780
    img, d = new_img(W, H)
    f = font(20); fs = font(16)
    title(d, "用户与管理员协作时序（领养）", W, font(28))
    # lanes
    d.rectangle([80,80,80,700], fill=LINE, width=3)
    d.rectangle([480,80,480,700], fill=LINE, width=3)
    d.rectangle([880,80,880,700], fill=LINE, width=3)
    d.text((30,50), "用户", font=f, fill=USER)
    d.text((430,50), "系统API", font=f, fill=(90,90,100))
    d.text((830,50), "管理员", font=f, fill=ADMIN)
    events = [
        (140, 80, 480, "提交领养申请"),
        (220, 880, 480, "查看待审核列表"),
        (300, 880, 480, "审核通过 / 拒绝"),
        (380, 480, 80, "通知审核结果"),
        (460, 880, 480, "签署协议"),
        (540, 480, 880, "动物=已领养"),
        (620, 480, 80, "通知领养成功"),
    ]
    for y,x1,x2,text in events:
        arrow(d, x1, y, x2, y)
        mx = (x1+x2)//2
        w = d.textlength(text, font=fs)
        d.rectangle([mx-w//2-6,y-14,mx+w//2+6,y+10], fill=BG)
        d.text((mx-w//2, y-12), text, font=fs, fill=(50,50,60))
    img.save(OUT/"collab_adoption.png")
    print("collab")

flow_user_main()
flow_user_auth()
flow_user_rescue()
flow_admin_main()
flow_admin_adoption()
flow_admin_rescue()
flow_collab()
print("ALL OK", list(OUT.glob("*.png")))
