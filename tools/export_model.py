# Uso: python export_model.py <modelo_com_animacoes.fbx> <saida.bin> [altura_em_blocos]
#   ex: python export_model.py Christal_All_animation.fbx ../src/main/resources/assets/onesie/models/entity/crystal.bin
import sys, struct, glob, os, math
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import numpy as np, fbx

if len(sys.argv) < 3:
    sys.exit(__doc__)
SRC = sys.argv[1]
OUT_BIN = sys.argv[2]
OUT = os.path.dirname(os.path.abspath(OUT_BIN))
HEIGHT = float(sys.argv[3]) if len(sys.argv) > 3 else 1.8   # altura final do modelo em blocos
FPS = 30
KT = 46186158000.0    # ticks por segundo do FBX
ANIMS = {'Idle_3':('idle',True),'Walking':('walk',True),'Running':('run',True),'Punch_Combo_1':('attack',False)}

roots = fbx.read(SRC)
ob = [n for n in roots if n.name=='Objects'][0]
cn = [n for n in roots if n.name=='Connections'][0]
byid = {c.props[0]: c for c in ob.children if c.props and isinstance(c.props[0],int)}
def nm(n): return n.props[1].split('\x00')[0]
def P70(n):
    out={}
    for c in n.children:
        if c.name=='Properties70':
            for p in c.children: out[p.props[0]]=p.props[4:]
    return out
def kid(n,name): return [c for c in n.children if c.name==name]

conns=[c.props for c in kid(cn,'C')]
parent_of={}   # model child -> model parent
cl_to_skin={}; bone_to_cluster={}
curve_to_node={}; node_to_model={}
for t in conns:
    k=t[0]; ch=t[1]; pa=t[2]
    a=byid.get(ch); b=byid.get(pa)
    if a is None or b is None: continue
    if a.name=='Model' and b.name=='Model': parent_of[ch]=pa
    if a.name=='Model' and b.name=='Deformer': bone_to_cluster[ch]=pa
    if a.name=='AnimationCurve' and b.name=='AnimationCurveNode': curve_to_node.setdefault(pa,{})[t[3]]=ch
    if a.name=='AnimationCurveNode' and b.name=='Model': node_to_model[ch]=(pa,t[3])
    if a.name=='AnimationCurveNode' and b.name=='AnimationLayer': pass

models={i:n for i,n in byid.items() if n.name=='Model'}
static={}
for i,m in models.items():
    p=P70(m)
    static[i]={'T':np.array(p.get('Lcl Translation',[0,0,0]),float),
               'R':np.array(p.get('Lcl Rotation',[0,0,0]),float),
               'S':np.array(p.get('Lcl Scaling',[1,1,1]),float),
               'Pre':np.array(p.get('PreRotation',[0,0,0]),float)}
    for bad in ('RotationPivot','RotationOffset','ScalingPivot','ScalingOffset','PostRotation'):
        if bad in p and any(p[bad]): print('AVISO: propriedade nao suportada',nm(m),bad,p[bad])

def rot(e):
    x,y,z=np.radians(e)
    cx,sx,cy,sy,cz,sz=math.cos(x),math.sin(x),math.cos(y),math.sin(y),math.cos(z),math.sin(z)
    Rx=np.array([[1,0,0],[0,cx,-sx],[0,sx,cx]]);Ry=np.array([[cy,0,sy],[0,1,0],[-sy,0,cy]]);Rz=np.array([[cz,-sz,0],[sz,cz,0],[0,0,1]])
    return Rz@Ry@Rx          # ordem XYZ do FBX
def local(i,T,R,S):
    M=np.eye(4); M[:3,:3]=rot(static[i]['Pre'])@rot(R)@np.diag(S); M[:3,3]=T; return M
order=[]
def glob_of(i,vals,cache):
    if i in cache: return cache[i]
    T,R,S=vals.get(i,(static[i]['T'],static[i]['R'],static[i]['S']))
    L=local(i,T,R,S)
    g=L if i not in parent_of else glob_of(parent_of[i],vals,cache)@L
    cache[i]=g; return g

# ---- geometria + skin
geo=[c for c in ob.children if c.name=='Geometry'][0]
V=fbx.arr(kid(geo,'Vertices')[0].props[0]).reshape(-1,3)
pvi=fbx.arr(kid(geo,'PolygonVertexIndex')[0].props[0])
def layer(name,dname,iname):
    L=kid(geo,name)[0]
    mapping=kid(L,'MappingInformationType')[0].props[0]
    ref=kid(L,'ReferenceInformationType')[0].props[0]
    d=fbx.arr(kid(L,dname)[0].props[0]); ii=fbx.arr(kid(L,iname)[0].props[0]) if ref=='IndexToDirect' else None
    return mapping,d,ii
