import re, os, hashlib, math

src_data = open('core/src/main/kotlin/com/stellarorion/strategy/data/GameData.kt').read()
colors = dict(re.findall(r'RaceId\.([A-Z_]+) to RaceTrait\(\s*[^)]*?colorHex = (0x[0-9A-Fa-f]+)', src_data, re.S))

RACES = ["TERRAN","MECHANOID","PSILON","KLACKON","SILICOID","DRACONIS","ZEEDIAN","ORION_SYNDICATE",
"SYLVARI","AETHERION","VESPERA","SOLARIX","MYKORRHIZA","KAELOR","IGNIS",
"CHRONOS_PRIME","AEGIS_BASTION","FERRUM_SWARM","VALHALLA_ENGINES","ARCHIVIST_ZERO","HELIOS_AUTOMATA",
"NEXIS_CYBORG","VALKYRIA_ORDER","SYNAPSE_HIVE","TACHYON_CORSAIRS","XENO_GRAFT","AURELIA_ARISTOCRACY","OBSIDIAN_WALKERS"]

def shade(rrggbb, f):
    r=int(rrggbb[0:2],16); g=int(rrggbb[2:4],16); b=int(rrggbb[4:6],16)
    return f"{max(0,min(255,int(r*f))):02X}{max(0,min(255,int(g*f))):02X}{max(0,min(255,int(b*f))):02X}"
def dot(x,y,r,c): return f'<path android:fillColor="{c}" android:pathData="M{x:.0f},{y-r:.0f} a{r:.0f},{r:.0f} 0 1,0 0.1,0 Z"/>'
def beam(x0,y0,x1,y1,c,w=3): return f'<path android:strokeColor="{c}" android:strokeWidth="{w}" android:strokeLineCap="round" android:pathData="M{x0:.0f},{y0:.0f} L{x1:.0f},{y1:.0f}"/>'
def tri(x,y,s,c,rot=0.0):
    pts=[f"{x+s*math.cos(rot+2*math.pi*k/3):.0f},{y+s*math.sin(rot+2*math.pi*k/3):.0f}" for k in range(3)]
    return '<path android:fillColor="'+c+'" android:pathData="M'+' L'.join(pts)+' Z"/>'
def diamond(x,y,s,c): return '<path android:fillColor="'+c+'" android:pathData="M'+f'{x:.0f},{y-s:.0f} L{x+s:.0f},{y:.0f} L{x:.0f},{y+s:.0f} L{x-s:.0f},{y:.0f}'+' Z"/>'
def chevron(x,y,s,c):
    return f'<path android:strokeColor="{c}" android:strokeWidth="{s/3:.1f}" android:strokeLineCap="round" android:pathData="M{x-s:.0f},{y+s*.5:.0f} L{x:.0f},{y-s*.5:.0f} L{x+s:.0f},{y+s*.5:.0f}"/>'
def glow_circle(cx,cy,r,c,layers=3):
    out=[]
    for i in range(layers,0,-1):
        out.append(f'<path android:strokeColor="#{int(90/i):02X}{c}" android:strokeWidth="{i*2.2:.1f}" android:pathData="M{cx:.0f},{cy-r:.0f} a{r:.0f},{r:.0f} 0 1,0 0.1,0 Z"/>')
    return out
def arc_ring(cx,cy,r,c,segs=4,w=5,gap=18):
    out=[]; span=360.0/segs
    for k in range(segs):
        a0=math.radians(k*span+gap/2); a1=math.radians((k+1)*span-gap/2)
        x0=cx+r*math.cos(a0); y0=cy+r*math.sin(a0); x1=cx+r*math.cos(a1); y1=cy+r*math.sin(a1)
        out.append(f'<path android:strokeColor="{c}" android:strokeWidth="{w}" android:strokeLineCap="round" android:pathData="M{x0:.0f},{y0:.0f} A{r:.0f},{r:.0f} 0 0 1 {x1:.0f},{y1:.0f}"/>')
    return out
def shard(x,y,s,c,rot=0.4):
    pts=[]
    for dx,dy in [(0,-s),(s*0.6,0),(0,s*1.3),(-s*0.6,0)]:
        pts.append(f"{x+dx*math.cos(rot)-dy*math.sin(rot):.0f},{y+dx*math.sin(rot)+dy*math.cos(rot):.0f}")
    return '<path android:fillColor="'+c+'" android:pathData="M'+' L'.join(pts)+' Z"/>'
