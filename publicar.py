"""Gera app/ (o que o aplicativo baixa) e android/assets a partir de web/index.html. Rode antes de cada commit."""
import base64,hashlib,re,os,urllib.request
os.chdir(os.path.dirname(os.path.abspath(__file__)))
s=open('web/index.html').read();m=re.search(r'<link rel="stylesheet" href="([^"]+)">',s)
UA={'User-Agent':'Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/126.0.0.0 Mobile Safari/537.36'}
css=urllib.request.urlopen(urllib.request.Request(m[1].replace('&amp;','&'),headers=UA)).read().decode();out='';seen={}
for sub,blk in re.findall(r'/\* ([\w-]+) \*/\s*(@font-face \{.*?\})',css,re.S):
    if sub not in('latin','latin-ext'):continue
    u=re.search(r'url\((.*?)\)',blk)[1]
    if u not in seen:seen[u]='data:font/woff2;base64,'+base64.b64encode(urllib.request.urlopen(u).read()).decode()
    out+=blk.replace(u,seen[u])+'\n'
assert seen;s=s.replace(m[0],'<style>'+out+'</style>');h=hashlib.sha256(s.encode()).hexdigest()
try:v,a=open('app/versao.txt').read().split();v=int(v)
except FileNotFoundError:v,a=0,''
if a!=h:v+=1
assert f'Nathoca, versão {v}<' in s,f'troque o numero da versao nos Ajustes para {v}'
for p in('app','android/assets'):
    os.makedirs(p,exist_ok=True);open(p+'/index.html','wb').write(s.encode())
open('app/versao.txt','w').write(f'{v} {h}\n');print('versao',v,len(s))
