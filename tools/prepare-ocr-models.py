"""Rebuild the bundled dictionary-free OCR assets from pinned upstream byte ranges."""
from pathlib import Path
import urllib.request,json,hashlib,struct
root=Path(__file__).resolve().parents[1]
manifest=json.loads((root/'docs/ocr-assets.json').read_text())
for model in manifest['models']:
 parts={}
 for c in model['components']:
  first=c['offset'];size=c['bytes'];request=urllib.request.Request(model['sourceUrl'],headers={'User-Agent':'Iskrio-model-build','Range':f'bytes={first}-{first+size-1}'})
  with urllib.request.urlopen(request,timeout=90)as response:
   if response.status!=206 or response.headers.get('Content-Range')!=f'bytes {first}-{first+size-1}/{model["sourceBytes"]}':raise ValueError('Unexpected source range')
   data=response.read(size+1)
  if len(data)!=size or hashlib.sha256(data).hexdigest()!=c['sha256']:raise ValueError('Source component hash mismatch')
  parts[c['index']]=data
 offsets=[-1]*model['entries'];at=4+8*len(offsets);body=b''
 for index,data in sorted(parts.items()):offsets[index]=at;body+=data;at+=len(data)
 data=struct.pack('<i',len(offsets))+struct.pack('<'+'q'*len(offsets),*offsets)+body
 if hashlib.sha256(data).hexdigest()!=model['sha256']:raise ValueError('Derived model hash mismatch')
 destination=root/model['asset'];destination.parent.mkdir(parents=True,exist_ok=True);destination.write_bytes(data);print(model['asset'],len(data))
