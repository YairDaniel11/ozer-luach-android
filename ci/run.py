import subprocess, sys, time, re, os
import xml.etree.ElementTree as ET
API=int(sys.argv[1]); PART=sys.argv[2]; OLD, NEW, HOST = 'old.apk','new.apk','wtest.apk'
L='il.ozerishi.luach'; ROW="האירוע הקרוב בווידג'ט"
fails=[]
def adb(*a, t=90):
    try:
        r=subprocess.run(['adb',*a],capture_output=True,timeout=t); return (r.stdout+r.stderr).decode('utf-8','replace').replace('\r','')
    except subprocess.TimeoutExpired: return 'TIMEOUT'
def sh(c,t=90): return adb('shell',c,t=t)
def check(name, got, want):
    ok = got==want
    print(('PASS ' if ok else 'FAIL ')+name+' | '+repr(got)+('' if ok else ' WANT '+repr(want)), flush=True)
    if not ok: fails.append(name); shot('fail%d'%len(fails))
def shot(n):
    sh('screencap -p /data/local/tmp/s.png'); adb('pull','/data/local/tmp/s.png','out/%s.png'%n)
def nodes():
    for _ in range(6):
        sh('rm -f /data/local/tmp/u.xml; uiautomator dump /data/local/tmp/u.xml')
        x=subprocess.run(['adb','exec-out' if API>=21 else 'shell','cat','/data/local/tmp/u.xml'],capture_output=True).stdout.replace(b'\r\n',b'\n')
        try: return list(ET.fromstring(x).iter('node'))
        except ET.ParseError: time.sleep(2)
    return []
