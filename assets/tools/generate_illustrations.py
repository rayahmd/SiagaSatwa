import os, re

import math
def _cubic(p0,p1,p2,p3,t):
    u=1-t
    return (u**3*p0[0]+3*u*u*t*p1[0]+3*u*t*t*p2[0]+t**3*p3[0], u**3*p0[1]+3*u*u*t*p1[1]+3*u*t*t*p2[1]+t**3*p3[1])
def _poly(d):
    nums=[float(x) for x in re.findall(r'-?\d+(?:\.\d+)?',d)]
    pts=[(nums[0],nums[1])]; cur=pts[0]; i=2
    while i+5<len(nums):
        c1=(nums[i],nums[i+1]); c2=(nums[i+2],nums[i+3]); e=(nums[i+4],nums[i+5]); i+=6
        for k in range(1,41): pts.append(_cubic(cur,c1,c2,e,k/40))
        cur=e
    return pts
def dashes(d,on,off,phase=0):
    pts=_poly(d); out=[]; seg=[]; pos=-phase; period=on+off
    for a,b in zip(pts,pts[1:]):
        L=math.dist(a,b); n=max(1,int(L/1.0))
        for k in range(n):
            t=(k+1)/n; q=(a[0]+(b[0]-a[0])*t,a[1]+(b[1]-a[1])*t); pos+=L/n
            if (pos%period)<on: seg.append(q)
            elif seg:
                if len(seg)>1: out.append(seg)
                seg=[]
    if len(seg)>1: out.append(seg)
    return ''.join('M'+' L'.join(f'{x:.1f} {y:.1f}' for x,y in sg) for sg in out)
OUT=os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'svg')
def svg(name,w,h,body):
    open(f'{OUT}/{name}.svg','w').write(f'<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="{h}" viewBox="0 0 {w} {h}" fill="none">\n{body}</svg>\n')

# daun kecil di dasar (dipakai semua satwa)
def leaves(x,y,flip=1,dark='#3E8A55',light='#8CC084'):
    s=flip
    return f'''<g transform="translate({x} {y}) scale({s} 1)">
  <path d="M0 0C-6 -18 -2 -34 10 -44C16 -28 14 -12 0 0Z" fill="{dark}"/>
  <path d="M0 0C10 -12 26 -16 38 -10C30 2 14 6 0 0Z" fill="{light}"/>
  <path d="M0 0C-14 -6 -28 -2 -36 8C-22 14 -8 10 0 0Z" fill="{light}"/>
</g>
'''
shadow=lambda cx,cy,rx: f'<ellipse cx="{cx}" cy="{cy}" rx="{rx}" ry="7" fill="#1B1B1B" fill-opacity="0.08"/>\n'

# ---------- GAJAH ----------
B,S,L='#97A39D','#7C8983','#B3BDB8'
el=shadow(128,184,92)+leaves(40,184,1)+leaves(212,184,-1)
el+=f'''<rect x="112" y="118" width="26" height="62" rx="11" fill="{S}"/>
<rect x="172" y="114" width="26" height="66" rx="11" fill="{S}"/>
<path d="M204 92C214 98 218 112 214 128" stroke="{S}" stroke-width="5" stroke-linecap="round"/>
<path d="M210 124L220 134L208 136Z" fill="{S}"/>
<path d="M72 96C72 62 104 46 142 46C184 46 210 66 210 100C210 126 196 142 176 144L102 144C84 142 72 124 72 96Z" fill="{B}"/>
<path d="M84 128C110 144 168 146 202 124C198 136 190 144 176 144L102 144C94 143 88 138 84 128Z" fill="{S}"/>
<rect x="88" y="120" width="28" height="62" rx="12" fill="{B}"/>
<rect x="146" y="122" width="28" height="60" rx="12" fill="{B}"/>
<ellipse cx="94" cy="177" rx="3.5" ry="2.8" fill="#EDE6D6"/><ellipse cx="102" cy="177" rx="3.5" ry="2.8" fill="#EDE6D6"/><ellipse cx="110" cy="177" rx="3.5" ry="2.8" fill="#EDE6D6"/><ellipse cx="152" cy="177" rx="3.5" ry="2.8" fill="#EDE6D6"/><ellipse cx="160" cy="177" rx="3.5" ry="2.8" fill="#EDE6D6"/><ellipse cx="168" cy="177" rx="3.5" ry="2.8" fill="#EDE6D6"/>
<path d="M150 60C164 56 180 58 192 66" stroke="{L}" stroke-width="6" stroke-linecap="round"/>
<circle cx="70" cy="84" r="38" fill="{B}"/>
<path d="M46 96C34 118 34 146 48 166C52 172 62 171 62 163C54 146 55 124 66 106Z" fill="{B}"/>
<path d="M44 130h14M42 142h14M44 154h12" stroke="{S}" stroke-width="3" stroke-linecap="round"/>
<path d="M82 52C116 42 136 68 132 98C128 124 106 132 90 122C80 104 74 76 82 52Z" fill="{S}"/>
<path d="M92 66C110 62 122 78 120 96C118 110 108 116 98 110C92 96 88 80 92 66Z" fill="#E9B7C2"/>
<circle cx="58" cy="78" r="4.5" fill="#223029"/>
<circle cx="59.5" cy="76.5" r="1.5" fill="#FFFFFF"/>
<circle cx="66" cy="94" r="6" fill="#F4A9BE" fill-opacity="0.7"/>
<path d="M56 108C52 120 44 126 32 126C40 120 44 112 46 104Z" fill="#FFF6E0"/>
'''
svg('ill_elephant',240,200,el)

