import re, os
BASE=os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'svg')
def inner(name):
    s=open(os.path.join(BASE, name + '.svg')).read()
    return re.sub(r'^<svg[^>]*>\n|</svg>\s*$','',s)
def place(name,x,y,w,flip=False):
    h=w*200/240
    t=f' transform="translate({x+w} {y}) scale(-1 1)"' if flip else f' transform="translate({x} {y})"'
    return f'<g{t}><svg width="{w}" height="{h:.1f}" viewBox="0 0 240 200" fill="none">{inner(name)}</svg></g>\n'
def scene(text):
    b='''<rect width="390" height="844" fill="#1E5631"/>
<circle cx="330" cy="120" r="150" fill="#2E7044"/>
<circle cx="40" cy="700" r="190" fill="#2E7044"/>
<circle cx="360" cy="660" r="110" fill="#2A6840"/>
<g fill="#F28DB0"><circle cx="40" cy="250" r="5"/><circle cx="360" cy="470" r="6"/><circle cx="200" cy="40" r="4"/><circle cx="250" cy="540" r="4"/></g>
'''
    b+=place('ill_hornbill',180,40,220)
    b+=place('ill_monkey',-10,20,190)
    if text:
        b+='''<text x="195" y="300" text-anchor="middle" font-family="Poppins, Arial, sans-serif" font-weight="600" font-size="12" letter-spacing="2.4" fill="#FBE1EA">CITIZEN SCIENCE</text>
<text x="195" y="368" text-anchor="middle" font-family="Poppins, Arial, sans-serif" font-weight="800" font-size="60" fill="#FFFFFF">Siaga</text>
<text x="195" y="428" text-anchor="middle" font-family="Poppins, Arial, sans-serif" font-weight="800" font-size="60" fill="#FFFFFF">Satwa</text>
<text x="195" y="466" text-anchor="middle" font-family="Poppins, Arial, sans-serif" font-weight="500" font-size="15" fill="#FFFFFF">Lapor satwa liar di sekitarmu,</text>
<text x="195" y="488" text-anchor="middle" font-family="Poppins, Arial, sans-serif" font-weight="500" font-size="15" fill="#FFFFFF">lindungi warga dan hutan.</text>
'''
    b+=place('ill_elephant',-30,520,250)
    b+=place('ill_tiger',200,560,200,flip=True)
    return f'<svg xmlns="http://www.w3.org/2000/svg" width="390" height="844" viewBox="0 0 390 844">\n{b}</svg>\n'
open(os.path.join(BASE, 'splash_scene.svg'),'w').write(scene(True))
open(os.path.join(BASE, 'splash_background.svg'),'w').write(scene(False))
