from lib import *
P = 'il.ozerishi.luach'; C = 'il.ozerishi.clock'; KEYS = API < 21
import json, datetime
def timers():
    s = sh('cat /data/data/%s/files/%s' % (C, STORE)); 
    try: return json.loads(s[s.index('{'):]).get('timers', [])
    except Exception as e: say('  store?', e, s[:200]); return []
def zmanim(back=0):
    launch(P); x = find('System UI has stopped')
    if x is not None: say('  SYSTEM UI crash (emulator)'); say(sh('logcat -d -b crash -v brief')[-2500:]); tap('Close app'); time.sleep(3); launch(P)
    if KEYS: key(12, w=2); check('key reaches zmanim', keys_to('זמני היום')); key(CENTER, w=2)
    else:
        # המשבצת של היום: פתיחת היום ישירות
        sh('am start -n %s/.DayActivity' % P); time.sleep(2); tap('זמני היום - ')
def row(q):
    """לחיצה על זמן: במקשים - הליכה בחצים ואישור; במגע - נגיעה."""
    if KEYS:
        ok = keys_to(q, DOWN, 20) or keys_to(q, UP, 30)
        if not ok: check('reach ' + q, False); return
        key(CENTER, w=1.5)
    else: tap(q, scroll=True)
def yes():
    if KEYS: check('focus on start', ftext(), 'הפעלה'); key(CENTER, w=2)
    else: tap('הפעלה', True, w=2)
def dlg(): return next((x for x in texts() if x.startswith('בשעה ')), None)
def today(hm, add=0):
    d = datetime.date(*map(int, sh('date +%Y-%m-%d').strip().split('-'))); return d, hm
start(); install('apks/pub.apk', P); launch(P); check('public', version(P), 'v1.7'); check('over 1.7', install('apks/new.apk', P)); check('new version', version(P), 'v1.8')
STORE = None
if not KEYS:
    # מכשיר מגע (האמולטור מדווח על מקשי חצים)
    f = '/data/data/%s/shared_prefs/luach.xml' % P; sh('am force-stop ' + P); sh("sed 's#</map>#<int name=\"device\" value=\"2\" /></map>#' %s > /data/local/tmp/x; cat /data/local/tmp/x > %s" % (f, f)); check('touch device', prefs(P, 'luach').get('device'), '2')
check('clock installed', install('apks/clock.apk', C)); launch(C); key(BACK)
say(sh('ls /data/data/%s/files' % C)); STORE = 'clock.json'
clock('2026-12-27 10:00:00'); zmanim(); shot('1-zmanim'); say('  ', texts()); say('  focus', ftext()); None if KEYS else (swipe(), shot('1-bottom'), check('tip', find('לחיצה על זמן') is not None), swipe(False))
if KEYS:
    check('focus on the next zman', bool(re.search(r'1\d:\d\d', ftext() or '')))
    t = ftext(); key(LEFT, w=1.5); check('next day keeps the row', (ftext() or '')[:8], t[:8]); shot('2-nextday'); key(RIGHT, w=1.5); check('back to today', ftext(), t)
    keys_to('חצות הלילה', DOWN, 20); shot('2-last'); key(DOWN, DOWN, w=1); shot('2-end'); check('tip visible', find('לחיצה על זמן') is not None); check('last row still focused', 'חצות הלילה' in (ftext() or ''))
say('== past time'); row('הנץ החמה'); time.sleep(.3); shot('3-past'); check('no question for a past time', dlg(), None)
say('== sunset'); row('שקיעת החמה'); shot('4-ask'); d = dlg(); say('  ', texts()); check('question', bool(d and re.match(r'בשעה 16:\d\d, בעוד 6 שעות ו-\d+ דקות\.$', d))); hm = re.search(r'16:\d\d', d or '16:44').group(0)
say('== cancel'); key(BACK, w=1.5); check('nothing started', len(timers()), 0); row('שקיעת החמה'); yes(); shot('5-started')
ts = timers(); say('  ', ts); check('one timer', len(ts), 1)
if ts:
    e = datetime.datetime.fromtimestamp(ts[0]['end_at'] / 1000, datetime.timezone(datetime.timedelta(hours=2))); check('ends at the zman', (abs((e - e.replace(hour=16, minute=int(hm[3:]), second=0, microsecond=0)).total_seconds()) <= 1, str(e.date())), (True, '2026-12-27')); check('not before it', e.minute, int(hm[3:])); check('label', ts[0]['label'], 'שקיעת החמה')
check('still in the calendar', P in str(top())); n = sh('dumpsys notification'); say('  notification', [l.strip() for l in n.split('\n') if 'שקיעת' in l][:3])
say('== same time again'); row('שקיעת החמה'); yes(); shot('6-again'); check('no double timer', len(timers()), 1)
say('== tomorrow'); key(LEFT, w=1.5) if KEYS else tap('‹', True); row('שקיעת החמה'); time.sleep(.3); shot('7-far'); check('over 24 hours: no question', dlg(), None)
None if KEYS else swipe(False); row('הנץ החמה'); shot('8-tomorrow'); say('  ', dlg()); check('tomorrow morning: question', bool(dlg() and re.match(r'בשעה 6:\d\d, בעוד 20 שעות', dlg()))); yes(); ts = timers(); say('  ', ts); check('second timer', len(ts), 2)
say('== friday'); sh('pm clear ' + C); clock('2027-01-01 10:00:00'); zmanim(); row('שקיעת החמה'); shot('9-shabbat'); check('says it rings on Shabbat', find('הטיימר יצלצל בשבת') is not None); key(BACK, w=1); row('הדלקת נרות'); shot('9-candles'); check('candles: no warning', (dlg() is not None, find('יצלצל בשבת') is None), (True, True)); key(BACK, w=1)
say('== rings at the zman'); sh('am force-stop ' + C); sh('pm clear ' + C); 
if API >= 33: sh('pm grant %s android.permission.POST_NOTIFICATIONS' % C)
clock('2026-12-27 %s:10' % ('16:%02d' % (int(hm[3:]) - 1))); zmanim(); row('שקיעת החמה'); shot('10-ask'); check('one minute left', bool(dlg() and dlg().endswith('בעוד דקה.'))); yes(); say('  ', sh('date').strip(), timers())
for i in range(40):
    if 'RingActivity' in str(top()) or [t for t in timers() if t['state'] == 3]: break
    time.sleep(1)
w = sh('date +%H:%M:%S').strip(); say('  rang', w, top()); time.sleep(2); shot('11-ring'); check('rang at the zman', w[:5], hm); say('  ', texts()); sh('am force-stop ' + C)
say('== without the clock app'); adb('uninstall', C); clock('2026-12-27 10:00:00'); zmanim(); row('שקיעת החמה'); yes(); time.sleep(3); shot('12-system'); say('  top', top(), texts()[:12]); a = top()
for x in re.findall(r'package:(\S*(?:deskclock|clock)\S*)', sh('pm list packages')):
    say('  ', x, sh('pm disable %s' % x).strip()[-60:])
zmanim(); row('שקיעת החמה'); yes(); shot('13-none'); check('explains when there is no clock', find('אין שעון עם טיימר') is not None); key(BACK)
say('== limud unchanged'); launch(P); sh('am start -n %s/.InfoActivity --ei kind 1' % P); time.sleep(2); a = texts(); 
if KEYS: key(*[DOWN] * 6)
else: swipe()
shot('14-limud'); check('limud scrolls', texts() != a or not KEYS)
if not KEYS:
    say('== a swipe on the rows starts nothing'); zmanim(); swipe(); check('no question after a swipe', dlg(), None)
finish(P)