# ---------- HARIMAU ----------
O,OS,W,K='#E8873A','#C96A24','#FFF3E0','#2B2118'
tg=shadow(130,184,90)+leaves(40,184,1)+leaves(212,184,-1)
tg+=f'''<path d="M206 90C230 82 236 56 222 40" stroke="{O}" stroke-width="11" stroke-linecap="round"/>
<path d="M226 62l-8-4M230 50l-9-1" stroke="{K}" stroke-width="4" stroke-linecap="round"/>
<circle cx="222" cy="40" r="6" fill="{K}"/>
<rect x="170" y="110" width="20" height="68" rx="9" fill="{OS}"/>
<rect x="192" y="108" width="20" height="70" rx="9" fill="{OS}"/>
<path d="M84 92C84 72 100 64 122 64H180C200 64 212 78 212 98C212 120 200 130 180 130H108C94 130 84 116 84 92Z" fill="{O}"/>
<path d="M104 122C134 136 168 136 194 124C190 128 186 130 180 130H108C106 130 105 126 104 122Z" fill="{W}"/>
<path d="M128 66C134 78 132 90 124 98M150 64C156 78 154 92 146 102M172 64C178 76 178 90 170 98M196 70C198 80 196 90 190 96" stroke="{K}" stroke-width="5" stroke-linecap="round"/>
<rect x="96" y="112" width="20" height="68" rx="9" fill="{O}"/>
<rect x="124" y="114" width="20" height="66" rx="9" fill="{O}"/>
<ellipse cx="106" cy="178" rx="13" ry="6" fill="{W}"/>
<ellipse cx="134" cy="178" rx="13" ry="6" fill="{W}"/>
<path d="M98 136h14M126 138h14" stroke="{K}" stroke-width="4" stroke-linecap="round"/>
<circle cx="52" cy="50" r="12" fill="{O}"/><circle cx="52" cy="50" r="6" fill="{W}"/>
<circle cx="102" cy="48" r="12" fill="{O}"/><circle cx="102" cy="48" r="6" fill="{W}"/>
<circle cx="77" cy="82" r="36" fill="{O}"/>
<path d="M48 92C46 110 60 120 77 120C94 120 108 110 106 92C96 98 86 98 77 96C68 98 58 98 48 92Z" fill="{W}"/>
<path d="M44 76c6 2 10 6 12 12M110 76c-6 2-10 6-12 12M66 52l2 10M77 48v12M88 52l-2 10" stroke="{K}" stroke-width="4" stroke-linecap="round"/>
<ellipse cx="64" cy="80" rx="4" ry="5" fill="#223029"/><circle cx="65.3" cy="78.5" r="1.4" fill="#FFFFFF"/>
<ellipse cx="90" cy="80" rx="4" ry="5" fill="#223029"/><circle cx="91.3" cy="78.5" r="1.4" fill="#FFFFFF"/>
<path d="M71 94h12l-6 7Z" fill="#CC3A6B"/>
<path d="M77 101v5M77 106c-3 4-8 4-10 1M77 106c3 4 8 4 10 1" stroke="{K}" stroke-width="2.4" stroke-linecap="round"/>
'''
svg('ill_tiger',240,200,tg)