def tap(n):
    a=list(map(int,re.findall(r'\d+',n.get('bounds')))); sh('input tap %d %d'%((a[0]+a[2])//2,(a[1]+a[3])//2)); time.sleep(1.5)
def find(txt, exact=True):
    for n in nodes():
        s=n.get('text') or ''
        if s==txt or (not exact and txt in s): return n
def host(*extra):
    sh('am start -n il.ozerishi.wtest/.Host '+' '.join(extra)); time.sleep(3)
def widget(fresh=True):
    """שורת האירוע בווידג'ט, או None כשאינה מוצגת. נבדק שהשורות האחרות שם."""
    if fresh: host()
    t=[n.get('text') for n in nodes() if (n.get('resource-id') or '').startswith(L) and n.get('text')]
    if len(t)<2: print('  ? widget texts',t)
    return t[2] if len(t)>2 else None
def clock(s):  # YYYY-MM-DD HH:MM:SS
    d,h=s.split(); y,m,dd=d.split('-'); H,M,S=h.split(':')
    o=sh('date -s %s%s%s.%s%s%s'%(y,m,dd,H,M,S)) if API<23 else sh('date %s%s%s%s%s.%s'%(m,dd,H,M,y,S))
    time.sleep(4)
    print('  clock', sh('date').strip(), '| set:',o.strip()[:80], flush=True)
def row_value():
    ns=nodes()
    for i,n in enumerate(ns):
        if n.get('text')==ROW: return n, ns[i+1].get('text') if i+1<len(ns) else None
    return None, None
def open_row():
    sh('am force-stop %s; am start -n %s/.SettingsActivity'%(L,L)); time.sleep(4)
    w,h=map(int,re.findall(r'(\d+)x(\d+)',sh('wm size'))[-1])
    for _ in range(25):
        n,v=row_value()
        if n is not None and v: return n,v
        sh('input swipe %d %d %d %d 400'%(w//2,h*3//4,w//2,h//2)); time.sleep(1.2)
    print('  row not found'); return None,None
def choose(label, picture=None):
    n,v=open_row()
    if n is None: check('settings row',None,ROW); return
    tap(n)
    opts=[(x.get('text') or '') for x in nodes() if re.match('^[●○]',x.get('text') or '')]
    if picture: print('  options:',opts); shot(picture)
    if API<21:  # מקשים: החלון נפתח על הבחירה הנוכחית
        for _ in range(8):
            sh('input keyevent 20'); time.sleep(.5)
            if any((x.get('text') or '')[3:]==label and x.get('focused')=='true' for x in nodes()): break
        sh('input keyevent 23'); time.sleep(1.5)
    else:
        x=[n for n in nodes() if (n.get('text') or '')[3:]==label]; tap(x[0])
    check('settings shows '+label, row_value()[1], label)
def install(f): 
    o=adb('install','-r',f,t=300) if API<23 else adb('install','-r','-g',f,t=300)
    print('  install',f,o.strip()[-60:],sh('dumpsys package %s'%L).split('versionName=')[-1].split()[0], flush=True); time.sleep(4)
def bind():
    sh('pm clear il.ozerishi.wtest')
    if API>=21: print('  grantbind',sh('appwidget grantbind --package il.ozerishi.wtest --user 0').strip())
    host()
    if API<21:
        b=[n for n in nodes() if n.get('resource-id')=='android:id/button1']
        if b: tap(b[0]); time.sleep(3)
    print('  ',sh('logcat -d -s WTEST:I').strip().split('\n')[-1])

os.makedirs('out',exist_ok=True)
adb('root'); time.sleep(5); adb('wait-for-device')
sh('settings put global auto_time 0; settings put system screen_off_timeout 1800000; settings put global stay_on_while_plugged_in 3; settings put global hide_error_dialogs 1')
sh('input keyevent 82'); 
print('api',sh('getprop ro.build.version.sdk').strip(),'tz',sh('getprop persist.sys.timezone').strip(),sh('wm size').strip(),sh('wm density').strip())
clock('2027-01-06 10:00:00')

if PART=='settings':
    print('== 1. v1.5: the report'); install(OLD); adb('install','-r',HOST,t=300); bind()
    host('-f 0x20000000 --es title בדיקה --es date 2027-01-20')
    print('  ',sh('logcat -d -s WTEST:I').strip().split('\n')[-1])
    check('v1.5 shows an event 14 days ahead', widget(), 'בעוד 14 ימים: בדיקה'); shot('1-old')

    print('== 2. update over v1.5'); install(NEW); time.sleep(5)
    check('after the update, default', widget(), None); shot('2-new')
    print('== 3. settings')
    n,v=open_row(); check('default choice', v, 'יום האירוע ויום לפניו'); shot('3-settings')
    choose('תמיד','4-choices'); check('always, 14 days', widget(), 'בעוד 14 ימים: בדיקה')
    choose('מוסתר'); check('hidden, 14 days', widget(), None)
    choose('יום האירוע בלבד'); check('day only, 14 days', widget(), None)
    choose('יום האירוע ויום לפניו'); check('day before, 14 days', widget(), None)

    clock('2027-01-20 09:00:00')
    print('== 6. hidden in v1.5 stays hidden')
    adb('uninstall',L); install(OLD); bind()
    host('-f 0x20000000 --es title בדיקה --es date 2027-01-20')
    check('v1.5 the day', widget(), 'היום: בדיקה')
    for i,l in enumerate(a:=[l.strip() for l in sh('dumpsys alarm').split('\n')]):
        if 'MIDNIGHT' in l or (API<21 and 'Alarm{' in l and L in l): print('    old:',' / '.join(a[max(0,i-1):i+4])[:500])
    choose('מוסתר'); check('v1.5 hidden', widget(), None)
    install(NEW); check('hidden after update', widget(), None); check('settings after update', open_row()[1], 'מוסתר')
else:
    install(NEW); adb('install','-r',HOST,t=300); bind()
    host('-f 0x20000000 --es title בדיקה --es date 2027-01-20')
    print('== 4. real midnights, app closed')
    def midnight(day, nxt, before, after, asleep=False):
        clock(day+' 23:59:15'); check(day+' 23:59', widget(), before)
        sh('am kill '+L)
        if asleep: sh('input keyevent 26')
        a=[l.strip() for l in sh('dumpsys alarm').split('\n')]
        for i,l in enumerate(a):
            if 'MIDNIGHT' in l: print('   alarm:',' / '.join(a[max(0,i-1):i+3])[:400]); break
        for _ in range(30):
            time.sleep(8)
            if re.search(r'\b00:01:(1[5-9]|[2-5])|\b00:0[2-9]:\d\d',sh('date')): break
        if asleep: sh('input keyevent 26'); sh('input keyevent 82'); time.sleep(12)
        print('  now',sh('date').strip()); check(nxt+' 00:01', widget(fresh=asleep), after)
    midnight('2027-01-18','2027-01-19',None,'מחר: בדיקה'); shot('5-tomorrow')
    midnight('2027-01-19','2027-01-20','מחר: בדיקה','היום: בדיקה'); shot('6-today')
    midnight('2027-01-20','2027-01-21','היום: בדיקה',None,asleep=API>=21); shot('7-after')
    clock('2027-01-19 09:00:00'); choose('יום האירוע בלבד'); check('day only, day before', widget(), None)
    clock('2027-01-20 09:00:00'); check('day only, the day', widget(), 'היום: בדיקה')
    clock('2027-01-20 09:00:00')
    print('== 5. a day ahead: how late may the midnight update be')
    for i,l in enumerate(a:=[l.strip() for l in sh('dumpsys alarm').split('\n')]):
        if 'MIDNIGHT' in l or (API<21 and 'Alarm{' in l and L in l): print('   ',' / '.join(a[max(0,i-1):i+4])[:500])

print('== crashes'); c=[l for l in sh('logcat -d').split('\n') if 'FATAL EXCEPTION' in l or ('Process: '+L in l)]
check('no crash', [l for l in c if L in l], [])
print('RESULT', 'FAILED '+str(fails) if fails else 'ALL PASSED'); sys.exit(1 if fails else 0)
