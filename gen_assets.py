import numpy as np, json, os, math
from PIL import Image, ImageDraw
R='src/main/resources/assets/spaceblade/'
for d in ('textures/gui','textures/item','textures/fx','textures/particle','models/item','particles','lang'):
    os.makedirs(R+d,exist_ok=True)
rng=np.random.default_rng(7)

# ---------- анимированная текстура клинка (8 кадров 16x16, тёмная сталь + пульсирующая фиолетовая жила)
def blade(awk):
    F=8
    out=np.zeros((16*F,16,4),np.uint8)
    for f in range(F):
        for y in range(16):
            for x in range(16):
                edge=abs(x-7.5)/7.5
                base=np.array([34,32,48],float)+(26 if not awk else 18)*edge**2
                if x in (0,15): base=np.array([112,110,142],float)
                elif x in (1,14): base=np.array([64,60,90],float)
                v=max(0,1-abs(x-7.5)/(2.2 if not awk else 3.0))
                phase=((15-y)-f*2)%16
                pulse=max(0,1-phase/6.0)
                glow=v*((0.22+0.7*pulse) if not awk else (0.45+0.95*pulse))
                glow=min(glow,1)
                tint=np.array([150,70,235],float) if not awk else np.array([185,105,255],float)
                col=base*(1-glow)+tint*glow
                if (x*7+y*13+f*3)%41==0 and v<0.2: col=col+np.array([40,30,60])
                out[f*16+y,x]=(*np.clip(col,0,255).astype(np.uint8),255)
    return out
Image.fromarray(blade(False)).save(R+'textures/item/space_blade.png')
Image.fromarray(blade(True)).save(R+'textures/item/space_blade_awk.png')
for n in ('space_blade','space_blade_awk'):
    json.dump({"animation":{"frametime":3,"interpolate":True}},open(R+f'textures/item/{n}.png.mcmeta','w'))

