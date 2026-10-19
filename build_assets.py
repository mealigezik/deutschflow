import json, openpyxl, re, sys
from PIL import Image, ImageDraw, ImageFont
from pathlib import Path
base=Path(__file__).resolve().parent
if len(sys.argv)<2:
    raise SystemExit('Kullanım: python build_assets.py /dosya/yolu/dersler.xlsx')
src=sys.argv[1]
w=openpyxl.load_workbook(src, read_only=True, data_only=False)
s=w['B2 Takip']
lessons=[]
for row in s.iter_rows(min_row=6,max_row=112,values_only=True):
    num,lektion,title,video,stat,date,note,level,why,source,url=row
    assert isinstance(num,int) and num == len(lessons)+1
    assert re.fullmatch(r'https://(?:youtu\.be/|www\.youtube\.com/watch\?v=)[\w\-]+',url),url
    lessons.append(dict(id=num,lektion=lektion,title=title,level=level,why=why,source=source,url=url,initialDone=(stat=='Bitti')))
assert len(lessons)==107 and sum(x['initialDone'] for x in lessons)==13
(base/'data.js').write_text('/* Kaynak: Almanca B2+C1 ders takip Excel; 107 ders ve orijinal video URL\'leri. */\nexport const LESSONS = '+json.dumps(lessons,ensure_ascii=False,indent=2)+';\n',encoding='utf-8')
(base/'data.json').write_text(json.dumps(lessons,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
for size in [180,192,512]:
    im=Image.new('RGBA',(size,size),(10,24,38,255))
    d=ImageDraw.Draw(im)
    # friendly square emblem; no externally distributed fonts
    rad=int(size*.22)
    d.rounded_rectangle((int(size*.045),int(size*.045),int(size*.955),int(size*.955)),radius=rad,fill=(14,27,48,255),outline=(67,199,164,255),width=max(2,int(size*.022)))
    x=int(size*.16);y=int(size*.18)
    d.rounded_rectangle((x,y,int(size*.84),int(size*.55)), radius=int(size*.09), fill=(63,220,170,255))
    fontp='/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf'
    try:
        f=ImageFont.truetype(fontp,int(size*.245))
        f2=ImageFont.truetype(fontp,int(size*.18))
    except Exception:
        f=f2=ImageFont.load_default()
    d.text((int(size*.50),int(size*.355)),'DE',font=f,fill=(11,32,44,255),anchor='mm')
    d.text((int(size*.50),int(size*.735)),'B2·C1',font=f2,fill=(241,248,247,255),anchor='mm')
    im.save(base/'icons'/f'icon-{size}.png')
print('Exported',len(lessons),'lessons and icons')