nmap,Nd,Ni=layer('LayerElementNormal','Normals','NormalsIndex')
umap,Ud,Ui=layer('LayerElementUV','UV','UVIndex')
Nd=Nd.reshape(-1,3); Ud=Ud.reshape(-1,2)
polys=[];cur=[]
for k,v in enumerate(pvi):
    if v<0: cur.append((k,~v)); polys.append(cur); cur=[]
    else: cur.append((k,v))
print('poligonos',len(polys),'lados:',sorted(set(len(p) for p in polys)))
def pick(mapping,data,idx,k,v):
    j = k if mapping=='ByPolygonVertex' else v
    if idx is not None: j=idx[j]
    return data[j]
uniq={};verts=[];tris=[]
for p in polys:
    ids=[]
    for k,v in p:
        n=pick(nmap,Nd,Ni,k,v); u=pick(umap,Ud,Ui,k,v)
        key=(v,round(float(u[0]),6),round(float(u[1]),6),tuple(np.round(n,3)))
        if key not in uniq: uniq[key]=len(verts); verts.append((v,u,n))
        ids.append(uniq[key])
    for a in range(1,len(ids)-1): tris.append((ids[0],ids[a],ids[a+1]))
print('vertices finais',len(verts),'triangulos',len(tris))

skin=[c for c in ob.children if c.name=='Deformer' and c.props[2]=='Skin'][0]
clusters=[(cid,byid[cid]) for cid,pa in [(t[1],t[2]) for t in conns] if byid.get(cid) is not None and byid[cid].name=='Deformer' and byid[cid].props[2]=='Cluster' and pa==skin.props[0]]
cluster_bone={c:b for b,c in bone_to_cluster.items()}
bones=[];TL=[];MT=None
infl=[[] for _ in V]
for bi,(cid,c) in enumerate(clusters):
    bid=cluster_bone[cid]; bones.append(bid)
    TL.append(fbx.arr(kid(c,'TransformLink')[0].props[0]).reshape(4,4).T)
    if MT is None: MT=fbx.arr(kid(c,'Transform')[0].props[0]).reshape(4,4).T
    ix=kid(c,'Indexes'); 
    if not ix: continue
    for vi,w in zip(fbx.arr(ix[0].props[0]),fbx.arr(kid(c,'Weights')[0].props[0])): infl[vi].append((bi,float(w)))
bnames=[nm(models[b]) for b in bones]
print('ossos',len(bones),bnames[:3])
# confere pose de bind: avaliar esqueleto estatico e comparar com TransformLink
cache={}
err=max(np.abs(glob_of(b,{},cache)-TL[i]).max() for i,b in enumerate(bones))
print('erro max bind vs TransformLink:',err)
hips=bnames.index('mixamorig:Hips')

# ---- escala: cm do arquivo -> blocos (altura HEIGHT)
# MT (Transform do cluster) vem com escala x100 incoerente com TransformLink (metros); a malha crua ja esta em metros alinhada ao esqueleto
Vw=np.array([V[v] for v,_,_ in verts]); 
Nw=np.array([n for _,_,n in verts]);Nw/=np.linalg.norm(Nw,axis=1)[:,None]
H=Vw[:,1].max()-Vw[:,1].min(); SC=HEIGHT/H
print('altura bind (unid. mundo):',H,'min y',Vw[:,1].min(),'scale',SC)
miny=Vw[:,1].min()
bind_hips=TL[hips][:3,3].copy()
lfoot=bnames.index('mixamorig:LeftFoot'); rfoot=bnames.index('mixamorig:RightFoot')
def estimate_stride(feet, dur):
    """Passada (blocos por ciclo) a partir da velocidade com que o pe apoiado desliza para tras em relacao ao corpo."""
    speeds=[]
    for k in range(2):
        P=feet[:,k,:]                       # (frames,3) em blocos
        y=P[:,1]; lim=y.min()+0.25*(y.max()-y.min())
        dt=dur/(len(P)-1)
        for f in range(len(P)-1):
            if y[f]<=lim and y[f+1]<=lim:
                speeds.append(math.hypot(P[f+1,0]-P[f,0],P[f+1,2]-P[f,2])/dt)
    return float(np.median(speeds))*dur if speeds else 0.0
Sc=np.diag([SC,SC,SC,1.0])
def shift_bind(M): return M
# vertices em pose de bind, ja em blocos, pes em y=0
Vout=(Vw-np.array([bind_hips[0],miny,bind_hips[2]]))*SC
# Matriz de pele: Sc * Tr(-pivot) ... aplicada sobre posicao bind em coordenadas de mundo
off=np.eye(4);off[:3,3]=[-bind_hips[0],-miny,-bind_hips[2]]
Binv=[np.linalg.inv(t) for t in TL]

def curve_vals(nodeid):
    d={}
    for ax,cid in curve_to_node.get(nodeid,{}).items():
        c=byid[cid]; kt=fbx.arr(kid(c,'KeyTime')[0].props[0])/KT; kv=fbx.arr(kid(c,'KeyValueFloat')[0].props[0])
        d[ax[-1]]=(kt,kv)
    return d