# ---------- рукоять/гарда: тёмный металл с фиолетовым камнем
h=np.zeros((16,16,4),np.uint8)
for y in range(16):
    for x in range(16):
        b=30+((y//3)%2)*8+int(10*(1-abs(x-7.5)/7.5))
        h[y,x]=(b,b-2,b+10,255)
for y in range(6,10):
    for x in range(5,11):
        d=math.hypot(x-7.5,y-7.5)
        if d<2.6: h[y,x]=(int(150-d*20),int(60-d*10),int(230-d*20),255)
Image.fromarray(h).save(R+'textures/item/space_blade_hilt.png')

# ---------- космос / звёзды / полоса
N=128
def noise(scale):
    n=rng.random((N//scale+1,N//scale+1))
    im=Image.fromarray((n*255).astype(np.uint8)).resize((N,N),Image.BICUBIC)
    return np.asarray(im).astype(float)/255
neb=noise(32)*0.6+noise(16)*0.3+noise(8)*0.1
base=np.zeros((N,N,3),float)
base[...,0]=8+neb*70; base[...,1]=2+neb*18; base[...,2]=20+neb*110
px=np.asarray(Image.fromarray(base.clip(0,255).astype(np.uint8))).copy()
for _ in range(160):
    x,y=rng.integers(0,N,2); v=int(120+rng.random()*135); px[y,x]=(v,int(v*0.8),255)
Image.fromarray(px).save(R+'textures/fx/cosmos.png')
s=np.zeros((N,N,4),np.uint8)
for _ in range(90):
    x,y=rng.integers(1,N-1,2); v=int(180+rng.random()*75); s[y,x]=(v,int(v*0.85),255,255)
    if rng.random()<0.3:
        for dx,dy in((1,0),(-1,0),(0,1),(0,-1)): s[y+dy,x+dx]=(200,160,255,140)
Image.fromarray(s).save(R+'textures/fx/stars.png')
st=np.zeros((32,32,4),np.uint8); st[...,:3]=255
for x in range(32):
    u=(x+0.5)/32; st[:,x,3]=int(max(0,1-abs(2*u-1))**1.6*255)
Image.fromarray(st).save(R+'textures/fx/streak.png')

def radial(n,p):
    y,x=np.mgrid[0:n,0:n]; d=np.hypot(x-(n-1)/2,y-(n-1)/2)/(n/2); return np.clip(1-d,0,1)**p
g=np.zeros((32,32,4),np.uint8); g[...,:3]=255; g[...,3]=(radial(32,1.8)*255).astype(np.uint8)
Image.fromarray(g).save(R+'textures/particle/glow.png')
y,x=np.mgrid[0:32,0:32]; dx=np.abs(x-15.5)/16; dy=np.abs(y-15.5)/16
al=np.clip(np.clip(1-(np.sqrt(dx)+np.sqrt(dy)),0,1)**1.5+radial(32,2.5)*0.6,0,1)
s2=np.zeros((32,32,4),np.uint8); s2[...,:3]=255; s2[...,3]=(al*255).astype(np.uint8)
Image.fromarray(s2).save(R+'textures/particle/star.png')
sp=np.zeros((16,16,4),np.uint8); sp[...,:3]=255; sp[...,3]=(radial(16,1.2)*255).astype(np.uint8)
Image.fromarray(sp).save(R+'textures/particle/spark.png')
for n,t in (('void_spark','star'),('plasma','glow'),('electric','spark')):
    json.dump({"textures":["spaceblade:"+t]},open(R+f'particles/{n}.json','w'))

# ---------- иконки способностей (32x32)
S=128
def canvas():
    im=Image.new('RGBA',(S,S),(0,0,0,0)); d=ImageDraw.Draw(im)
    d.ellipse((2,2,S-3,S-3),fill=(18,8,36,255),outline=(120,60,200,255),width=4)
    return im,d
def save(im,i): im.resize((32,32),Image.LANCZOS).save(R+f'textures/gui/ability_{i}.png')
# 0 взмах
im,d=canvas()
d.ellipse((20,22,116,112),fill=(150,80,255,255)); d.ellipse((38,34,128,122),fill=(18,8,36,255))
d.ellipse((24,26,112,108),outline=(235,220,255,255),width=3)
d.line([(70,30),(82,52),(70,58),(88,82),(78,88),(96,108)],fill=(255,255,255,255),width=5)
save(im,0)
# 1 луч
im,d=canvas()
d.rectangle((26,50,116,78),fill=(110,45,225,255)); d.rectangle((26,57,116,71),fill=(190,120,255,255)); d.rectangle((26,62,116,66),fill=(255,255,255,255))
d.ellipse((12,44,44,84),fill=(235,220,255,255)); d.ellipse((98,40,124,88),fill=(190,120,255,255))
for k in range(5): d.point((50+k*14,40+(k%2)*8),fill=(255,255,255,255))
save(im,1)
# 2 рывок
im,d=canvas()
def man(d,x,col):
    d.ellipse((x-9,34,x+9,52),fill=col); d.rounded_rectangle((x-11,54,x+11,90),radius=5,fill=col)
    d.rectangle((x-10,90,x-2,108),fill=col); d.rectangle((x+2,90,x+10,108),fill=col)
man(d,36,(110,50,200,255)); man(d,60,(140,80,230,255)); man(d,84,(180,120,255,255))
d.line([(16,48),(30,48)],fill=(190,120,255,255),width=3); d.line([(14,70),(28,70)],fill=(190,120,255,255),width=3); d.line([(18,92),(30,92)],fill=(190,120,255,255),width=3)
save(im,2)
# 3 пробуждение (клинок и разлом)
im,d=canvas()
d.polygon([(64,10),(80,50),(86,64),(80,78),(64,118),(48,78),(42,64),(48,50)],fill=(5,3,13,255),outline=(200,160,255,255))
d.polygon([(64,24),(70,64),(64,100),(58,64)],fill=(230,215,255,255))
d.rectangle((50,66,78,72),fill=(150,80,255,255)); d.rectangle((61,72,67,92),fill=(150,80,255,255))
for p in ((30,30),(98,40),(26,92),(102,96)): d.line([(64,64),p],fill=(190,120,255,255),width=3)
save(im,3)
# 4 портал
im,d=canvas()
d.ellipse((34,12,94,116),fill=(140,70,255,255)); d.ellipse((42,24,86,104),fill=(8,4,20,255))
for p in ((58,46),(70,70),(62,88),(72,40),(55,68)): d.ellipse((p[0]-2,p[1]-2,p[0]+2,p[1]+2),fill=(255,255,255,255))
d.arc((46,30,82,98),200,340,fill=(190,120,255,255),width=3)
save(im,4)

# ---------- 3D-модель меча: база + 3 стадии
def box(f,t,tex):
    face={"texture":tex,"uv":[0,0,16,16]}
    return {"from":f,"to":t,"faces":{k:dict(face) for k in("north","south","east","west","up","down")}}
els=[
 box([6.9,-6,6.9],[9.1,-4,9.1],"#1"),
 box([7.4,-4,7.4],[8.6,3,8.6],"#1"),
 box([4.2,3,6.7],[11.8,4.8,9.3],"#1"),
 box([2.8,4.8,7.2],[4.8,6.6,8.8],"#1"),
 box([11.2,4.8,7.2],[13.2,6.6,8.8],"#1"),
 box([6.6,4.8,7.2],[9.4,12,8.8],"#0"),
 box([6.9,12,7.3],[9.1,20,8.7],"#0"),
 box([7.2,20,7.4],[8.8,27,8.6],"#0"),
 box([7.6,27,7.5],[8.4,30.5,8.5],"#0"),
 box([7.8,30.5,7.7],[8.2,32,8.3],"#0"),
 box([7.5,5.5,6.8],[8.5,26,9.2],"#0"),
 box([10.4,13,7.6],[11.4,15.5,8.4],"#0"),
 box([4.6,19,7.6],[5.6,21.5,8.4],"#0"),
]
base={"elements":els}
json.dump(base,open(R+'models/item/space_blade_base.json','w'),indent=1)

def rotm(rx,ry,rz):
    a,b,c=[math.radians(v) for v in (rx,ry,rz)]
    Rx=np.array([[1,0,0],[0,math.cos(a),-math.sin(a)],[0,math.sin(a),math.cos(a)]])
    Ry=np.array([[math.cos(b),0,math.sin(b)],[0,1,0],[-math.sin(b),0,math.cos(b)]])
    Rz=np.array([[math.cos(c),-math.sin(c),0],[math.sin(c),math.cos(c),0],[0,0,1]])
    return Rx@Ry@Rz
GRIP=np.array([0,-8,0],float)
CTX={"thirdperson_righthand":([0,-90,10],[0,3,1],0.8),"thirdperson_lefthand":([0,90,-10],[0,3,1],0.8),
     "firstperson_righthand":([0,-90,-20],[1.13,3.2,1.13],0.68),"firstperson_lefthand":([0,90,20],[1.13,3.2,1.13],0.68)}
def display(s):
    d={"gui":{"rotation":[30,225,0],"translation":[0,-3,0],"scale":[0.5]*3},
       "ground":{"translation":[0,2,0],"scale":[0.5]*3},
       "fixed":{"rotation":[0,0,0],"translation":[0,0,0],"scale":[1,1,1]}}
    for k,(rot,tr,b) in CTX.items():
        shift=b*(rotm(*rot)@GRIP)*(1-s)
        d[k]={"rotation":rot,"translation":[round(tr[i]+shift[i],3) for i in range(3)],"scale":[round(b*s,3)]*3}
    return d
def model(name,tex,s,overrides=None):
    m={"parent":"spaceblade:item/space_blade_base",
       "textures":{"0":"spaceblade:item/"+tex,"1":"spaceblade:item/space_blade_hilt","particle":"spaceblade:item/space_blade_hilt"},
       "display":display(s)}
    if overrides: m["overrides"]=overrides
    json.dump(m,open(R+f'models/item/{name}.json','w'),indent=1)
model('space_blade','space_blade',1.0,[
  {"predicate":{"spaceblade:awakened":0.5},"model":"spaceblade:item/space_blade_awk1"},
  {"predicate":{"spaceblade:awakened":1.0},"model":"spaceblade:item/space_blade_awk2"}])
model('space_blade_awk1','space_blade_awk',1.25)
model('space_blade_awk2','space_blade_awk',1.5)

# ---------- lang
en={"item.spaceblade.space_blade":"Space Blade","entity.spaceblade.afterimage":"Afterimage","entity.spaceblade.rift_portal":"Rift",
"key.categories.spaceblade":"Space Blade","key.spaceblade.skill1":"Quick: Void Slash","key.spaceblade.skill2":"Quick: Cosmic Beam",
"key.spaceblade.skill3":"Quick: Rift Dash","key.spaceblade.wheel":"Ability wheel",
"ability.spaceblade.0":"Void Slash","ability.spaceblade.1":"Cosmic Beam","ability.spaceblade.2":"Rift Dash","ability.spaceblade.3":"Awakening","ability.spaceblade.4":"Rift Portal",
"tooltip.spaceblade.skill1":"[R] ability wheel, [Right Click] use selected ability",
"tooltip.spaceblade.skill2":"Slash 10 / Beam 25 / Dash 15 damage",
"tooltip.spaceblade.skill3":"Awakening: +4 blade damage, +3 ability damage, cooldowns /3 for 20s",
"tooltip.spaceblade.passive":"Passive: lightning from your back hits nearby creatures for 3 dmg every 10s",
"message.spaceblade.cooldown":"Cooldown: %s s","message.spaceblade.nosafe":"No safe place found, try again"}
ru={"item.spaceblade.space_blade":"Пространственный клинок","entity.spaceblade.afterimage":"Остаточный образ","entity.spaceblade.rift_portal":"Разлом",
"key.categories.spaceblade":"Пространственный клинок","key.spaceblade.skill1":"Быстро: Взмах пустоты","key.spaceblade.skill2":"Быстро: Космический луч",
"key.spaceblade.skill3":"Быстро: Рывок","key.spaceblade.wheel":"Колесо способностей",
"ability.spaceblade.0":"Взмах пустоты","ability.spaceblade.1":"Космический луч","ability.spaceblade.2":"Рывок сквозь разлом","ability.spaceblade.3":"Пробуждение","ability.spaceblade.4":"Портал-разлом",
"tooltip.spaceblade.skill1":"[R] колесо способностей, [ПКМ] — выбранная способность",
"tooltip.spaceblade.skill2":"Взмах 10 / Луч 25 / Рывок 15 урона",
"tooltip.spaceblade.skill3":"Пробуждение: +4 урона меча, +3 урона способностей, КД в 3 раза меньше на 20 с",
"tooltip.spaceblade.passive":"Пассивно: раз в 10 с молнии из спины бьют ближайших на 3 урона",
"message.spaceblade.cooldown":"Перезарядка: %s с","message.spaceblade.nosafe":"Не нашлось безопасного места, попробуй ещё раз"}
json.dump(en,open(R+'lang/en_us.json','w'),ensure_ascii=False,indent=1)
json.dump(ru,open(R+'lang/ru_ru.json','w'),ensure_ascii=False,indent=1)
json.dump({"pack":{"description":"Space Blade","pack_format":15}},open('src/main/resources/pack.mcmeta','w'))
json.dump({"type":"minecraft:crafting_shaped","pattern":["ASA","ANA"," N "],
 "key":{"A":{"item":"minecraft:amethyst_shard"},"S":{"item":"minecraft:nether_star"},"N":{"item":"minecraft:netherite_ingot"}},
 "result":{"item":"spaceblade:space_blade"}},open('src/main/resources/data/spaceblade/recipes/space_blade.json','w'),indent=1)
