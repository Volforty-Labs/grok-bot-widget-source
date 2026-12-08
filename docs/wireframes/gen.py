from PIL import Image, ImageDraw, ImageFont
import os
F=lambda s,b=False: ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans%s.ttf'%('-Bold' if b else ''),s)
INK=(20,22,31);PAPER=(247,245,240);ACC=(91,75,219);CARD=(237,234,243);MUT=(120,120,135);RED=(198,40,40);GRN=(46,125,50);AMB=(178,106,0);WHITE=(255,255,255)
S=3  # px per dp
def canvas(w,h,title):
    im=Image.new('RGB',(w*S+40,h*S+90),(225,225,232));d=ImageDraw.Draw(im)
    d.text((20,14),title,font=F(22,True),fill=INK);return im,d
def tile(d,x,y,w,h,r=28,fill=PAPER):
    d.rounded_rectangle([20+x*S,60+y*S,20+(x+w)*S,60+(y+h)*S],radius=r*S//2,fill=fill,outline=(200,200,210),width=2)
def T(d,x,y,s,size=14,fill=INK,b=False): d.text((20+x*S,60+y*S),s,font=F(size*S//2+2,b),fill=fill)
def chip(d,x,y,w,h,label,on=False,fill=None):
    d.rounded_rectangle([20+x*S,60+y*S,20+(x+w)*S,60+(y+h)*S],radius=h*S//2,fill=fill or (ACC if on else CARD))
    T(d,x+10,y+h/2-7,label,11,WHITE if on else INK,on)
def card(d,x,y,w,h,fill=CARD):
    d.rounded_rectangle([20+x*S,60+y*S,20+(x+w)*S,60+(y+h)*S],radius=20*S//2,fill=fill)
def dot(d,x,y,kind,col):
    X,Y=20+x*S,60+y*S
    if kind=='r': d.ellipse([X,Y,X+30,Y+30],fill=col)
    elif kind=='s': d.rectangle([X,Y,X+28,Y+28],fill=col)
    else: d.polygon([(X+15,Y),(X+30,Y+28),(X,Y+28)],fill=col)
TABS=['Q','Vo','Fu','Re','Us','No','Al','Bo']
def save(im,n): im.save(n+'.png')

# 1 cover compact
im,d=canvas(250,110,'Cover compact 4x2 (250x110dp), Questions');tile(d,0,0,250,110)
T(d,16,12,'Waiting on you   3',11,ACC,True);T(d,16,34,'Research assistant, 8 min ago',10,MUT)
T(d,16,52,'Should we proceed with the plan as written?',12,INK,True)
chip(d,16,80,60,24,'Open',True);T(d,200,84,'<    >',13,MUT,True);save(im,'01-cover-compact')
# 2 cover tall
im,d=canvas(250,250,'Cover tall 4x3 (250x250dp), All-in-one on Questions');tile(d,0,0,250,250)
T(d,16,12,'Waiting on you   3',11,ACC,True);T(d,200,12,'<   >',13,MUT,True)
for i,(a,b) in enumerate([('Research assistant','Proceed with the plan as written?'),('Trading Co-pilot','Raise the stop on the EU position?'),('Ops bot','Reschedule the 4pm sync?')]):
    card(d,12,38+i*60,226,54);T(d,24,44+i*60,a+', '+['8m','1h','3h'][i],9,MUT);T(d,24,62+i*60,b,11,INK,True)
for i,t in enumerate(TABS): chip(d,12+i*28,222,24,22,t,i==0)
save(im,'02-cover-tall')
# 3 inner medium
im,d=canvas(330,250,'Inner medium 5x4 (330x250dp), Questions with confirm state');tile(d,0,0,330,250)
for i,t in enumerate(['Q','Vo','Fu','Re','Us','No','Al','Bo']):
    chip(d,12+i*38,10,34,26,t,i==0,RED if t=='Al' else None)
T(d,12+8*38+4,14,'Questions 3',9,MUT,True)
card(d,12,44,306,92);T(d,24,50,'Research assistant, 8 min ago',9,MUT);T(d,24,66,'Should we proceed with the plan as written?',12,INK,True)
chip(d,24,92,44,26,'Yes',True);chip(d,74,92,44,26,'No');chip(d,124,92,96,26,'Need detail');chip(d,226,92,84,26,'Write...')
card(d,12,144,306,96,(225,220,250));T(d,24,150,'Send "Yes" quietly?',12,INK,True)
chip(d,24,176,110,28,'Send quietly',True);chip(d,140,176,90,28,'Send + wake');chip(d,236,176,70,28,'Cancel');T(d,24,214,'Night guard: wake is off until 07:00',9,MUT)
save(im,'03-inner-medium')
# 4 inner large
im,d=canvas(440,330,'Inner large 6x4 (440x330dp), two-column Fund brief');tile(d,0,0,440,330)
for i,t in enumerate(['Questions','Volty','Fund','Reminders','Usage','Notes','Alerts','Bots']):
    chip(d,12+i*53,10,49,24,t[:5],i==2)
card(d,12,44,150,274);T(d,24,52,'Fund brief',12,INK,True);T(d,24,72,'Today',10,MUT)
for i,t in enumerate(['Copi: risk on, trim EU','Cash 18% of book','Top mover NVDA +2.1%','Earnings Thu']): T(d,24,98+i*40,t,10,INK)
card(d,172,44,256,274,WHITE);T(d,184,52,'Copi, 07:40',9,MUT);T(d,184,70,'Book +0.8% overnight',14,INK,True)
for i,(a,b) in enumerate([('Portfolio','+0.8%'),('Cash','18%'),('Top mover','NVDA')]): card(d,184+i*80,110,74,60,CARD);T(d,190+i*80,116,a,8,MUT);T(d,190+i*80,138,b,13,ACC,True)
T(d,184,190,'Highlights',10,MUT,True)
for i,t in enumerate(['Rates steady, bonds flat','Trim EU by 2% (needs ok)','No alerts overnight']): T(d,184,212+i*30,'- '+t,10)
chip(d,184,290,100,24,'Mark read',True);chip(d,290,290,80,24,'Open app')
save(im,'04-inner-large')
# 5 usage + bots + reminders + alerts small sheet
im,d=canvas(900,300,'Other tabs at inner medium size: Usage, Reminders, Alerts, Bots')
for k,title in enumerate(['Usage','Reminders','Alerts','Bot status']):
    x=k*225;tile(d,x,0,215,250);T(d,x+12,10,title,12,ACC,True)
x=0;d.arc([20+(x+60)*S,60+40*S,20+(x+150)*S,60+130*S],0,360,fill=CARD,width=14);d.arc([20+(x+60)*S,60+40*S,20+(x+150)*S,60+130*S],-90,100,fill=ACC,width=14)
T(d,x+82,72,'62%',20,INK,True);T(d,x+16,150,'Tokens: out in about 4 days',9,AMB,True)
for i,h in enumerate([20,28,22,34,30,40,36]): d.rectangle([20+(x+20+i*26)*S,60+(235-h)*S,20+(x+36+i*26)*S,60+235*S],fill=ACC)
x=225
for i,(t,done) in enumerate([('08:30 Stand-up',True),('11:00 Call dentist',False),('14:00 Fund review',False),('Standing: water',False)]):
    d.ellipse([20+(x+14)*S,60+(40+i*40)*S,20+(x+34)*S,60+(60+i*40)*S],outline=ACC,width=3,fill=ACC if done else None);T(d,x+44,42+i*40,t,10)
x=450
for i,(t,s) in enumerate([('Tokens 95% of quota','Resets in 3 days'),('NVDA -6% holding','Stop level near')]): card(d,x+10,40+i*76,195,68,(250,225,225));T(d,x+20,46+i*76,t,10,RED,True);T(d,x+20,66+i*76,s,9,MUT);chip(d,x+20,86+i*76-20,60,20,'Got it')
x=675
for i,(n,s,k,c) in enumerate([('Research','working','r',GRN),('Trading Copi','waiting on you','s',AMB),('Ops bot','stuck','t',RED),('Archivist','working','r',GRN)]):
    dot(d,x+14,44+i*50,k,c);T(d,x+54,38+i*50,n,11,INK,True);T(d,x+54,58+i*50,s,9,MUT)
save(im,'05-other-tabs')
# 6 app inner two pane
im,d=canvas(840,520,'App on inner screen (840dp wide): rail + two panes, Questions');tile(d,0,0,840,520,16)
d.rectangle([20,60,20+80*S,60+520*S],fill=CARD)
for i,t in enumerate(['Home','Quest','Briefs','Notes','Set']): chip(d,10,24+i*64,60,48,t,i==1)
T(d,100,20,'Waiting questions',16,INK,True)
for i in range(3): card(d,90,64+i*100,300,90,WHITE if i else (225,220,250));T(d,104,72+i*100,['Research assistant','Trading Co-pilot','Ops bot'][i],9,MUT);T(d,104,92+i*100,['Proceed with the plan?','Raise the stop on EU?','Reschedule 4pm sync?'][i],12,INK,True)
card(d,410,64,410,430,WHITE);T(d,426,76,'Research assistant, 8 min ago',9,MUT);T(d,426,98,'Should we proceed with the plan as written?',14,INK,True)
chip(d,426,140,60,30,'Yes',True);chip(d,492,140,60,30,'No');chip(d,558,140,120,30,'Need more detail')
card(d,426,190,378,140);T(d,440,198,'Write your own answer...',11,MUT)
T(d,426,350,'Wake the assistant',11,INK);d.rounded_rectangle([20+720*S,60+346*S,20+780*S,60+372*S],radius=40,fill=CARD);d.ellipse([20+723*S,60+349*S,20+743*S,60+369*S],fill=MUT)
chip(d,426,440,140,36,'Send quietly',True)
save(im,'06-app-two-pane')
# 7 settings
im,d=canvas(360,640,'App settings (cover width 360dp): Appearance with live preview');tile(d,0,0,360,640,16)
T(d,16,12,'Settings',16,INK,True);card(d,16,44,328,110,ACC);T(d,30,54,'Live preview',9,WHITE);T(d,30,76,'Waiting on you  3',13,WHITE,True);T(d,30,104,'Proceed with the plan as written?',11,WHITE)
T(d,16,170,'PRESET',9,MUT,True)
for i,t in enumerate(['Studio','Midnight','Paper','Terminal','Sunset']): chip(d,16+i*65,190,60,30,t[:6],i==0)
T(d,16,240,'ACCENT',9,MUT,True)
for i,c in enumerate([(91,75,219),(216,67,21),(0,137,123),(2,119,189),(194,24,91),(249,168,37)]): d.ellipse([20+(16+i*46)*S,60+260*S,20+(46+i*46)*S,60+290*S],fill=c)
for j,(lab,v) in enumerate([('Corner radius',.6),('Transparency',.85),('Hue',.3)]):
    T(d,16,310+j*54,lab,10);d.rounded_rectangle([20+16*S,60+(336+j*54)*S,20+330*S,60+(342+j*54)*S],radius=6,fill=CARD);d.rounded_rectangle([20+16*S,60+(336+j*54)*S,20+(16+314*v)*S,60+(342+j*54)*S],radius=6,fill=ACC)
T(d,16,480,'Theme',10);[chip(d,16+i*80,500,74,30,t,i==0) for i,t in enumerate(['System','Light','Dark','Dynamic'])]
T(d,16,550,'Density',10);[chip(d,16+i*100,570,94,30,t,i==0) for i,t in enumerate(['Comfy','Compact','Large'])]
save(im,'07-settings')