# ---------- MONYET EKOR PANJANG (duduk memegang jagung) ----------
F,FS,FC='#A9845A','#8C6A44','#EBC1A8'
mk=shadow(122,184,70)+leaves(40,184,1)+leaves(204,184,-1)
mk+=f'''<path d="M150 168C196 170 214 132 196 104C186 90 168 94 170 108" stroke="{FS}" stroke-width="9" stroke-linecap="round"/>
<ellipse cx="120" cy="140" rx="44" ry="42" fill="{F}"/>
<ellipse cx="120" cy="150" rx="26" ry="26" fill="{FC}" fill-opacity="0.6"/>
<ellipse cx="94" cy="174" rx="20" ry="10" fill="{FS}"/>
<ellipse cx="146" cy="174" rx="20" ry="10" fill="{FS}"/>
<circle cx="80" cy="66" r="14" fill="{F}"/><circle cx="80" cy="66" r="7" fill="{FC}"/>
<circle cx="160" cy="66" r="14" fill="{F}"/><circle cx="160" cy="66" r="7" fill="{FC}"/>
<circle cx="120" cy="66" r="40" fill="{F}"/>
<path d="M120 46C106 34 86 46 90 66C92 86 106 100 120 100C134 100 148 86 150 66C154 46 134 34 120 46Z" fill="{FC}"/>
<path d="M98 40C108 30 132 30 142 40" stroke="{FS}" stroke-width="4" stroke-linecap="round"/>
<ellipse cx="108" cy="64" rx="4.5" ry="5" fill="#2A1C10"/><circle cx="109.5" cy="62.5" r="1.5" fill="#FFFFFF"/>
<ellipse cx="132" cy="64" rx="4.5" ry="5" fill="#2A1C10"/><circle cx="133.5" cy="62.5" r="1.5" fill="#FFFFFF"/>
<path d="M116 78h2M122 78h2" stroke="#2A1C10" stroke-width="3" stroke-linecap="round"/>
<path d="M112 88q8 6 16 0" stroke="#2A1C10" stroke-width="2.6" stroke-linecap="round"/>
<circle cx="100" cy="80" r="5" fill="#F4A9BE" fill-opacity="0.7"/><circle cx="140" cy="80" r="5" fill="#F4A9BE" fill-opacity="0.7"/>
<g transform="rotate(-18 120 128)">
  <path d="M108 104L120 102L132 104L128 150Q120 156 112 150Z" fill="#8CC084"/>
  <ellipse cx="120" cy="124" rx="10" ry="20" fill="#F4C542"/>
  <path d="M114 112h12M113 120h14M113 128h14M114 136h12" stroke="#E0A92E" stroke-width="2" stroke-linecap="round"/>
</g>
<ellipse cx="96" cy="130" rx="12" ry="10" fill="{FS}"/>
<ellipse cx="144" cy="126" rx="12" ry="10" fill="{FS}"/>
'''
svg('ill_monkey',240,200,mk)

# ---------- RANGKONG BADAK ----------
hb=f'''<path d="M10 168Q120 150 232 162" stroke="#6B4B2A" stroke-width="10" stroke-linecap="round"/>
<path d="M196 160C206 146 222 142 234 146C226 158 212 164 196 160Z" fill="#3E8A55"/>
<path d="M40 166C30 152 30 138 38 128C46 142 46 156 40 166Z" fill="#8CC084"/>
<path d="M62 126L24 182L46 186L84 134Z" fill="#1F1F1F"/>
<path d="M34 168L52 171L46 184L28 181Z" fill="#FFFFFF"/>
<ellipse cx="96" cy="110" rx="40" ry="48" fill="#1F1F1F"/>
<path d="M78 92C104 80 124 104 122 130C108 150 82 146 70 132C66 116 68 102 78 92Z" fill="#333333"/>
<path d="M78 98C96 94 112 108 112 124" stroke="#454545" stroke-width="3" stroke-linecap="round"/>
<path d="M120 138C112 152 98 158 84 156C100 150 110 144 120 138Z" fill="#FFFFFF"/>
<path d="M92 156v12M108 152v16" stroke="#3A3A3A" stroke-width="5" stroke-linecap="round"/>
<circle cx="124" cy="60" r="26" fill="#1F1F1F"/>
<circle cx="134" cy="56" r="7" fill="#E8612C"/>
<circle cx="134" cy="56" r="4" fill="#FFFFFF"/><circle cx="135" cy="56" r="2.2" fill="#1F1F1F"/>
<path d="M144 58Q196 60 230 92Q192 82 146 76Z" fill="#F4C542"/>
<path d="M146 70Q190 76 222 86" stroke="#E0A92E" stroke-width="2"/>
<path d="M140 48Q176 26 222 48Q200 42 172 44Q156 46 146 56Z" fill="#E8612C"/>
<path d="M150 50Q176 38 206 44" stroke="#F28A4E" stroke-width="3" stroke-linecap="round"/>
'''
svg('ill_hornbill',240,200,hb)