def particles(cx,cy,n,rad,c,seed):
    out=[]; st=seed
    for k in range(n):
        st=(st*1103515245+12345)%(2**31)
        a=st%360*math.pi/180; rr=rad*((st>>8)%100)/100.0
        out.append(dot(cx+rr*math.cos(a),cy+rr*math.sin(a),1.5+(st>>16)%2,c))
    return out
def wings(x,y,span,col,glow):
    out=[]
    for sgn in (-1,1):
        out.append(f'<path android:fillColor="{col}" android:pathData="M{x:.0f},{y:.0f} C{x+sgn*span:.0f},{y-span*.8:.0f} {x+sgn*span*1.1:.0f},{y+span*.2:.0f} {x+sgn*span*.55:.0f},{y+span*.7:.0f} C{x+sgn*span*.3:.0f},{y+span*.4:.0f} {x+sgn*span*.15:.0f},{y+span*.2:.0f} {x:.0f},{y:.0f} Z"/>')
        out.append(beam(x,y,x+sgn*span*.5,y+span*.15,glow,2))
    return out
def tentacle(x,y,length,c,phase):
    x0=x+18*math.cos(phase); y0=y+18*math.sin(phase)
    mx=x+length*math.cos(phase)+16*math.sin(phase); my=y+length*math.sin(phase)-12*math.cos(phase)
    x1=x+length*1.25*math.cos(phase+0.5); y1=y+length*1.25*math.sin(phase+0.5)
    return f'<path android:strokeColor="{c}" android:strokeWidth="5" android:strokeLineCap="round" android:pathData="M{x0:.0f},{y0:.0f} Q{mx:.0f},{my:.0f} {x1:.0f},{y1:.0f}"/>'

