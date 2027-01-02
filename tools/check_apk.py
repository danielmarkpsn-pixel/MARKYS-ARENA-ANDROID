"""Check the exact ARM64 payload in the test artifact before upload."""
import hashlib, pathlib, re, subprocess, sys, tempfile, zipfile
with zipfile.ZipFile(sys.argv[1]) as apk, tempfile.TemporaryDirectory() as td:
    expected = re.findall(r'X\((\w+)\)', next(s for s in pathlib.Path('native/multi.cpp').read_text().splitlines() if s.startswith('#define LIST')))
    assert len(expected)>=15
    for row in pathlib.Path('native/prebuilt/internal.sha256').read_text().splitlines():
        if not row.strip(): continue
        digest, name = row.split()
        data = apk.read('lib/arm64-v8a/'+name)
        assert hashlib.sha256(data).hexdigest()==digest, name
        assert data[:5]==b'\x7fELF\x02' and data[18:20]==b'\xb7\0'
        library = pathlib.Path(td)/name
        library.write_bytes(data)
        exports=set(subprocess.check_output(['nm','-D','--defined-only',library],text=True).split())
        missing=['retro_'+fn for fn in expected if 'retro_'+fn not in exports]
        assert not missing,(name,missing)
        print(name,len(expected),'API symbols OK')
    for i in range(19):assert apk.getinfo('assets/identify/%s.gz'%i).file_size>0
    print('19 identify OK')
    ppsspp=[n for n in apk.namelist() if n.startswith('assets/PPSSPP/') and not n.endswith('/')]
    assert len(ppsspp)==170, len(ppsspp)
    assert all(apk.getinfo(n).file_size>0 for n in ppsspp)
    print('170 assets PPSSPP OK')