# ---------- ULAR SANCA ----------
Y,YS,P='#C9A24A','#A8832F','#6E5426'
coil="M40 168C70 182 150 182 180 164C206 148 196 124 166 122C130 120 96 130 76 116C58 104 70 82 98 80C122 78 144 82 154 70C162 60 156 46 142 44"
sn=shadow(120,182,90)+leaves(36,184,1)+leaves(214,184,-1)
sn+=f'''<path d="{coil}" stroke="{YS}" stroke-width="26" stroke-linecap="round"/>
<path d="{coil}" stroke="{Y}" stroke-width="22" stroke-linecap="round"/>
<path d="{dashes(coil,10,14)}" stroke="{P}" stroke-width="10" stroke-linecap="round"/>
<path d="{dashes(coil,2,22,-6)}" stroke="#E7CF8A" stroke-width="3" stroke-linecap="round"/>
<ellipse cx="136" cy="38" rx="22" ry="15" fill="{Y}" transform="rotate(-20 136 38)"/>
<path d="M124 30c8-6 20-8 28-4" stroke="{P}" stroke-width="4" stroke-linecap="round"/>
<circle cx="146" cy="32" r="4" fill="#1F1F1F"/><circle cx="147.2" cy="30.8" r="1.3" fill="#FFFFFF"/>
<path d="M156 40l14 2-6 4M170 42l4 4" stroke="#CC3A6B" stroke-width="2.6" stroke-linecap="round"/>
'''
svg('ill_snake',240,200,sn)

# ---------- STATUS: TERKIRIM ----------
st=shadow(120,184,80)+leaves(52,184,1)+leaves(190,184,-1)
st+='''<rect x="74" y="26" width="92" height="156" rx="18" fill="#1E5631"/>
<rect x="82" y="40" width="76" height="128" rx="10" fill="#FFFFFF"/>
<rect x="104" y="31" width="32" height="4" rx="2" fill="#3E8A55"/>
<rect x="92" y="54" width="56" height="10" rx="5" fill="#EEF3CF"/>
<rect x="92" y="72" width="40" height="8" rx="4" fill="#F4F5F0"/>
<rect x="92" y="88" width="56" height="34" rx="8" fill="#FBE1EA"/>
<rect x="92" y="130" width="56" height="10" rx="5" fill="#CC3A6B"/>
<circle cx="166" cy="56" r="26" fill="#CC3A6B"/>
<path d="M154 56l8 8 16-16" stroke="#FFFFFF" stroke-width="6" stroke-linecap="round" stroke-linejoin="round"/>
<path d="M30 70l40-14-14 40-6-16Z" fill="#F28DB0"/>
<path d="M50 80l20-24" stroke="#FFFFFF" stroke-width="2"/>
<circle cx="200" cy="112" r="5" fill="#8CC084"/><circle cx="40" cy="120" r="4" fill="#F28DB0"/>
'''
svg('ill_sent',240,200,st)

# ---------- STATUS: SOS ----------
so=shadow(120,184,70)+leaves(56,184,1)+leaves(186,184,-1)
so+='''<path d="M120 22C150 22 172 46 172 76C172 116 120 160 120 160C120 160 68 116 68 76C68 46 90 22 120 22Z" fill="#C83E2B"/>
<circle cx="120" cy="76" r="26" fill="#FFFFFF"/>
<rect x="114" y="58" width="12" height="26" rx="6" fill="#C83E2B"/>
<circle cx="120" cy="94" r="6.5" fill="#C83E2B"/>
<path d="M44 60a90 90 0 0 0 0 40M30 50a110 110 0 0 0 0 60M196 60a90 90 0 0 1 0 40M210 50a110 110 0 0 1 0 60" stroke="#F28DB0" stroke-width="5" stroke-linecap="round"/>
<ellipse cx="120" cy="168" rx="24" ry="7" fill="#C83E2B" fill-opacity="0.25"/>
'''
svg('ill_sos',240,200,so)

