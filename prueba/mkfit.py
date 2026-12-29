import struct
def fit(pts,hr=True):
    # pts: [lat,lon,alt,ms,bpm]
    b=bytearray();sc=lambda d:int(d*2**31/180)
    b+=struct.pack('<BBBHB',0x40,0,0,0,2)+bytes([0,1,0, 1,2,0x84])+struct.pack('<BBH',0,4,1)
    b+=struct.pack('<BBBHB',0x41,0,0,20,5)+bytes([253,4,0x86, 0,4,0x85, 1,4,0x85, 78,4,0x86, 3,1,2])
    for la,lo,al,t,h in pts:
        b+=struct.pack('<BIiiIB',1,int(t/1000)-631065600,0x7fffffff if la is None else sc(la),0x7fffffff if lo is None else sc(lo),int((al+500)*5),h or 255)
    head=struct.pack('<BBHI4s',12,0x20,2100,len(b),b'.FIT');return head+bytes(b)+b'\0\0'
