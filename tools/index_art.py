"""Build compact offline lookup tables from libretro-database/rdb and the bundled PNG indexes."""
import sys,re,gzip,msgpack,urllib.parse,unicodedata,collections,pathlib
root=pathlib.Path("src/main/assets")
systems=re.findall('"([^"]+)"',next(l for l in open('src/main/java/ArtIndex.java') if 'String[] systems=' in l))
def norm(n):
 return re.sub('[^a-z0-9]','',unicodedata.normalize('NFD',n.lower()))
for i,s in enumerate(systems):
 file=pathlib.Path(sys.argv[1])/(s+'.rdb')
 if not file.exists():file=file.with_name(str(i)+'.rdb')
 with open(file,'rb') as f:
  assert f.read(16).startswith(b'RARCHDB')
  entries=msgpack.Unpacker(f,raw=False,unicode_errors='replace')
  art=gzip.open(root/'box'/f'{i}.gz','rt').read()
  paths={norm(urllib.parse.unquote(p[:-4])):p for p in re.findall('href="([^"]+)"',art)}
  db=collections.defaultdict(set)
  for e in entries:
   if not e:break
   path=paths.get(norm(e.get('name','')))
   if not path:continue
   if i in [0,1,2,8,9,10,11,14] and e.get('crc'):
    db['C'+e['crc'].hex().upper()].add(path)
   if i==12 and e.get('serial'):
    db['D'+norm(e['serial'].decode('ascii','ignore')).upper()].add(path)
   if i in [5,6,7,13] and e.get('serial'):
    for key in re.findall(r'[A-Z]{4}[-_ ]?\d{5}|CTR-[A-Z]-[A-Z0-9]{4}',e['serial'].decode('ascii','ignore')):
     db['S'+norm(key).upper()].add(path)
   if i in [3,4] and e.get('serial'):
    for code in re.findall(r'(?:RVL|DOL)-([A-Z0-9]{4})-',e['serial'].decode('ascii','ignore')):db['G'+code].add(path)
 if i==15:
  import xml.etree.ElementTree as ET
  for _,g in ET.iterparse(sys.argv[2]):
   if g.tag!='game':continue
   title=paths.get(norm(g.findtext('description','')))
   if title:
    for rom in g.findall('rom'):
     if rom.get('crc') and int(rom.get('size'))>=1024:
      db["M"+rom.get('crc').upper()].add(title)
   g.clear()
 rows=[k+'\t'+next(iter(v))+'\n' for k,v in sorted(db.items()) if len(v)==1]
 if rows:(root/'identify'/f'{i}.gz').write_bytes(gzip.compress(''.join(rows).encode(),mtime=0))
 print(i,len(rows))
