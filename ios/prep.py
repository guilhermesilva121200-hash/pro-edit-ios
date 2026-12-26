#!/usr/bin/env python3
"""Prepara o código do Android para o compilador do iPhone: põe os imports que o Java traz sozinho e troca o que só existe na JVM."""
import re,sys,os
def fim(s,i,abre=True):
    """i em cima de ( { [ : devolve o fecho"""
    d=0;q=None
    while i<len(s):
        c=s[i]
        if q:
            if c=='\\': i+=1
            elif q=='"' and c=='$' and s[i+1:i+2]=='{': i=fim(s,i+1)
            elif s.startswith(q,i): i+=len(q)-1; q=None
        elif s.startswith('//',i): i=s.find('\n',i)-1
        elif s.startswith('/*',i): i=s.find('*/',i)+1
        elif s.startswith('"""',i): q='"""'; i+=2
        elif c in '"\'': q=c
        elif c in '([{': d+=1
        elif c in ')]}':
            d-=1
            if d==0 and abre: return i
            if d<0: return i
        elif c=='\n' and d==0 and not abre: return i
        i+=1
    return len(s)
def trava(s):
    while True:
        m=re.search(r'@Synchronized ((?:override |private |internal )*fun [^\n(]*)\(',s)
        if not m: return s
        p=fim(s,m.end()-1); r=re.compile(r'(\s*:\s*[^={]+?)?\s*([={])').match(s,p+1); cab=s[m.start():r.start(2)].replace('@Synchronized ','',1); T='val tranca_ = Trancas.de(this); tranca_.fecha(); try { '
        if r.group(2)=='{': f=fim(s,r.start(2)); novo=cab+'{ '+T+s[r.end():f]+' } finally { tranca_.abre() } }'; s=s[:m.start()]+novo+s[f+1:]
        else:
            f=fim(s,r.end(),False); novo=cab+'{ '+T+('return ' if r.group(1) and 'Unit' not in r.group(1) else '')+s[r.end():f].strip()+' } finally { tranca_.abre() } }'; s=s[:m.start()]+novo+s[f:]
IMP='import java.lang.*\nimport java.io.*\nimport kotlin.concurrent.Volatile\n'
# o pouco que muda de texto entre os dois celulares
TROCAS={
 'Cinema.kt':[('init { surfaceTextureListener = this;','init { repinta = { acorda() }; surfaceTextureListener = this;')],
 'Placa.kt':[('{ override fun fillInStackTrace() = this }','')],
 'App.kt':[('Trabalho::class.java','null'),('Main::class.java','null'),('startForeground(1, Novo.aviso(this, Tarefa.titulo).setContentIntent(abre).build())','')],
 'Vistas.kt':[('android.graphics.BitmapFactory.decodeStream(it) }','android.graphics.BitmapFactory.decodeStream(it)!! }')],
}
def faz(s,nome):
    s=trava(s); s=re.sub(r'object : LinkedHashMap<','object : java.util.MapaLRU<',s); s=re.sub(r'import kotlin\.concurrent\.thread\n','',s)
    s=s.replace('java.util.LinkedHashMap','LinkedHashMap').replace('java.util.ArrayList','ArrayList').replace('java.util.HashMap','HashMap')
    s=re.sub(r'import java\.util\.(ArrayList|HashMap|LinkedHashMap|HashSet)\n','',s); s=re.sub(r'import java\.lang\.\w+\n|import java\.io\.\w+\n','',s)
    for a,b in TROCAS.get(nome,[]):
        if a not in s: sys.exit('prep: nao achei em '+nome+': '+a)
        s=s.replace(a,b)
    m=re.search(r'^package [\w.]+\n',s,re.M); return s[:m.end()]+'\n'+IMP+s[m.end():]
if __name__=='__main__':
    out=sys.argv[1]; troca=sys.argv[2]; os.makedirs(out,exist_ok=True)
    for f in os.listdir(out): os.remove(out+'/'+f)
    for p in sys.argv[3:]:
        n=os.path.basename(p); q=troca+'/'+n
        if os.path.exists(q): continue
        d='c_' if '/core/' in p else 'a_'
        open(out+'/'+d+n,'w').write(faz(open(p,encoding='utf-8').read(),n))