def motif_layers(race,col,bright,G,GB,S):
    cx,cy=128.0,132.0; m=[]
    if race=="TERRAN":
        m+=glow_circle(cx,cy,26,col); m.append(dot(cx,cy,14,S))
        m+=arc_ring(cx,cy,52,G,segs=3,w=4)
        m+=[beam(cx-40,cy+52,cx-12,cy+52,GB,3),tri(cx+2,cy+52,12,S),beam(cx+16,cy+52,cx+44,cy+52,GB,3)]
    elif race=="MECHANOID":
        m+=glow_circle(cx,cy,54,col,layers=2)
        for gx in range(3):
            for gy in range(3): m.append(dot(cx-36+gx*36,cy-36+gy*36,6,GB))
        for gx in range(3):
            for gy in range(2):
                m.append(beam(cx-36+gx*36,cy-36+gy*36,cx-36+gx*36,cy+gy*36,"#88"+col,2))
                m.append(beam(cx-36+gx*36,cy-36+gy*36,cx-36+(gx+1)*36,cy-36+gy*36,"#88"+col,2))
        m.append(dot(cx,cy,10,S))
    elif race=="PSILON":
        m+=glow_circle(cx,cy,40,col,layers=2)
        m+=arc_ring(cx,cy,36,G,segs=2,w=8)
        for k in range(6):
            a=math.pi*k/5
            m.append(beam(cx-30*math.cos(a),cy-6-24*math.sin(a),cx+30*math.cos(a),cy-6-24*math.sin(a),"#99"+col,2))
        m.append(dot(cx,cy-10,8,S))
        m+=[chevron(cx-26,cy+40,14,GB),chevron(cx+26,cy+40,14,GB)]
    elif race=="KLACKON":
        for ox,oy,s in [(-32,-24,26),(24,-30,22),(30,22,24),(-26,28,20),(0,0,30)]:
            pts=[f"{cx+ox+s*math.cos(math.pi/3*i+math.pi/6):.0f},{cy+oy+s*math.sin(math.pi/3*i+math.pi/6):.0f}" for i in range(6)]
            m.append('<path android:fillColor="#88'+col+'" android:pathData="M'+' L'.join(pts)+' Z"/>')
            m.append('<path android:strokeColor="'+G+'" android:strokeWidth="2.5" android:pathData="M'+' L'.join(pts)+' Z"/>')
        m+=[tri(cx-18,cy-6,10,S,math.pi),tri(cx+18,cy-6,10,S,math.pi)]
    elif race=="SILICOID":
        for k,(ox,oy,s) in enumerate([(-30,-10,30),(26,-26,26),(20,30,32),(-24,34,24),(2,-4,36)]):
            m.append(shard(cx+ox,cy+oy,s,f"#{210-k*12:02X}{col}"))
        m+=glow_circle(cx,cy,20,col,layers=2)
    elif race=="DRACONIS":
        m+=wings(cx,cy-8,62,"#CC"+col,GB)
        m.append(diamond(cx,cy,16,S))
        m+=[tri(cx-10,cy+18,9,S,math.pi),tri(cx+10,cy+18,9,S,math.pi),tri(cx,cy+30,12,"#EE"+col)]
        m+=[beam(cx-14,cy+2,cx-6,cy+2,"#EEFFFFFF",3),beam(cx+6,cy+2,cx+14,cy+2,"#EEFFFFFF",3)]
    elif race=="ZEEDIAN":
        m+=glow_circle(cx,cy,30,col,layers=3)
        m.append(f'<path android:fillColor="#CC{col}" android:pathData="M{cx-46:.0f},{cy:.0f} Q{cx:.0f},{cy-38:.0f} {cx+46:.0f},{cy:.0f} Q{cx:.0f},{cy+38:.0f} {cx-46:.0f},{cy:.0f} Z"/>')
        m.append(dot(cx,cy,16,"#DD"+col)); m.append(dot(cx,cy,7,S))
        m+=arc_ring(cx,cy,58,G,segs=2,w=2)+arc_ring(cx,cy,46,G,segs=2,w=2)
    elif race=="ORION_SYNDICATE":
        for oy in [0,-12,-24]:
            m.append(beam(cx-42,cy+oy,cx+10,cy+oy,"#E6"+col,6))
            m.append(dot(cx+10,cy+oy,6,S))
        m+=[tri(cx+52,cy-10,20,GB,-math.pi/2),tri(cx+52,cy+14,20,G,-math.pi/2)]
        m+=[dot(cx-52,cy-40,5,S),dot(cx+30,cy-44,5,S)]
    elif race=="SYLVARI":
        m+=particles(cx,cy,16,64,"#CC"+col,7717)
        for x0,y0 in [(cx,cy+50),(cx-36,cy+20),(cx+36,cy+20)]:
            m.append(beam(x0,y0,cx,cy-10,"#88"+col,2.5))
        m.append(dot(cx,cy-10,12,S))
        m+=arc_ring(cx,cy-10,22,GB,segs=3,w=2)
    elif race=="AETHERION":
        m+=glow_circle(cx,cy-16,30,col,layers=3)
        m.append(dot(cx,cy-16,26,"#B3"+col))
        m.append(dot(cx-10,cy-22,5,S))
        m.append(dot(cx+10,cy-22,5,S))
        for k in range(5): m.append(tentacle(cx,cy,58,G,math.pi*0.55+k*0.5))
        st=991
        for k in range(6):
            st+=313
            m.append(dot(cx-60+(st%120),cy+40+(st>>3)%30,3,"#77"+col))
    elif race=="VESPERA":
        m+=wings(cx,cy-4,66,"#99"+col,"#66"+bright)
        m+=[beam(cx-26,cy+6,cx-6,cy+6,S,3),beam(cx+6,cy+6,cx+26,cy+6,S,3)]
        m.append(f'<path android:fillColor="#88{col}" android:pathData="M{cx-30:.0f},{cy+26:.0f} Q{cx:.0f},{cy+44:.0f} {cx+30:.0f},{cy+26:.0f} Z"/>')
    elif race=="SOLARIX":
        m+=glow_circle(cx,cy,30,col,layers=4)
        m.append(dot(cx,cy,18,S))
        for k in range(12):
            a=2*math.pi*k/12; rr2=58 if k%2==0 else 48
            m.append(beam(cx+34*math.cos(a),cy+34*math.sin(a),cx+rr2*math.cos(a),cy+rr2*math.sin(a),G,3))
    elif race=="MYKORRHIZA":
        nodes=[(cx,cy),(cx-52,cy-24),(cx-30,cy+36),(cx+34,cy-34),(cx+52,cy+16),(cx,cy-52),(cx-52,cy+28),(cx+44,cy+44)]
        for a,b in [(0,1),(0,2),(0,3),(0,5),(1,2),(3,4),(2,4),(5,3),(6,1),(7,4)]:
            m.append(beam(nodes[a][0],nodes[a][1],nodes[b][0],nodes[b][1],"#88"+col,2.5))
        for i,(nx,ny) in enumerate(nodes): m.append(dot(nx,ny,7 if i==0 else 5,S if i==0 else GB))
    elif race=="KAELOR":
        m+=glow_circle(cx,cy,40,"A5D8FF",layers=2)
        m+=[tri(cx-16,cy-10,10,S,math.pi),tri(cx+16,cy-10,10,S,math.pi)]
        m+=[diamond(cx,cy,18,GB),diamond(cx-34,cy+24,10,GB),diamond(cx+34,cy+24,10,GB),diamond(cx,cy+46,8,GB)]
        m+=[beam(cx-20,cy+2,cx-8,cy+2,S,2.5),beam(cx+8,cy+2,cx+20,cy+2,S,2.5)]
    elif race=="IGNIS":
        m+=glow_circle(cx,cy,26,"FF8C42",layers=3)
        for ox,oy,s in [(-30,20,30),(2,-6,44),(32,26,26)]:
            m.append(tri(cx+ox,cy+oy,s,"#EE"+col))
        m+=[beam(cx-40,cy+48,cx-8,cy+30,"#CC"+col,3),beam(cx+8,cy+34,cx+42,cy+50,"#CC"+col,3)]
        m.append(dot(cx+2,cy-16,8,S))
    elif race=="CHRONOS_PRIME":
        m+=arc_ring(cx,cy,52,G,segs=4,w=5)
        for k in range(12):
            a=2*math.pi*k/12
            m.append(beam(cx+44*math.cos(a),cy+44*math.sin(a),cx+50*math.cos(a),cy+50*math.sin(a),GB,2))
        m+=[beam(cx,cy,cx,cy-38,S,4),beam(cx,cy,cx+26,cy+10,S,4)]
        m.append(dot(cx,cy,6,S))
    elif race=="AEGIS_BASTION":
        m.append(f'<path android:fillColor="#AA{col}" android:pathData="M{cx:.0f},{cy-52:.0f} C{cx+44:.0f},{cy-34:.0f} {cx+44:.0f},{cy+16:.0f} {cx:.0f},{cy+52:.0f} C{cx-44:.0f},{cy+16:.0f} {cx-44:.0f},{cy-34:.0f} {cx:.0f},{cy-52:.0f} Z"/>')
        m+=glow_circle(cx,cy,18,col,layers=2)
        m.append(dot(cx,cy,9,S))
        m+=[chevron(cx,cy-16,18,GB),chevron(cx,cy+2,18,GB)]
    elif race=="FERRUM_SWARM":
        m+=particles(cx,cy,40,66,"#AA"+col,4242)
        m+=particles(cx,cy,20,40,GB,99)
        m+=glow_circle(cx,cy,14,col,layers=3)
        m.append(dot(cx,cy,7,S))
    elif race=="VALHALLA_ENGINES":
        m.append(beam(cx-64,cy,cx+40,cy,"#D9"+col,10))
        m.append(tri(cx+56,cy,20,G,-math.pi/2))
        m+=[beam(cx+30,cy-10,cx+70,cy-10,S,3),beam(cx+30,cy+10,cx+70,cy+10,S,3)]
        m+=arc_ring(cx,cy,44,"#66"+col,segs=2,w=2)
    elif race=="ARCHIVIST_ZERO":
        for oy in [36,22,8,-6]:
            m.append(beam(cx-40,cy+oy,cx+40,cy+oy,GB,8))
        for k in range(4): m.append(dot(cx-30+k*20,cy-20,4,S))
        m.append(beam(cx-40,cy-32,cx+40,cy-32,S,2))
    elif race=="HELIOS_AUTOMATA":
        m+=glow_circle(cx,cy,22,"FFD166",layers=3)
        m.append(dot(cx,cy,18,S))
        m+=arc_ring(cx,cy,44,G,segs=6,w=6)+arc_ring(cx,cy,58,"#88"+col,segs=3,w=3)
    elif race=="NEXIS_CYBORG":
        nodes=[(cx,cy-20),(cx-44,cy),(cx+44,cy),(cx-26,cy+34),(cx+26,cy+34),(cx,cy+46)]
        for a,b in [(0,1),(0,2),(0,3),(0,4),(3,4),(3,5),(4,5)]:
            m.append(beam(nodes[a][0],nodes[a][1],nodes[b][0],nodes[b][1],"#88"+col,2.5))
        for i,(nx,ny) in enumerate(nodes):
            m+=glow_circle(nx,ny,9 if i==0 else 6,col,layers=1)
            m.append(dot(nx,ny,4,S))
    elif race=="VALKYRIA_ORDER":
        m.append(f'<path android:fillColor="#AA{col}" android:pathData="M{cx:.0f},{cy-48:.0f} L{cx+40:.0f},{cy-30:.0f} L{cx+40:.0f},{cy+8:.0f} Q{cx:.0f},{cy+56:.0f} {cx-40:.0f},{cy+8:.0f} L{cx-40:.0f},{cy-30:.0f} Z"/>')
        m+=[beam(cx,cy-34,cx,cy+26,S,5),beam(cx-22,cy-12,cx+22,cy-12,S,5)]
        m+=[chevron(cx,cy+18,20,GB)]
    elif race=="SYNAPSE_HIVE":
        m+=arc_ring(cx,cy,30,G,segs=3,w=4)
        m+=[chevron(cx,cy-6,26,GB),chevron(cx,cy+14,26,GB)]
        m+=particles(cx,cy+34,10,22,GB,555)
        m.append(dot(cx,cy+34,6,S))
    elif race=="TACHYON_CORSAIRS":
        m+=[tri(cx,cy-30,40,"#B3"+col,math.pi),tri(cx,cy-30,26,"#E6"+col,math.pi)]
        for k in range(3):
            y=cy+8+k*12
            m.append(beam(cx-52+k*8,y,cx-20+k*8,y,"#77FFFFFF",2))
            m.append(beam(cx+20-k*8,y,cx+52-k*8,y,"#77FFFFFF",2))
        m.append(dot(cx,cy-36,5,S))
    elif race=="XENO_GRAFT":
        m+=glow_circle(cx,cy+8,20,col,layers=2)
        m.append(dot(cx,cy+8,15,"#CC"+col))
        for sgn in (-1,1):
            m.append(f'<path android:strokeColor="{GB}" android:strokeWidth="5" android:pathData="M{cx+sgn*14:.0f},{cy+2:.0f} C{cx+sgn*38:.0f},{cy-18:.0f} {cx+sgn*44:.0f},{cy-44:.0f} {cx+sgn*30:.0f},{cy-54:.0f}"/>')
        m+=[dot(cx+30,cy-54,5,S),dot(cx-30,cy-54,5,S)]
    elif race=="AURELIA_ARISTOCRACY":
        m+=[tri(cx-34,cy-18,22,G,-math.pi/2),tri(cx,cy-34,26,G,-math.pi/2),tri(cx+34,cy-18,22,G,-math.pi/2)]
        m.append(beam(cx-44,cy,cx+44,cy,S,3))
        m+=arc_ring(cx,cy+16,22,GB,segs=4,w=3)
        m.append(dot(cx,cy-44,6,S))
    elif race=="OBSIDIAN_WALKERS":
        m.append(f'<path android:fillColor="#CC{col}" android:pathData="M{cx:.0f},{cy-56:.0f} L{cx+26:.0f},{cy+52:.0f} L{cx-26:.0f},{cy+52:.0f} Z"/>')
        m.append(f'<path android:fillColor="#B3000000" android:pathData="M{cx:.0f},{cy-30:.0f} L{cx+44:.0f},{cy+52:.0f} L{cx-44:.0f},{cy+52:.0f} Z"/>')
        m.append(dot(cx,cy-34,4,S))
        m+=arc_ring(cx,cy,40,"#55FFFFFF",segs=2,w=2)
    else:
        m+=glow_circle(cx,cy,30,col); m.append(dot(cx,cy,12,S))
        m+=arc_ring(cx,cy,50,G,segs=3,w=4)
    return m

