# Recolours a texture made for one Create casing into another casing by mapping the two casing
# textures pixel by pixel (most frequent colour pairs) and nudging near colours by luminance.
# Usage: python3 recolor_casing.py <src_casing.png> <dst_casing.png> <texture.png> <out.png>
import sys
from collections import Counter, defaultdict
from PIL import Image
def build_map(src_casing, dst_casing):
    a=Image.open(src_casing).convert('RGBA'); b=Image.open(dst_casing).convert('RGBA')
    m=defaultdict(Counter)
    for x in range(a.width):
        for y in range(a.height):
            m[a.getpixel((x,y))][b.getpixel((x,y))]+=1
    return {k:v.most_common(1)[0][0] for k,v in m.items()}
def lum(p): return 0.299*p[0]+0.587*p[1]+0.114*p[2]
def recolor(img_path, cmap, out=None):
    im=Image.open(img_path).convert('RGBA'); out_im=im.copy()
    keys=list(cmap)
    for x in range(im.width):
        for y in range(im.height):
            p=im.getpixel((x,y))
            if p[3]==0: continue
            if p in cmap: out_im.putpixel((x,y),cmap[p]); continue
            # nearest source colour by RGB distance; only remap if close (casing-like), else keep
            k=min(keys,key=lambda k:sum((a-b)**2 for a,b in zip(k[:3],p[:3])))
            if sum((a-b)**2 for a,b in zip(k[:3],p[:3]))<300:
                q=cmap[k]; d=lum(p)-lum(k)
                out_im.putpixel((x,y),tuple(max(0,min(255,int(c+d))) for c in q[:3])+(p[3],))
    if out: out_im.save(out)
    return out_im
if __name__=='__main__':
    src_c,dst_c,img,out=sys.argv[1:5]
    recolor(img, build_map(src_c,dst_c), out)
