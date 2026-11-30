import struct, zlib, sys
class N:
    __slots__=('name','props','children')
def read(path):
    d=open(path,'rb').read()
    ver=struct.unpack_from('<I',d,23)[0]
    big=ver>=7500
    pos=27
    def node(pos):
        if big:
            end,np,pl,nl=struct.unpack_from('<QQQB',d,pos); pos+=25
        else:
            end,np,pl,nl=struct.unpack_from('<IIIB',d,pos); pos+=13
        if end==0: return None,pos
        n=N(); n.name=d[pos:pos+nl].decode(); pos+=nl
        props=[]
        for _ in range(np):
            t=chr(d[pos]); pos+=1
            if t in 'YCIFDL':
                f={'Y':'<h','C':'<?','I':'<i','F':'<f','D':'<d','L':'<q'}[t]
                props.append(struct.unpack_from(f,d,pos)[0]); pos+=struct.calcsize(f)
            elif t in 'fdilb':
                ln,enc,cl=struct.unpack_from('<III',d,pos); pos+=12
                raw=d[pos:pos+cl]; pos+=cl
                if enc: raw=zlib.decompress(raw)
                props.append((t,raw))
            elif t in 'SR':
                ln=struct.unpack_from('<I',d,pos)[0]; pos+=4
                raw=d[pos:pos+ln]; pos+=ln
                props.append(raw.decode('latin1') if t=='S' else raw)
        n.props=props; n.children=[]
        while pos<end:
            c,pos=node(pos)
            if c is None: break
            n.children.append(c)
        return n,end
    roots=[]
    while pos<len(d)-200:
        n,pos=node(pos)
        if n is None: break
        roots.append(n)
    return roots
def arr(p):
    import numpy as np
    t,raw=p
    return np.frombuffer(raw,dtype={'f':'<f4','d':'<f8','i':'<i4','l':'<i8','b':'?'}[t])