stacks={}
for t in conns:
    a=byid.get(t[1]);b=byid.get(t[2])
    if a is not None and b is not None and a.name=='AnimationLayer' and b.name=='AnimationStack': stacks.setdefault(t[2],[]).append(t[1])
layer_nodes={}
for t in conns:
    a=byid.get(t[1]);b=byid.get(t[2])
    if a is not None and b is not None and a.name=='AnimationCurveNode' and b.name=='AnimationLayer': layer_nodes.setdefault(t[2],[]).append(t[1])
def stop_of(stack):
    for p in kid(kid(stack,'Properties70')[0],'P'):
        if p.props[0]=='LocalStop': return p.props[4]/KT
anims=[]
for sid,s in [(i,n) for i,n in byid.items() if n.name=='AnimationStack']:
    raw=nm(s)
    if raw not in ANIMS: continue
    name,loop=ANIMS[raw]; dur=stop_of(s)
    chans={}   # model -> {'T':{},'R':{},'S':{}}
    for lid in stacks[sid]:
        for cnid in layer_nodes[lid]:
            for mid,prop in ([node_to_model[cnid]] if cnid in node_to_model else []):
                key={'Lcl Translation':'T','Lcl Rotation':'R','Lcl Scaling':'S'}[prop]
                chans.setdefault(mid,{})[key]=curve_vals(cnid)
    nf=int(round(dur*FPS))+1
    hp0=hpN=None
    feet=np.zeros((nf,2,3))
    frames=np.zeros((nf,len(bones),3,4),np.float32)
    for f in range(nf):
        t=f/FPS; vals={}
        for mid,ch in chans.items():
            T,R,S=static[mid]['T'].copy(),static[mid]['R'].copy(),static[mid]['S'].copy()
            for key,arrv in (('T',T),('R',R),('S',S)):
                for ax,(kt,kv) in ch.get(key,{}).items():
                    arrv['XYZ'.index(ax)]=np.interp(t,kt,kv)
            vals[mid]=(T,R,S)
        cache={}
        G=[glob_of(b,vals,cache) for b in bones]
        hp=G[hips][:3,3]
        feet[f,0]=G[lfoot][:3,3]*SC; feet[f,1]=G[rfoot][:3,3]*SC
        if f==0: hp0=hp.copy()
        hpN=hp.copy()
        root=np.eye(4); root[0,3]=-(hp[0]-bind_hips[0]); root[2,3]=-(hp[2]-bind_hips[2])  # remove deslocamento (in-place)
        for i in range(len(bones)):
            M=Sc@off@root@G[i]@Binv[i]@np.linalg.inv(off)@np.linalg.inv(Sc)  # em blocos, relativo ao bind
            frames[f,i]=M[:3,:]
    stride=round(estimate_stride(feet,dur),3) if name in ('walk','run') else 0.0   # blocos por ciclo, medido pelos pes; se ainda patinar, ajuste aqui
    print('   stride (blocos/ciclo): %.3f  -> velocidade %.2f blocos/s'%(stride,stride/dur if dur else 0))
    anims.append((name,loop,dur,frames,stride))
    print('anim',raw,'->',name,'dur %.2fs'%dur,'frames',nf,'loop',loop)

# pesos top-4
bidx=np.zeros((len(verts),4),np.uint8); bw=np.zeros((len(verts),4),np.float32)
for k,(v,_,_) in enumerate(verts):
    L=sorted(infl[v],key=lambda x:-x[1])[:4]
    tot=sum(w for _,w in L) or 1
    for j,(b,w) in enumerate(L): bidx[k,j]=b; bw[k,j]=w/tot
uv=np.array([(u[0],1-u[1]) for _,u,_ in verts],np.float32)
os.makedirs(OUT,exist_ok=True)
with open(OUT_BIN,'wb') as f:
    w=lambda fmt,*a: f.write(struct.pack('>'+fmt,*a))
    w('i',0x4F4E5331); w('i',len(bones)); w('i',len(verts)); w('i',len(tris)*3)
    for k in range(len(verts)):
        w('8f',*Vout[k],*Nw[k],*uv[k])
        f.write(bytes(bidx[k])); w('4f',*bw[k])
    for t in tris: w('3i',*t)
    w('i',len(anims))
    for name,loop,dur,fr,stride in anims:
        nb=name.encode(); w('H',len(nb)); f.write(nb); w('?',loop); w('f',FPS); w('f',stride); w('i',fr.shape[0])
        f.write(fr.astype('>f4').tobytes())
print(os.path.basename(OUT_BIN),os.path.getsize(OUT_BIN)//1024,'KB')
np.savez(os.path.splitext(OUT_BIN)[0]+'_debug.npz',V=Vout,N=Nw,uv=uv,bidx=bidx,bw=bw,tris=np.array(tris),**{a[0]:a[3] for a in anims})
print('BONES',bnames)
