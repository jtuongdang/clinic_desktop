# Nhạc nền tự soạn: 104 BPM, Rê trưởng, pluck kiểu marimba + pad + bass + trống nhẹ. Không dùng mẫu âm thanh bên ngoài.
import numpy as np,soundfile as sf,sys
sr=48000;bpm=float(sys.argv[3]) if len(sys.argv)>3 else 104;b=60/bpm;rng=np.random.default_rng(7)
bars=int(sys.argv[1]);out=sys.argv[2];N=int((bars*4*b+4)*sr);L=np.zeros(N);R=np.zeros(N);rev=np.zeros(N)
hz=lambda m:440*2**((m-69)/12)
def add(x,t,g,pan=0,rv=0.):
    i=int(t*sr)
    if i>=N:return
    x=x[:N-i];L[i:i+len(x)]+=x*g*np.cos((pan+1)*np.pi/4);R[i:i+len(x)]+=x*g*np.sin((pan+1)*np.pi/4);rev[i:i+len(x)]+=x*g*rv
def mar(m,d=.9):
    t=np.arange(int(d*sr))/sr;f=hz(m);x=np.sin(2*np.pi*f*t)*np.exp(-t*5.5)+.28*np.sin(2*np.pi*f*3.93*t)*np.exp(-t*18)+.12*np.sin(2*np.pi*f*9.2*t)*np.exp(-t*45)
    return x*np.minimum(1,t/.003)
def pad(ms,d):
    t=np.arange(int((d+.8)*sr))/sr;x=np.zeros_like(t)
    for m in ms:
        for c in(-.07,.0,.08):
            f=hz(m+c)
            for h,a in((1,1),(2,.32),(3,.12)):x+=a*np.sin(2*np.pi*f*h*t+rng.random()*6)
    return x/len(ms)/3*np.minimum(1,t/.5)*np.clip((d+.8-t)/.8,0,1)
def bass(m,d):
    t=np.arange(int(d*sr))/sr;f=hz(m);x=np.tanh(1.5*np.sin(2*np.pi*f*t))+.2*np.sin(4*np.pi*f*t);return x*np.minimum(1,t/.008)*np.exp(-t*1.6)*np.clip((d-t)/.05,0,1)
def kick():
    t=np.arange(int(.32*sr))/sr;return np.sin(2*np.pi*(48*t+95/28*(1-np.exp(-28*t))))*np.exp(-t*11)
def noise(d,k,hp=.0):
    x=rng.standard_normal(int(d*sr));x=np.diff(x,prepend=0) if hp else x;t=np.arange(len(x))/sr;return x*np.exp(-t*k)
K=kick();prog=[([62,66,69,74],38),([57,64,69,73],45),([59,62,66,71],47),([55,62,67,71],43)]
arp=[0,2,1,3,2,1,3,2];mel=[(0,81),(1.5,78),(2.5,76),(3.5,78)],[(0,76),(1.5,73),(3,76)],[(0,78),(1.5,74),(2.5,73),(3.5,74)],[(0,71),(1.5,74),(3,76)]
full0=4 # 4 ô đầu mỏng để câu mở đầu rõ, sau đó vào trống
for k in range(bars):
    T=k*4*b;ch,bs=prog[k%4];end=k>=bars-2;full=k>=full0 and not end;brk=k%8==7
    add(pad(ch,4*b),T,.10,0,.5)
    for i in range(8):
        if k<2 and i%2:continue
        add(mar(ch[arp[i]]+12),T+i*b/2+(.012 if i%2 else 0),.17+.05*(i%4==0),-.35 if i%2 else .35,.35)
    if k>=2:
        for t0,d in((0,1.4*b),(1.5*b,.9*b),(2.5*b,1.3*b)):add(bass(bs,d),T+t0,.17)
    if full:
        for i in(0,2):add(K,T+i*b,.42)
        for i in range(8):add(noise(.06,75,1),T+i*b/2,.018 if i%2==0 else .034,.25)
        if not brk:
            for i in(1,3):add(noise(.16,32,1),T+i*b,.05,-.1,.4)
        if (k//4)%2==1:
            for t0,m in mel[k%4]:add(mar(m,1.2),T+t0*b,.13,.1,.6)
    if k==bars-1:
        for j,m in enumerate([62,69,74,78,81]):add(mar(m,2.5),T+j*.07,.2,0,.8)
ir=rng.standard_normal((2,int(1.6*sr)))*np.exp(-np.arange(int(1.6*sr))/sr*4.2);ir[:,:900]=0
n=1<<int(np.ceil(np.log2(N+ir.shape[1])));F=np.fft.rfft(rev,n)
w=[np.fft.irfft(F*np.fft.rfft(x,n),n)[:N]/np.sqrt((x**2).sum()) for x in ir]
x=np.stack([L+.55*w[0],R+.55*w[1]],1);x/=np.abs(x).max()/.8;sf.write(out,x.astype(np.float32),sr)
print(round(N/sr,1),'s, một ô',round(4*b,3))
# hiệu ứng: bấm chuột, chuyển cảnh, hoàn thành
t=np.arange(int(.05*sr))/sr;sf.write(out.replace('music','click'),(np.sin(2*np.pi*1900*t)*np.exp(-t*160)*.5+rng.standard_normal(len(t))*np.exp(-t*500)*.3).astype(np.float32),sr)
t=np.arange(int(.55*sr))/sr;z=np.fft.rfft(rng.standard_normal(len(t)));f=np.fft.rfftfreq(len(t),1/sr);z*=np.exp(-((np.log2(np.maximum(f,1)/1100))**2)/1.1);z=np.fft.irfft(z,len(t));z/=np.abs(z).max();sf.write(out.replace('music','whoosh'),(z*np.sin(np.pi*t/.55)**2*.6).astype(np.float32),sr)
z=np.zeros(int(1.3*sr));
for j,m in enumerate((86,93)):q=mar(m,1.1);i=int(j*.09*sr);z[i:i+len(q)]+=q*.45
sf.write(out.replace('music','ding'),z.astype(np.float32),sr)