count=0
for race in RACES:
    col=colors[race][4:]
    bright=shade(col,1.45); darker=shade(col,0.16); dark=shade(col,0.35)
    G="#CC"+col; GB="#AA"+bright; S="#FF"+bright
    m="\n        ".join(motif_layers(race,col,bright,G,GB,S))
    h=int(hashlib.md5((race+"stars").encode()).hexdigest(),16); st=h; stars=[]
    for k in range(12):
        st=(st*1103515245+12345)%(2**31)
        stars.append(f'<path android:fillColor="#55FFFFFF" android:pathData="M{st%256},{(st>>8)%256} a{1+(st>>16)%2},{1+(st>>16)%2} 0 1,0 0.1,0 Z"/>')
    xml=f'''<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="128dp" android:height="128dp"
    android:viewportWidth="256" android:viewportHeight="256">
    <!-- {race}: lore-matched sci-fi portrait -->
    <path android:fillColor="#FF{darker}" android:pathData="M0,0 h256 v256 h-256 Z"/>
    <path android:fillColor="#B3{dark}" android:pathData="M128,10 a118,118 0 1,0 0.1,0 Z"/>
        {chr(10).join(stars)}
        {m}
</vector>'''
    open(os.path.join('app/src/main/res/drawable', f'race_{race.lower()}_portrait.xml'),'w').write(xml)
    count+=1
print('v2 written:', count)
