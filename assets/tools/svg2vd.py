import re, sys, xml.etree.ElementTree as ET
NS='{http://www.w3.org/2000/svg}'
def num(v,d=0.0): return float(v) if v not in (None,'') else d
def fmt(x): return ('%.2f'%x).rstrip('0').rstrip('.')
def circle(cx,cy,rx,ry):
    return f"M{fmt(cx-rx)},{fmt(cy)}a{fmt(rx)},{fmt(ry)} 0,1 0,{fmt(2*rx)},0a{fmt(rx)},{fmt(ry)} 0,1 0,{fmt(-2*rx)},0Z"
def rrect(x,y,w,h,r):
    r=min(r,w/2,h/2)
    if r<=0: return f"M{fmt(x)},{fmt(y)}h{fmt(w)}v{fmt(h)}h{fmt(-w)}Z"
    return (f"M{fmt(x+r)},{fmt(y)}h{fmt(w-2*r)}a{fmt(r)},{fmt(r)} 0,0 1,{fmt(r)},{fmt(r)}v{fmt(h-2*r)}"
            f"a{fmt(r)},{fmt(r)} 0,0 1,{fmt(-r)},{fmt(r)}h{fmt(-(w-2*r))}a{fmt(r)},{fmt(r)} 0,0 1,{fmt(-r)},{fmt(-r)}"
            f"v{fmt(-(h-2*r))}a{fmt(r)},{fmt(r)} 0,0 1,{fmt(r)},{fmt(-r)}Z")
def color(c):
    if not c or c=='none': return None
    c=c.strip()
    if re.fullmatch(r'#[0-9A-Fa-f]{3}',c): c='#'+''.join(ch*2 for ch in c[1:])
    return c.upper()
def parse_transform(t):
    """Kembalikan daftar grup bersarang (luar→dalam) dari string transform SVG."""
    groups=[]
    for fn,args in re.findall(r'(\w+)\(([^)]*)\)',t or ''):
        a=[float(x) for x in re.split(r'[ ,]+',args.strip()) if x]
        if fn=='translate': groups.append({'translateX':a[0],'translateY':a[1] if len(a)>1 else 0})
        elif fn=='scale': groups.append({'scaleX':a[0],'scaleY':a[1] if len(a)>1 else a[0]})
        elif fn=='rotate': groups.append({'rotation':a[0],'pivotX':a[1] if len(a)>1 else 0,'pivotY':a[2] if len(a)>2 else 0})
    return groups
def attrs_inherit(el,parent):
    a=dict(parent)
    for k in ('fill','fill-opacity','stroke','stroke-width','stroke-linecap','stroke-linejoin','opacity','stroke-opacity'):
        if el.get(k) is not None: a[k]=el.get(k)
    return a
def emit_path(d,a,ind):
    fill=color(a.get('fill','#000000'))
    stroke=color(a.get('stroke'))
    op=num(a.get('opacity'),1)
    s=f'{ind}<path android:pathData="{d}"'
    s+=f' android:fillColor="{fill or "#00000000"}"'
    fo=num(a.get('fill-opacity'),1)*op
    if fill and fo<1: s+=f' android:fillAlpha="{fmt(fo)}"'
    if stroke:
        s+=f' android:strokeColor="{stroke}" android:strokeWidth="{fmt(num(a.get("stroke-width"),1))}"'
        cap=a.get('stroke-linecap'); join=a.get('stroke-linejoin')
        if cap in ('round','square'): s+=f' android:strokeLineCap="{cap}"'
        if join in ('round','bevel'): s+=f' android:strokeLineJoin="{join}"'
        so=num(a.get('stroke-opacity'),1)*op
        if so<1: s+=f' android:strokeAlpha="{fmt(so)}"'
    return s+'/>\n'
def walk(el,a,ind,out):
    tag=el.tag.replace(NS,'')
    groups=parse_transform(el.get('transform'))
    for g in groups:
        out.append(ind+'<group '+' '.join(f'android:{k}="{fmt(v)}"' for k,v in g.items())+'>\n'); ind+='  '
    a=attrs_inherit(el,a)
    if tag in ('svg','g'):
        for c in el: walk(c,a,ind,out)
    elif tag=='path': out.append(emit_path(el.get('d'),a,ind))
    elif tag=='circle':
        r=num(el.get('r')); out.append(emit_path(circle(num(el.get('cx')),num(el.get('cy')),r,r),a,ind))
    elif tag=='ellipse':
        out.append(emit_path(circle(num(el.get('cx')),num(el.get('cy')),num(el.get('rx')),num(el.get('ry'))),a,ind))
    elif tag=='rect':
        out.append(emit_path(rrect(num(el.get('x')),num(el.get('y')),num(el.get('width')),num(el.get('height')),num(el.get('rx'))),a,ind))
    elif tag=='text':
        sys.stderr.write('  peringatan: <text> dilewati\n')
    for _ in groups:
        ind=ind[:-2]; out.append(ind+'</group>\n')
def convert(src,dst,dp_w=None):
    root=ET.parse(src).getroot()
    vb=[float(x) for x in root.get('viewBox').split()]
    w,h=vb[2],vb[3]; dw=dp_w or w; dh=dw*h/w
    out=[]
    walk(root,{'fill':root.get('fill','#000000')},'  ',out)
    body=''.join(out)
    if vb[0] or vb[1]: body=f'  <group android:translateX="{fmt(-vb[0])}" android:translateY="{fmt(-vb[1])}">\n{body}  </group>\n'
    open(dst,'w').write(f'''<?xml version="1.0" encoding="utf-8"?>
<!-- Dibuat otomatis dari assets/svg/{src.split('/')[-1]} -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="{fmt(dw)}dp" android:height="{fmt(dh)}dp"
    android:viewportWidth="{fmt(w)}" android:viewportHeight="{fmt(h)}">
{body}</vector>
''')
if __name__=='__main__':
    import os
    BASE=os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
    for n in ['ill_elephant','ill_tiger','ill_monkey','ill_hornbill','ill_snake','ill_sent','ill_sos','ill_empty']:
        convert(f'{BASE}/svg/{n}.svg',f'{BASE}/android/drawable/{n}.xml',160)
    convert(f'{BASE}/svg/ic_launcher_foreground.svg',f'{BASE}/android/drawable/ic_launcher_foreground.xml',108)
    print('ok')