# ---------- STATUS: KOSONG ----------
em=shadow(120,184,80)+leaves(40,184,1)+leaves(204,184,-1)
em+='''<rect x="70" y="34" width="100" height="140" rx="14" fill="#F7E6CF"/>
<rect x="96" y="24" width="48" height="20" rx="8" fill="#1E5631"/>
<rect x="88" y="62" width="64" height="8" rx="4" fill="#FFFFFF"/>
<rect x="88" y="80" width="48" height="8" rx="4" fill="#FFFFFF"/>
<rect x="88" y="98" width="56" height="8" rx="4" fill="#FFFFFF"/>
<circle cx="164" cy="128" r="26" fill="#FFFFFF" stroke="#CC3A6B" stroke-width="8"/>
<path d="M182 146l20 20" stroke="#CC3A6B" stroke-width="10" stroke-linecap="round"/>
<g fill="#8A9690"><ellipse cx="164" cy="134" rx="8" ry="6"/><ellipse cx="154" cy="122" rx="3" ry="4"/><ellipse cx="161" cy="118" rx="3" ry="4"/><ellipse cx="168" cy="118" rx="3" ry="4"/><ellipse cx="175" cy="122" rx="3" ry="4"/></g>
'''
svg('ill_empty',240,200,em)

# ---------- LOGO / IKON (512) ----------
paw='<ellipse cx="0" cy="22" rx="30" ry="25"/><ellipse cx="-36" cy="-14" rx="11" ry="15" transform="rotate(-22 -36 -14)"/><ellipse cx="-13" cy="-32" rx="11" ry="15"/><ellipse cx="13" cy="-32" rx="11" ry="15"/><ellipse cx="36" cy="-14" rx="11" ry="15" transform="rotate(22 36 -14)"/>'
ic=f'''<rect width="512" height="512" rx="112" fill="#1E5631"/>
<circle cx="420" cy="96" r="150" fill="#2E7044"/>
<path d="M96 420C80 360 96 300 140 268C150 330 136 384 96 420Z" fill="#3E8A55"/>
<path d="M410 440C450 400 470 350 460 300C418 340 404 390 410 440Z" fill="#8CC084"/>
<path d="M256 96C326 96 380 148 380 216C380 308 256 412 256 412C256 412 132 308 132 216C132 148 186 96 256 96Z" fill="#CC3A6B"/>
<path d="M256 96C326 96 380 148 380 216C380 238 372 262 360 286C340 210 300 150 256 132Z" fill="#E0638E"/>
<g transform="translate(256 214) scale(1.45)" fill="#FFFFFF">{paw}</g>
'''
svg('ic_siagasatwa_512',512,512,ic)
# Logo horizontal tanpa latar (untuk presentasi)
lg=f'''<path d="M60 8C88 8 110 30 110 58C110 96 60 138 60 138C60 138 10 96 10 58C10 30 32 8 60 8Z" fill="#CC3A6B"/>
<g transform="translate(60 60) scale(0.42)" fill="#FFFFFF">{paw}</g>
<text x="126" y="78" font-family="Poppins, Arial, sans-serif" font-weight="800" font-size="52" fill="#1E5631">SiagaSatwa</text>
<text x="128" y="108" font-family="Poppins, Arial, sans-serif" font-weight="600" font-size="15" letter-spacing="3" fill="#A82D58">CITIZEN SCIENCE</text>
'''
svg('logo_siagasatwa',440,146,lg)
print(sorted(os.listdir(OUT)))

fg=f'''<g transform="translate(54 54) scale(0.2) translate(-256 -254)">
<path d="M256 96C326 96 380 148 380 216C380 308 256 412 256 412C256 412 132 308 132 216C132 148 186 96 256 96Z" fill="#CC3A6B"/>
<path d="M256 96C326 96 380 148 380 216C380 238 372 262 360 286C340 210 300 150 256 132Z" fill="#E0638E"/>
<g transform="translate(256 214) scale(1.45)" fill="#FFFFFF">{paw}</g>
</g>
'''
svg('ic_launcher_foreground',108,108,fg)
