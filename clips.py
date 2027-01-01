import ctypes as c, espeakng_loader as e, audioop, pathlib,calendar
lib=e.load_library()
rate=lib.espeak_Initialize(2,0,e.get_data_path().encode(),0)
@c.CFUNCTYPE(c.c_int,c.POINTER(c.c_short),c.c_int,c.c_void_p)
def cb(w,n,_):
 if n and w: data.append(c.string_at(w,n*2))
 return 0
lib.espeak_SetSynthCallback(cb)
lib.espeak_SetVoiceByName(b'en-us')
lib.espeak_SetParameter(1,155,0)
out=pathlib.Path('clips')
out.mkdir(exist_ok=True)
lines=dict(yes='Yes?',battery='Battery is',percent='percent',time='It is',am='A.M.',pm='P.M.',oh='oh',help='Say time, date, battery, or open YouTube.',tap='Tap the notification to open the app.',opening='Opening the app.',cloud='Enable voice chat in cloud setup first.',install='Install an offline English voice for cloud chat.',ended='Chat ended.',other='Check the Kural screen.',test='Kural voice is working. Try saying Hey Kural.')
lines.update({'goHome': 'Going home.', 'tryAgain': 'Try again.', 'access': 'Enable Kural voice controls in accessibility settings.', 'unlock': 'Unlock your screen first.', 'wrong': 'A different app is open.', 'check': 'Check the text. Say search to continue.', 'first': 'Say type first.', 'find': 'Searching.', 'key': 'Tap the search key on your keyboard.', 'cancel': 'Cancelled.'})
for i in range(101): lines[str(i)]=str(i)
for word in list(calendar.day_name)+list(calendar.month_name)[1:]:lines[word]=word
from replies import replies
for key,(_,en,ta) in replies.items():
 lines[key]=en
 lines["ta_"+key]=ta
for name,s in lines.items():
 lib.espeak_SetVoiceByName(b'ta' if name.startswith('ta_') else b'en-us')
 data=[];lib.espeak_Synth(s.encode(),len(s.encode())+1,0,1,0,1,None,None)
 audio=audioop.ratecv(b''.join(data),2,1,rate,16000,None)[0]
 while len(audio)>640 and audioop.rms(audio[-320:],2)<35:audio=audio[:-320]
 assert len(audio)>2000,name
 (out/(name+'.pcm')).write_bytes(audio+b'\0'*1600)
print(len(lines),'voice clips')
