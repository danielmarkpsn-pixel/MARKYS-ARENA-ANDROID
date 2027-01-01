"""Generate unique header fallbacks, reusing existing exact CRC catalog entries."""
import gzip,re,sys,zipfile,collections,urllib.parse
from pathlib import Path
from xml.etree import ElementTree as XML
source=Path(sys.argv[1])
def read(name,asset):
    with zipfile.ZipFile(source/name) as archive:
        return archive.read('assets/'+asset)
def norm(title):
    return re.sub('[^a-z0-9]','',title.split(' (')[0].lower())
for system in (14,2):
    path=Path('src/main/assets/identify/%s.gz'%system)
    links=dict(line.split('\t',1) for line in gzip.decompress(path.read_bytes()).decode().splitlines() if not line.startswith('H'))
    candidates=collections.defaultdict(set)
    if system==14:
        for rom in XML.fromstring(read('drastic.zip','game_database.xml')).iter('rom'):
            crc=rom.get('crc32','').upper()
            code=rom.get('id','')
            if len(code)==8 and 'C'+crc in links:
                serial=bytes.fromhex(code)[::-1]
                if re.fullmatch(b'[A-Z0-9]{4}',serial):
                    candidates['H'+serial.decode()].add(links['C'+crc])
    else:
        names=collections.defaultdict(set)
        regions={'U':'USA','J':'Japan','E':'Europe','A':'Australia','F':'France','G':'Germany'}
        for link in links.values():
            title=urllib.parse.unquote(link)
            for region,full in regions.items():
                if '('+full+')' in title:names[norm(title),region].add(link)
        ini=read('emun64.zip','mupen64plus.ini').decode('latin1')
        for name,region,a,b in re.findall(r'GoodName=([^\n]+?) \(([UJEFGA])\).*?\r?\nCRC=([0-9a-fA-F]{8}) ([0-9a-fA-F]{8})',ini):
            candidates['H'+(a+b).upper()].update(names[norm(name),region])
    valid={key:next(iter(v)) for key,v in candidates.items() if len(v)==1}
    assert len(valid)>100
    print(system,len(valid),next(iter(valid)))
    links.update(valid)
    path.write_bytes(gzip.compress(''.join(k+'\t'+v+'\n' for k,v in sorted(links.items())).encode(),mtime=0))
