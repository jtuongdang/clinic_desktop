# trộn: giọng + nhạc tự hạ khi có lời + hiệu ứng; đích -14 LUFS, đỉnh dưới -1,5 dBFS
import json,os,subprocess,re,sys;import numpy as np
import soundfile as sf
GOC=os.path.dirname(os.path.abspath(__file__));W=sys.argv[2]+'/';T=json.load(open(W+'timeline.json'));tot=T['total'];sr=48000;N=round(tot*sr)
bars=round((tot-3.3)/(4*60/104))+1;bpm=(bars-1)*240/(tot-3.3);subprocess.run([sys.executable,GOC+'/nhac.py',str(bars),W+'music.wav',f'{bpm:.4f}'],check=True)
v=np.zeros(N,np.float32);fx=np.zeros((N,2),np.float32)
def put(a,t,g):
    i=int(t*sr);a=a[:max(0,N-i)];fx[i:i+len(a)]+=(a*g)[:,None]
rd=lambda n:sf.read(W+n+'.wav',dtype='float32')[0]
ck,wh,dg=rd('click'),rd('whoosh'),rd('ding')
for k,s in enumerate(T['scenes']):
    for c in s['cues']:a=sf.read(c['file'],dtype='float32')[0];i=int(c['at']*sr);v[i:i+len(a)]+=a
    for t in s['clicks']:put(ck,s['start']+t,.10)
    if k:put(wh,s['start']-.12,.05)
    if s['id'] in('tiep-don','thu-ngan','chot-ca','nghi-phep') and s['clicks']:put(dg,s['start']+s['clicks'][-1]+.3,.10)
m=sf.read(W+'music.wav',dtype='float32')[0];m=np.pad(m,((0,max(0,N-len(m))),(0,0)))[:N]
lv=np.convolve(v[::48]**2,np.ones(60)/60,'same')**.5>.015;g=np.empty(len(lv),np.float32);x=1.
for i,on in enumerate(lv):x+=((.42 if on else 1.)-x)*(.02 if on else .0035);g[i]=x
g=np.interp(np.arange(N),np.arange(len(g))*48,g).astype(np.float32);mm=m*g[:,None]*10**(float(sys.argv[1])/20)
fo=np.clip((tot-np.arange(N)/sr)/.7,0,1)[:,None].astype(np.float32)
sf.write(W+'st-voice.wav',v,sr,subtype='FLOAT');sf.write(W+'st-music.wav',mm*fo,sr,subtype='FLOAT')
def lufs(f):
    e=subprocess.run(['ffmpeg','-hide_banner','-nostats','-i',f,'-af','ebur128=peak=true:framelog=quiet','-f','null','-'],capture_output=True,text=True).stderr;return [float(re.findall(p,e)[-1]) for p in(r'I:\s+(-?[\d.]+) LUFS',r'LRA:\s+([\d.]+)',r'Peak:\s+(-?[\d.]+)')]
sf.write(W+'pre.wav',(v[:,None]+mm+fx)*fo,sr,subtype='FLOAT');I=lufs(W+'pre.wav')[0]
subprocess.run(['ffmpeg','-y','-v','error','-i',W+'pre.wav','-af',f'volume={-14-I+.3:.2f}dB,aresample=192000,alimiter=limit=0.8:level=0:attack=3:release=60,aresample=48000','-c:a','pcm_s24le',W+'mix.wav'],check=True)
print('bpm',round(bpm,1),'giọng/nhạc/bản trộn (LUFS, LRA, đỉnh):',lufs(W+'st-voice.wav'),lufs(W+'st-music.wav'),lufs(W+'mix.wav'))
